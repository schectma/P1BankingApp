package com.p1g8.banking.dao.postgres;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Properties;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.p1g8.banking.config.ConnectionProvider;
import com.p1g8.banking.config.PostgresConnectionProvider;
import com.p1g8.banking.config.PropertiesLoader;
import com.p1g8.banking.exception.DataAccessException;
import com.p1g8.banking.exception.InvalidAccountStatusException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.AccountStatus;

class JdbcDepositDaoTest {
    private ConnectionProvider connectionProvider;
    private JdbcDepositDao dao;
    private long customerId;
    private long accountId;

    @BeforeEach
    void setUp() throws SQLException {
        Properties properties = PropertiesLoader.load();
        connectionProvider = new PostgresConnectionProvider(properties);
        dao = new JdbcDepositDao(connectionProvider);
        customerId = createCustomer();
        accountId = createAccount(new BigDecimal("100.00"));
    }

    @Test
    void depositUpdatesBalanceAndWritesLedgerEntry() throws SQLException {
        dao.deposit(accountId, new BigDecimal("25.50"));

        assertMoneyEquals("125.50", balance());
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT amount, resulting_balance
                     FROM transactions
                     WHERE account_id = ? AND transaction_type = 'DEPOSIT'
                     """)) {
            statement.setLong(1, accountId);
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next());
                assertMoneyEquals("25.50", resultSet.getBigDecimal("amount"));
                assertMoneyEquals(
                        "125.50",
                        resultSet.getBigDecimal("resulting_balance"));
                assertTrue(!resultSet.next());
            }
        }
    }

    @Test
    void depositRollsBackWhenBalanceOverflows() throws SQLException {
        setBalance(new BigDecimal("99999999999999999.99"));

        assertThrows(
                DataAccessException.class,
                () -> dao.deposit(accountId, new BigDecimal("0.01")));

        assertMoneyEquals("99999999999999999.99", balance());
        assertEquals(0, depositEntryCount());
    }

    @Test
    void depositRejectsInvalidAmountWithoutWrites() throws SQLException {
        assertThrows(
                ValidationException.class,
                () -> dao.deposit(accountId, new BigDecimal("0.001")));

        assertMoneyEquals("100.00", balance());
        assertEquals(0, depositEntryCount());
    }

    @Test
    void depositRejectsNonActiveAccountWithoutWrites() throws SQLException {
        setStatus(AccountStatus.FROZEN);

        assertThrows(
                InvalidAccountStatusException.class,
                () -> dao.deposit(accountId, new BigDecimal("10.00")));

        assertMoneyEquals("100.00", balance());
        assertEquals(0, depositEntryCount());
    }

    private long createCustomer() throws SQLException {
        String sql = """
                INSERT INTO customers (first_name, last_name, user_name, password_hash)
                VALUES (?, ?, ?, ?)
                RETURNING id
                """;
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, "Deposit");
            statement.setString(2, "Test");
            statement.setString(3, "deposit_" + UUID.randomUUID());
            statement.setString(4, "test_hash");
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next());
                return resultSet.getLong("id");
            }
        }
    }

    private long createAccount(BigDecimal balance) throws SQLException {
        String sql = """
                INSERT INTO bank_accounts
                    (customer_id, account_number, account_type, balance, status)
                VALUES (?, ?, 'CHECKING', ?, 'ACTIVE')
                RETURNING id
                """;
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, customerId);
            statement.setString(
                    2,
                    UUID.randomUUID().toString().replace("-", "").substring(0, 20));
            statement.setBigDecimal(3, balance);
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next());
                return resultSet.getLong("id");
            }
        }
    }

    private BigDecimal balance() throws SQLException {
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "SELECT balance FROM bank_accounts WHERE id = ?")) {
            statement.setLong(1, accountId);
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next());
                return resultSet.getBigDecimal("balance");
            }
        }
    }

    private void setBalance(BigDecimal balance) throws SQLException {
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE bank_accounts SET balance = ? WHERE id = ?")) {
            statement.setBigDecimal(1, balance);
            statement.setLong(2, accountId);
            assertEquals(1, statement.executeUpdate());
        }
    }

    private void setStatus(AccountStatus status) throws SQLException {
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE bank_accounts SET status = ? WHERE id = ?")) {
            statement.setString(1, status.name());
            statement.setLong(2, accountId);
            assertEquals(1, statement.executeUpdate());
        }
    }

    private int depositEntryCount() throws SQLException {
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement statement = connection.prepareStatement("""
                     SELECT COUNT(*)
                     FROM transactions
                     WHERE account_id = ? AND transaction_type = 'DEPOSIT'
                     """)) {
            statement.setLong(1, accountId);
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next());
                return resultSet.getInt(1);
            }
        }
    }

    private void assertMoneyEquals(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual));
    }

    @AfterEach
    void tearDown() throws SQLException {
        if (connectionProvider == null || customerId <= 0) {
            return;
        }
        try (Connection connection = connectionProvider.getConnection()) {
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM transactions WHERE account_id = ?")) {
                statement.setLong(1, accountId);
                statement.executeUpdate();
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM bank_accounts WHERE customer_id = ?")) {
                statement.setLong(1, customerId);
                statement.executeUpdate();
            }
            try (PreparedStatement statement = connection.prepareStatement(
                    "DELETE FROM customers WHERE id = ?")) {
                statement.setLong(1, customerId);
                statement.executeUpdate();
            }
        }
    }
}
