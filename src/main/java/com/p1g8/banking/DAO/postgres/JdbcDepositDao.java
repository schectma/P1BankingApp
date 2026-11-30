package com.p1g8.banking.dao.postgres;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import com.p1g8.banking.config.ConnectionProvider;
import com.p1g8.banking.dao.DepositDao;
import com.p1g8.banking.exception.AccountNotFoundException;
import com.p1g8.banking.exception.DataAccessException;
import com.p1g8.banking.exception.InvalidAccountStatusException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.AccountStatus;

public class JdbcDepositDao implements DepositDao {
    private final ConnectionProvider connectionProvider;

    public JdbcDepositDao(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    @Override
    public void deposit(long accountId, BigDecimal amount) {
        BigDecimal depositAmount = validateDeposit(accountId, amount);

        try (Connection connection = connectionProvider.getConnection()) {
            connection.setAutoCommit(false);
            try {
                AccountState account = lockAccount(connection, accountId);
                if (account.status() != AccountStatus.ACTIVE) {
                    throw new InvalidAccountStatusException(
                            "Account is not active: " + accountId);
                }

                BigDecimal resultingBalance = account.balance().add(depositAmount);
                updateBalance(connection, accountId, resultingBalance);
                insertDepositEntry(connection, accountId, depositAmount, resultingBalance);
                connection.commit();
            } catch (SQLException e) {
                rollback(connection, e);
                throw new DataAccessException("Failed to execute deposit", e);
            } catch (RuntimeException | Error e) {
                rollback(connection, e);
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to execute deposit", e);
        }
    }

    private AccountState lockAccount(Connection connection, long accountId)
            throws SQLException {
        String sql = """
                SELECT balance, status
                FROM bank_accounts
                WHERE id = ?
                FOR UPDATE
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, accountId);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (!resultSet.next()) {
                    throw new AccountNotFoundException("Account not found: " + accountId);
                }
                return new AccountState(
                        resultSet.getBigDecimal("balance"),
                        AccountStatus.valueOf(resultSet.getString("status")));
            }
        }
    }

    private void updateBalance(
            Connection connection,
            long accountId,
            BigDecimal balance) throws SQLException {
        String sql = """
                UPDATE bank_accounts
                SET balance = ?
                WHERE id = ?
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setBigDecimal(1, balance);
            statement.setLong(2, accountId);
            if (statement.executeUpdate() != 1) {
                throw new SQLException("Account disappeared during deposit: " + accountId);
            }
        }
    }

    private void insertDepositEntry(
            Connection connection,
            long accountId,
            BigDecimal amount,
            BigDecimal resultingBalance) throws SQLException {
        String sql = """
                INSERT INTO transactions
                    (account_id, transaction_type, amount, resulting_balance)
                VALUES (?, 'DEPOSIT', ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, accountId);
            statement.setBigDecimal(2, amount);
            statement.setBigDecimal(3, resultingBalance);
            statement.executeUpdate();
        }
    }

    private BigDecimal validateDeposit(long accountId, BigDecimal amount) {
        if (accountId <= 0) {
            throw new ValidationException("Account ID must be positive");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new ValidationException("Deposit amount must be positive");
        }
        try {
            return amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new ValidationException("Deposit amount cannot have fractions of a cent");
        }
    }

    private void rollback(Connection connection, Throwable failure) {
        try {
            connection.rollback();
        } catch (SQLException e) {
            failure.addSuppressed(e);
        }
    }

    private record AccountState(BigDecimal balance, AccountStatus status) {
    }
}
