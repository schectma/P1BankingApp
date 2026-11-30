package com.p1g8.banking.dao.postgres;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import com.p1g8.banking.config.ConnectionProvider;
import com.p1g8.banking.dao.TransferDao;
import com.p1g8.banking.exception.AccountNotFoundException;
import com.p1g8.banking.exception.DataAccessException;
import com.p1g8.banking.exception.InsufficientFundsException;
import com.p1g8.banking.exception.InvalidAccountStatusException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.AccountStatus;

public class JdbcTransferDao implements TransferDao {
    private final ConnectionProvider connectionProvider;

    public JdbcTransferDao(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    @Override
    public void transfer(
            long sourceAccountId,
            long destinationAccountId,
            BigDecimal amount) {
        BigDecimal transferAmount =
                validateTransfer(sourceAccountId, destinationAccountId, amount);

        try (Connection connection = connectionProvider.getConnection()) {
            connection.setAutoCommit(false);
            try {
                executeTransfer(
                        connection,
                        sourceAccountId,
                        destinationAccountId,
                        transferAmount);
                connection.commit();
            } catch (SQLException e) {
                rollback(connection, e);
                throw new DataAccessException("Failed to execute transfer", e);
            } catch (RuntimeException | Error e) {
                rollback(connection, e);
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Failed to execute transfer", e);
        }
    }

    private void executeTransfer(
            Connection connection,
            long sourceAccountId,
            long destinationAccountId,
            BigDecimal amount) throws SQLException {
        long firstAccountId = Math.min(sourceAccountId, destinationAccountId);
        long secondAccountId = Math.max(sourceAccountId, destinationAccountId);
        AccountState firstAccount = lockAccount(connection, firstAccountId);
        AccountState secondAccount = lockAccount(connection, secondAccountId);

        AccountState sourceAccount =
                sourceAccountId == firstAccountId ? firstAccount : secondAccount;
        AccountState destinationAccount =
                destinationAccountId == firstAccountId ? firstAccount : secondAccount;

        requireActive(sourceAccountId, sourceAccount);
        requireActive(destinationAccountId, destinationAccount);
        if (sourceAccount.balance().compareTo(amount) < 0) {
            throw new InsufficientFundsException(
                    "Insufficient funds in source account " + sourceAccountId);
        }

        BigDecimal sourceBalance = sourceAccount.balance().subtract(amount);
        BigDecimal destinationBalance = destinationAccount.balance().add(amount);
        updateBalance(connection, sourceAccountId, sourceBalance);
        updateBalance(connection, destinationAccountId, destinationBalance);
        insertTransferEntry(
                connection,
                sourceAccountId,
                destinationAccountId,
                "TRANSFER_OUT",
                amount,
                sourceBalance);
        insertTransferEntry(
                connection,
                destinationAccountId,
                sourceAccountId,
                "TRANSFER_IN",
                amount,
                destinationBalance);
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
                    throw new AccountNotFoundException(
                            "Account not found: " + accountId);
                }
                return new AccountState(
                        resultSet.getBigDecimal("balance"),
                        AccountStatus.valueOf(resultSet.getString("status")));
            }
        }
    }

    private void requireActive(long accountId, AccountState account) {
        if (account.status() != AccountStatus.ACTIVE) {
            throw new InvalidAccountStatusException(
                    "Account is not active: " + accountId);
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
                throw new SQLException(
                        "Account disappeared during transfer: " + accountId);
            }
        }
    }

    private void insertTransferEntry(
            Connection connection,
            long accountId,
            long counterpartyAccountId,
            String type,
            BigDecimal amount,
            BigDecimal resultingBalance) throws SQLException {
        String sql = """
                INSERT INTO transactions
                    (account_id, transaction_type, amount, resulting_balance,
                     counterparty_account_id)
                VALUES (?, ?, ?, ?, ?)
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, accountId);
            statement.setString(2, type);
            statement.setBigDecimal(3, amount);
            statement.setBigDecimal(4, resultingBalance);
            statement.setLong(5, counterpartyAccountId);
            statement.executeUpdate();
        }
    }

    private BigDecimal validateTransfer(
            long sourceAccountId,
            long destinationAccountId,
            BigDecimal amount) {
        if (sourceAccountId <= 0 || destinationAccountId <= 0) {
            throw new ValidationException("Account IDs must be positive");
        }
        if (sourceAccountId == destinationAccountId) {
            throw new ValidationException("Source and destination accounts must differ");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new ValidationException("Transfer amount must be positive");
        }
        try {
            return amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new ValidationException("Transfer amount cannot have fractions of a cent");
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
