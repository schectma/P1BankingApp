
package com.p1g8.banking.service;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.dao.TransactionDao;
import com.p1g8.banking.model.*;
import com.p1g8.banking.exception.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class TransactionServiceTest {

    private TransactionService transactionService;
    private BankAccount account;
    private FakeTransactionDao transactionDao;

    @BeforeEach
    void setUp() {

        account = new BankAccount(
                1L,
                10L,
                "1234567890",
                AccountType.CHECKING,
                new BigDecimal("500.00"),
                AccountStatus.ACTIVE,
                Instant.now()
        );

        transactionDao = new FakeTransactionDao();

        transactionService = new TransactionService(
                new FakeAccountDao(),
                transactionDao
        );
    }

    @Test
    void shouldDepositSuccessfully() {

        transactionService.deposit(
                10L, 1L, new BigDecimal("100.00"));

        assertEquals(new BigDecimal("600.00"),
                account.balance());

        assertTrue(transactionDao.depositCalled);
    }

    @Test
    void shouldRejectNullAmount() {

        assertThrows(ValidationException.class,
                () -> transactionService.deposit(
                        10L, 1L, null));

        assertFalse(transactionDao.depositCalled);
    }

    @Test
    void shouldRejectZeroAmount() {

        assertThrows(ValidationException.class,
                () -> transactionService.deposit(
                        10L, 1L, BigDecimal.ZERO));

        assertFalse(transactionDao.depositCalled);
    }

    @Test
    void shouldRejectNegativeAmount() {

        assertThrows(ValidationException.class,
                () -> transactionService.deposit(
                        10L, 1L, new BigDecimal("-100.00")));

        assertFalse(transactionDao.depositCalled);
    }

    @Test
    void shouldRejectInvalidCustomerId() {

        assertThrows(ValidationException.class,
                () -> transactionService.deposit(
                        0L, 1L, new BigDecimal("100.00")));

        assertFalse(transactionDao.depositCalled);
    }

    @Test
    void shouldRejectInvalidAccountId() {

        assertThrows(ValidationException.class,
                () -> transactionService.deposit(
                        10L, 0L, new BigDecimal("100.00")));

        assertFalse(transactionDao.depositCalled);
    }

    @Test
    void shouldRejectAccountNotFound() {

        assertThrows(AccountNotFoundException.class,
                () -> transactionService.deposit(
                        10L, 999L, new BigDecimal("100.00")));

        assertFalse(transactionDao.depositCalled);
    }

    @Test
    void shouldRejectUnauthorizedDeposit() {

        assertThrows(UnauthorizedAccessException.class,
                () -> transactionService.deposit(
                        20L, 1L, new BigDecimal("100.00")));

        assertFalse(transactionDao.depositCalled);
    }

    @Test
    void shouldRejectDepositIntoFrozenAccount() {

        account = new BankAccount(
                1L,
                10L,
                "1234567890",
                AccountType.CHECKING,
                new BigDecimal("500.00"),
                AccountStatus.FROZEN,
                Instant.now()
        );

        assertThrows(InvalidAccountStatusException.class,
                () -> transactionService.deposit(
                        10L, 1L, new BigDecimal("100.00")));

        assertFalse(transactionDao.depositCalled);
    }

    @Test
    void shouldRejectDepositIntoClosedAccount() {

        account = new BankAccount(
                1L,
                10L,
                "1234567890",
                AccountType.CHECKING,
                BigDecimal.ZERO,
                AccountStatus.CLOSED,
                Instant.now()
        );

        assertThrows(InvalidAccountStatusException.class,
                () -> transactionService.deposit(
                        10L, 1L, new BigDecimal("100.00")));

        assertFalse(transactionDao.depositCalled);
    }

    // Fake AccountDao
    private class FakeAccountDao implements AccountDao {

        @Override
        public Optional<BankAccount> findById(long accountId) {

            if (account.accountId() == accountId) {
                return Optional.of(account);
            }

            return Optional.empty();
        }

        @Override
        public BankAccount create(BankAccount account) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<BankAccount> findByAccountNumber(
                String accountNumber) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<BankAccount> findByCustomerId(long customerId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean updateBalance(long accountId,
                                     BigDecimal balance) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean updateStatus(long accountId,
                                    AccountStatus status) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean closeAccount(long accountId,
                                    long customerId) {
            throw new UnsupportedOperationException();
        }
    }

    // Fake TransactionDao
    private class FakeTransactionDao implements TransactionDao {

        private boolean depositCalled = false;

        @Override
        public void deposit(long customerId,
                            long accountId,
                            BigDecimal amount) {

            depositCalled = true;

            account = new BankAccount(
                    account.accountId(),
                    account.customerId(),
                    account.accountNumber(),
                    account.type(),
                    account.balance().add(amount),
                    account.status(),
                    account.createdAt()
            );
        }

        @Override
        public Transaction create(Transaction transaction) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<Transaction> findById(long transactionId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Transaction> findByAccountId(long accountId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Transaction> findByAccountIdAndDateRange(
                long accountId, Instant start, Instant end) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Transaction> findByAccountIdAndType(
                long accountId, TransactionType type) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Transaction> findByFilter(TransactionFilter filter) {
            throw new UnsupportedOperationException();
        }
    }
}
