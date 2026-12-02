package com.p1g8.banking.dao.postgres;

import com.p1g8.banking.config.ConnectionProvider;
import com.p1g8.banking.config.PostgresConnectionProvider;
import com.p1g8.banking.config.PropertiesLoader;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.AccountStatus;
import com.p1g8.banking.model.AccountType;
import com.p1g8.banking.model.BankAccount;
import com.p1g8.banking.model.Transaction;
import com.p1g8.banking.model.TransactionFilter;
import com.p1g8.banking.model.TransactionType;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Tag("integration")
class JdbcTransactionDaoTest {

    private ConnectionProvider provider;
    private JdbcTransactionDao dao;
    private JdbcAccountDao accountDao;
    private long customerId;
    private BankAccount account;
    private long otherCustomerId;
    private BankAccount destination;

    @BeforeEach
    void setUp() throws SQLException {
        provider = new PostgresConnectionProvider(PropertiesLoader.load());
        dao = new JdbcTransactionDao(provider);
        accountDao = new JdbcAccountDao(provider);

        String customerSql = """
                INSERT INTO customers
                (first_name, last_name, user_name, password_hash)
                VALUES (?, ?, ?, ?)
                RETURNING id
                """;

        try (Connection conn = provider.getConnection();
             PreparedStatement ps = conn.prepareStatement(customerSql)) {
            ps.setString(1, "Test");
            ps.setString(2, "TransactionCustomer");
            ps.setString(3, "txn_test_" + UUID.randomUUID());
            ps.setString(4, "test_hash");

            try (ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                customerId = rs.getLong("id");
            }
        }

        account = accountDao.create(new BankAccount(
                0,
                customerId,
                "TXN" + UUID.randomUUID().toString().replace("-", "").substring(0, 17),
                AccountType.CHECKING,
                new BigDecimal("1000.00"),
                AccountStatus.ACTIVE,
                Instant.now()
        ));
    }

