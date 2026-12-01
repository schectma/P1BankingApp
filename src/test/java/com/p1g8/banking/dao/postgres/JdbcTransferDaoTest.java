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
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import com.p1g8.banking.config.ConnectionProvider;
import com.p1g8.banking.config.PostgresConnectionProvider;
import com.p1g8.banking.config.PropertiesLoader;
import com.p1g8.banking.exception.DataAccessException;
import com.p1g8.banking.exception.InsufficientFundsException;
import com.p1g8.banking.exception.InvalidAccountStatusException;
import com.p1g8.banking.model.AccountStatus;

@Tag("integration")
class JdbcTransferDaoTest {
    private ConnectionProvider connectionProvider;
    private JdbcTransferDao dao;
    private long customerId;
    private long sourceAccountId;
    private long destinationAccountId;

    @BeforeEach
    void setUp() throws SQLException {
        Properties properties = PropertiesLoader.load();
        connectionProvider = new PostgresConnectionProvider(properties);
        dao = new JdbcTransferDao(connectionProvider);

        customerId = createCustomer();
        sourceAccountId = createAccount(new BigDecimal("500.00"));
        destinationAccountId = createAccount(new BigDecimal("100.00"));
    }

    @Test
    void transferUpdatesBalancesAndWritesBothLedgerEntries() throws SQLException {
        dao.transfer(
                sourceAccountId,
                destinationAccountId,
                new BigDecimal("125.25"));

        assertMoneyEquals("374.75", balance(sourceAccountId));
        assertMoneyEquals("225.25", balance(destinationAccountId));
        assertLedgerEntry(
                sourceAccountId,
                "TRANSFER_OUT",
                destinationAccountId,
                "374.75");
        assertLedgerEntry(
                destinationAccountId,
                "TRANSFER_IN",
                sourceAccountId,
                "225.25");
    }

    @Test
    void transferRollsBackWhenDestinationBalanceOverflows() throws SQLException {
        BigDecimal maximumBalance = new BigDecimal("99999999999999999.99");
        setBalance(destinationAccountId, maximumBalance);

        assertThrows(
                DataAccessException.class,
                () -> dao.transfer(
                        sourceAccountId,
                        destinationAccountId,
                        new BigDecimal("0.01")));

        assertMoneyEquals("500.00", balance(sourceAccountId));
        assertEquals(maximumBalance, balance(destinationAccountId));
        assertEquals(0, transferEntryCount());
    }

    @Test
    void transferRejectsInsufficientFundsWithoutWrites() throws SQLException {
        assertThrows(
                InsufficientFundsException.class,
                () -> dao.transfer(
                        sourceAccountId,
                        destinationAccountId,
                        new BigDecimal("500.01")));

        assertMoneyEquals("500.00", balance(sourceAccountId));
        assertMoneyEquals("100.00", balance(destinationAccountId));
        assertEquals(0, transferEntryCount());
    }

    @Test
    void transferRejectsFrozenAccountWithoutWrites() throws SQLException {
        setStatus(sourceAccountId, AccountStatus.FROZEN);

        assertThrows(
                InvalidAccountStatusException.class,
                () -> dao.transfer(
                        sourceAccountId,
                        destinationAccountId,
                        new BigDecimal("10.00")));

        assertMoneyEquals("500.00", balance(sourceAccountId));
        assertMoneyEquals("100.00", balance(destinationAccountId));
        assertEquals(0, transferEntryCount());
    }

    private long createCustomer() throws SQLException {
        String sql = """
                INSERT INTO customers (first_name, last_name, user_name, password_hash)
                VALUES (?, ?, ?, ?)
                RETURNING id
                """;
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, "Transfer");
            statement.setString(2, "Test");
            statement.setString(3, "transfer_" + UUID.randomUUID());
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

    private BigDecimal balance(long accountId) throws SQLException {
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

    private void setBalance(long accountId, BigDecimal balance) throws SQLException {
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE bank_accounts SET balance = ? WHERE id = ?")) {
            statement.setBigDecimal(1, balance);
            statement.setLong(2, accountId);
            assertEquals(1, statement.executeUpdate());
        }
    }

    private void setStatus(long accountId, AccountStatus status) throws SQLException {
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement statement = connection.prepareStatement(
                     "UPDATE bank_accounts SET status = ? WHERE id = ?")) {
            statement.setString(1, status.name());
            statement.setLong(2, accountId);
            assertEquals(1, statement.executeUpdate());
        }
    }

    private int transferEntryCount() throws SQLException {
        String sql = """
                SELECT COUNT(*)
                FROM transactions
                WHERE account_id IN (?, ?)
                  AND transaction_type IN ('TRANSFER_OUT', 'TRANSFER_IN')
                """;
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, sourceAccountId);
            statement.setLong(2, destinationAccountId);
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next());
                return resultSet.getInt(1);
            }
        }
    }

    private void assertLedgerEntry(
            long accountId,
            String type,
            long counterpartyAccountId,
            String resultingBalance) throws SQLException {
        String sql = """
                SELECT amount, resulting_balance, counterparty_account_id
                FROM transactions
                WHERE account_id = ? AND transaction_type = ?
                """;
        try (Connection connection = connectionProvider.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, accountId);
            statement.setString(2, type);
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next());
                assertMoneyEquals("125.25", resultSet.getBigDecimal("amount"));
                assertMoneyEquals(
                        resultingBalance,
                        resultSet.getBigDecimal("resulting_balance"));
                assertEquals(
                        counterpartyAccountId,
                        resultSet.getLong("counterparty_account_id"));
                assertTrue(!resultSet.next());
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
            try (PreparedStatement statement = connection.prepareStatement("""
                    DELETE FROM transactions
                    WHERE account_id IN (
                        SELECT id FROM bank_accounts WHERE customer_id = ?
                    )
                    OR counterparty_account_id IN (
                        SELECT id FROM bank_accounts WHERE customer_id = ?
                    )
                    """)) {
                statement.setLong(1, customerId);
                statement.setLong(2, customerId);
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