    @AfterEach
    void tearDown() throws SQLException {
        if (provider == null) {
            return;
        }

        try (Connection conn = provider.getConnection()) {
            if (destination != null) {
                // Transfer rows reference both accounts, so clear them before either account
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM transactions WHERE account_id IN (?, ?)")) {
                    ps.setLong(1, destination.accountId());
                    ps.setLong(2, account.accountId());
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM bank_accounts WHERE id = ?")) {
                    ps.setLong(1, destination.accountId());
                    ps.executeUpdate();
                }
            }

            if (otherCustomerId > 0) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM customers WHERE id = ?")) {
                    ps.setLong(1, otherCustomerId);
                    ps.executeUpdate();
                }
            }

            if (account != null) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM transactions WHERE account_id = ?")) {
                    ps.setLong(1, account.accountId());
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM bank_accounts WHERE id = ?")) {
                    ps.setLong(1, account.accountId());
                    ps.executeUpdate();
                }
            }

            if (customerId > 0) {
                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM customers WHERE id = ?")) {
                    ps.setLong(1, customerId);
                    ps.executeUpdate();
                }
            }
        }
    }

    private long insertCustomer() throws SQLException {
        String sql = """
                INSERT INTO customers
                (first_name, last_name, user_name, password_hash)
                VALUES (?, ?, ?, ?)
                RETURNING id
                """;

        try (Connection conn = provider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, "Test");
            ps.setString(2, "TransferRecipient");
            ps.setString(3, "txn_test_" + UUID.randomUUID());
            ps.setString(4, "test_hash");

            try (ResultSet rs = ps.executeQuery()) {
                assertTrue(rs.next());
                return rs.getLong("id");
            }
        }
    }

    private BankAccount createDestinationAccount(long ownerId) {
        return accountDao.create(new BankAccount(
                0,
                ownerId,
                "TXN" + UUID.randomUUID().toString().replace("-", "").substring(0, 17),
                AccountType.SAVINGS,
                new BigDecimal("200.00"),
                AccountStatus.ACTIVE,
                Instant.now()
        ));
    }

    private void assertTransferApplied() {
        assertEquals(0, new BigDecimal("900.00").compareTo(
                accountDao.findById(account.accountId()).orElseThrow().balance()));
        assertEquals(0, new BigDecimal("300.00").compareTo(
                accountDao.findById(destination.accountId()).orElseThrow().balance()));

        List<Transaction> out = dao.findByAccountIdAndType(
                account.accountId(), TransactionType.TRANSFER_OUT);
        List<Transaction> in = dao.findByAccountIdAndType(
                destination.accountId(), TransactionType.TRANSFER_IN);
        assertEquals(1, out.size());
        assertEquals(1, in.size());
        assertEquals(destination.accountId(), out.get(0).getCounterpartyAccountId());
        assertEquals(account.accountId(), in.get(0).getCounterpartyAccountId());
    }

    @Test
    void transferBetweenOwnAccountsMovesFundsAndRecordsBothSides() {
        destination = createDestinationAccount(customerId);

        dao.transfer(customerId, account.accountId(), destination.accountId(),
                new BigDecimal("100.00"));

        assertTransferApplied();
    }

    @Test
    void transferToAnotherCustomersAccountMovesFundsAndRecordsBothSides() throws SQLException {
        otherCustomerId = insertCustomer();
        destination = createDestinationAccount(otherCustomerId);

        dao.transfer(customerId, account.accountId(), destination.accountId(),
                new BigDecimal("100.00"));

        assertTransferApplied();
    }

    private Transaction createTransaction(TransactionType type) {
        return dao.create(new Transaction(
                0,
                account.accountId(),
                null,
                type,
                new BigDecimal("25.00"),
                new BigDecimal("975.00"),
                null,
                Instant.now()
        ));
    }

    @Test
    void createPersistsTransaction() {
        Transaction created = createTransaction(TransactionType.DEPOSIT);

        assertTrue(created.getTransactionId() > 0);
        assertEquals(account.accountId(), created.getAccountId());
        assertEquals(TransactionType.DEPOSIT, created.getType());
        assertEquals(0, new BigDecimal("25.00").compareTo(created.getAmount()));
        assertEquals(0, new BigDecimal("975.00").compareTo(created.getResultingBalance()));
        assertNotNull(created.getCreatedAt());
    }

    @Test
    void depositUpdatesBalanceAndRecordsTransaction() {
        dao.deposit(customerId, account.accountId(), new BigDecimal("25.00"));

        assertEquals(0, new BigDecimal("1025.00").compareTo(
                accountDao.findById(account.accountId()).orElseThrow().balance()));
        assertEquals(1, dao.findByAccountIdAndType(
                account.accountId(), TransactionType.DEPOSIT).size());
    }

    @Test
    void withdrawUpdatesBalanceAndRecordsTransaction() {
        dao.withdraw(customerId, account.accountId(), new BigDecimal("25.00"));

        assertEquals(0, new BigDecimal("975.00").compareTo(
                accountDao.findById(account.accountId()).orElseThrow().balance()));
        assertEquals(1, dao.findByAccountIdAndType(
                account.accountId(), TransactionType.WITHDRAWAL).size());
    }

    @Test
    void withdrawRejectsOverdraftWithoutChangingBalance() {
        assertThrows(ValidationException.class,
                () -> dao.withdraw(customerId, account.accountId(),
                        new BigDecimal("1001.00")));

        assertEquals(0, new BigDecimal("1000.00").compareTo(
                accountDao.findById(account.accountId()).orElseThrow().balance()));
        assertTrue(dao.findByAccountId(account.accountId()).isEmpty());
    }

    @Test
    void findByIdReturnsTransaction() {
        Transaction created = createTransaction(TransactionType.WITHDRAWAL);

        Optional<Transaction> found = dao.findById(created.getTransactionId());

        assertTrue(found.isPresent());
        assertEquals(created.getTransactionId(), found.get().getTransactionId());
        assertEquals(TransactionType.WITHDRAWAL, found.get().getType());
    }

    @Test
    void findByIdReturnsEmptyWhenMissing() {
        assertTrue(dao.findById(-1L).isEmpty());
    }

    @Test
    void findByAccountIdReturnsTransactions() {
        Transaction first = createTransaction(TransactionType.DEPOSIT);
        Transaction second = createTransaction(TransactionType.WITHDRAWAL);

        List<Transaction> found = dao.findByAccountId(account.accountId());

        assertEquals(2, found.size());
        assertTrue(found.stream().anyMatch(transaction ->
                transaction.getTransactionId() == first.getTransactionId()));
        assertTrue(found.stream().anyMatch(transaction ->
                transaction.getTransactionId() == second.getTransactionId()));
    }

    @Test
    void findByAccountIdReturnsTransactionDetails() {
        Transaction created = createTransaction(TransactionType.DEPOSIT);

        Transaction found = dao.findByAccountId(account.accountId()).stream()
                .filter(transaction -> transaction.getTransactionId()
                        == created.getTransactionId())
                .findFirst()
                .orElseThrow();

        assertEquals(new BigDecimal("25.00"), found.getAmount());
        assertEquals(created.getCreatedAt(), found.getCreatedAt());
        assertEquals(TransactionType.DEPOSIT, found.getType());
        assertEquals(new BigDecimal("975.00"), found.getResultingBalance());
    }

    @Test
    void findByAccountIdReturnsEmptyListWhenNoneExist() {
        List<Transaction> found = dao.findByAccountId(account.accountId());

        assertNotNull(found);
        assertTrue(found.isEmpty());
    }

    @Test
    void findByAccountIdAndTypeReturnsMatchingTransactions() {
        createTransaction(TransactionType.DEPOSIT);
        createTransaction(TransactionType.WITHDRAWAL);

        List<Transaction> found = dao.findByAccountIdAndType(
                account.accountId(), TransactionType.DEPOSIT);

        assertEquals(1, found.size());
        assertEquals(TransactionType.DEPOSIT, found.get(0).getType());
    }

    @Test
    void findByAccountIdAndTypeReturnsEmptyListWhenNoMatch() {
        createTransaction(TransactionType.DEPOSIT);

        List<Transaction> found = dao.findByAccountIdAndType(
                account.accountId(), TransactionType.WIRE_OUT);

        assertNotNull(found);
        assertTrue(found.isEmpty());
    }

    @Test
    void findByAccountIdAndTypeRejectsNullType() {
        assertThrows(IllegalArgumentException.class,
                () -> dao.findByAccountIdAndType(account.accountId(), null));
    }

    @Test
    void findByAccountIdAndDateRangeReturnsMatchingTransactions() {
        Transaction created = createTransaction(TransactionType.DEPOSIT);
        Instant start = created.getCreatedAt().minusSeconds(60);
        Instant end = created.getCreatedAt().plusSeconds(60);

        List<Transaction> found = dao.findByAccountIdAndDateRange(
                account.accountId(), start, end);

        assertFalse(found.isEmpty());
        assertTrue(found.stream().anyMatch(transaction ->
                transaction.getTransactionId() == created.getTransactionId()));
    }

    @Test
    void findByAccountIdAndDateRangeRejectsNullStart() {
        assertThrows(IllegalArgumentException.class,
                () -> dao.findByAccountIdAndDateRange(
                        account.accountId(), null, Instant.now()));
    }

    @Test
    void findByAccountIdAndDateRangeRejectsNullEnd() {
        assertThrows(IllegalArgumentException.class,
                () -> dao.findByAccountIdAndDateRange(
                        account.accountId(), Instant.now(), null));
    }

    @Test
    void findByAccountIdAndDateRangeRejectsStartAfterEnd() {
        Instant now = Instant.now();

        assertThrows(IllegalArgumentException.class,
                () -> dao.findByAccountIdAndDateRange(
                        account.accountId(), now.plusSeconds(60), now));
    }

    @Test
    void findByFilterReturnsMatchingTransactions() {
        Transaction created = createTransaction(TransactionType.DEPOSIT);
        TransactionFilter filter = new TransactionFilter(
                account.accountId(),
                TransactionType.DEPOSIT,
                created.getCreatedAt().minusSeconds(60),
                created.getCreatedAt().plusSeconds(60)
        );

        List<Transaction> found = dao.findByFilter(filter);

        assertFalse(found.isEmpty());
        assertTrue(found.stream().anyMatch(transaction ->
                transaction.getTransactionId() == created.getTransactionId()));
    }

    @Test
    void findByFilterReturnsEmptyListWhenNoMatches() {
        createTransaction(TransactionType.WITHDRAWAL);
        TransactionFilter filter = new TransactionFilter(
                account.accountId(),
                TransactionType.DEPOSIT,
                Instant.now().minusSeconds(60),
                Instant.now().plusSeconds(60)
        );

        List<Transaction> found = dao.findByFilter(filter);

        assertNotNull(found);
        assertTrue(found.isEmpty());
    }

    @Test
    void findByFilterSupportsTypeWithoutDateRange() {
        createTransaction(TransactionType.DEPOSIT);
        createTransaction(TransactionType.WITHDRAWAL);
        TransactionFilter filter = new TransactionFilter(
                account.accountId(),
                TransactionType.DEPOSIT,
                null,
                null
        );

        List<Transaction> found = dao.findByFilter(filter);

        assertEquals(1, found.size());
        assertEquals(TransactionType.DEPOSIT, found.get(0).getType());
    }

    @Test
    void findByFilterSupportsDateRangeWithoutType() {
        Transaction created = createTransaction(TransactionType.DEPOSIT);
        TransactionFilter filter = new TransactionFilter(
                account.accountId(),
                null,
                created.getCreatedAt().minusSeconds(60),
                created.getCreatedAt().plusSeconds(60)
        );

        List<Transaction> found = dao.findByFilter(filter);

        assertTrue(found.stream().anyMatch(transaction ->
                transaction.getTransactionId() == created.getTransactionId()));
    }
}
