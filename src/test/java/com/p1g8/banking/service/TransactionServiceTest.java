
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
    private BankAccount destinationAccount;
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

        destinationAccount = new BankAccount(
                2L,
                10L,
                "9876543210",
                AccountType.SAVINGS,
                new BigDecimal("100.00"),
                AccountStatus.ACTIVE,
                Instant.now()
        );

        transactionDao = new FakeTransactionDao();

        transactionService = new TransactionService(
                new FakeAccountDao(),
                transactionDao
        );
    }

    // US-10: Deposit money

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

    // US-11: Withdraw money

    @Test
    void shouldWithdrawSuccessfully() {

        transactionService.withdraw(
                10L, 1L, new BigDecimal("100.00"));

        assertEquals(new BigDecimal("400.00"),
                account.balance());

        assertTrue(transactionDao.withdrawCalled);
    }

    @Test
    void shouldWithdrawEntireBalance() {

        transactionService.withdraw(
                10L, 1L, new BigDecimal("500.00"));

        assertEquals(new BigDecimal("0.00"),
                account.balance());

        assertTrue(transactionDao.withdrawCalled);
    }

    // US-12: Prevent overdrafts

    @Test
    void shouldRejectInsufficientBalance() {

        assertThrows(ValidationException.class,
                () -> transactionService.withdraw(
                        10L, 1L, new BigDecimal("600.00")));

        assertEquals(new BigDecimal("500.00"),
                account.balance());

        assertFalse(transactionDao.withdrawCalled);
    }

    @Test
    void shouldRejectNullWithdrawalAmount() {

        assertThrows(ValidationException.class,
                () -> transactionService.withdraw(
                        10L, 1L, null));

        assertFalse(transactionDao.withdrawCalled);
    }

    @Test
    void shouldRejectZeroWithdrawalAmount() {

        assertThrows(ValidationException.class,
                () -> transactionService.withdraw(
                        10L, 1L, BigDecimal.ZERO));

        assertFalse(transactionDao.withdrawCalled);
    }

    @Test
    void shouldRejectNegativeWithdrawalAmount() {

        assertThrows(ValidationException.class,
                () -> transactionService.withdraw(
                        10L, 1L, new BigDecimal("-100.00")));

        assertFalse(transactionDao.withdrawCalled);
    }

    @Test
    void shouldRejectWithdrawalWithInvalidCustomerId() {

        assertThrows(ValidationException.class,
                () -> transactionService.withdraw(
                        0L, 1L, new BigDecimal("100.00")));

        assertFalse(transactionDao.withdrawCalled);
    }

    @Test
    void shouldRejectWithdrawalWithInvalidAccountId() {

        assertThrows(ValidationException.class,
                () -> transactionService.withdraw(
                        10L, 0L, new BigDecimal("100.00")));

        assertFalse(transactionDao.withdrawCalled);
    }

    @Test
    void shouldRejectWithdrawalFromNonexistentAccount() {

        assertThrows(AccountNotFoundException.class,
                () -> transactionService.withdraw(
                        10L, 999L, new BigDecimal("100.00")));

        assertFalse(transactionDao.withdrawCalled);
    }

    @Test
    void shouldRejectUnauthorizedWithdrawal() {

        assertThrows(UnauthorizedAccessException.class,
                () -> transactionService.withdraw(
                        20L, 1L, new BigDecimal("100.00")));

        assertFalse(transactionDao.withdrawCalled);
    }

    @Test
    void shouldRejectWithdrawalFromFrozenAccount() {

        account = new BankAccount(
                1L,
                10L,
                "1234567890",
                AccountType.CHECKING,
                new BigDecimal("500.00"),
                AccountStatus.FROZEN,
                Instant.now()
        );

        InvalidAccountStatusException e = assertThrows(InvalidAccountStatusException.class,
                () -> transactionService.withdraw(
                        10L, 1L, new BigDecimal("100.00")));

        // US-26: clear frozen message
        assertTrue(e.getMessage().contains("frozen"));
        assertTrue(e.getMessage().contains("contact the bank"));
        assertFalse(transactionDao.withdrawCalled);
    }

    @Test
    void shouldRejectWithdrawalFromClosedAccount() {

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
                () -> transactionService.withdraw(
                        10L, 1L, new BigDecimal("100.00")));

        assertFalse(transactionDao.withdrawCalled);
    }

    // US-13: Transfer between own accounts

    @Test
    void shouldTransferBetweenOwnAccounts() {

        transactionService.transfer(
                10L, 1L, 2L, new BigDecimal("100.00"));

        assertEquals(new BigDecimal("400.00"),
                account.balance());

        assertEquals(new BigDecimal("200.00"),
                destinationAccount.balance());

        assertTrue(transactionDao.transferCalled);
    }

    // US-14: Transfer to another customer

    @Test
    void shouldTransferToAnotherCustomer() {

        destinationAccount = new BankAccount(
                2L,
                20L,
                "9876543210",
                AccountType.SAVINGS,
                new BigDecimal("100.00"),
                AccountStatus.ACTIVE,
                Instant.now()
        );

        transactionService.transfer(
                10L, 1L, 2L, new BigDecimal("100.00"));

        assertEquals(new BigDecimal("400.00"),
                account.balance());

        assertEquals(new BigDecimal("200.00"),
                destinationAccount.balance());

        assertTrue(transactionDao.transferCalled);
    }

    // Transfer validation

    @Test
    void shouldTransferEntireBalance() {

        transactionService.transfer(
                10L, 1L, 2L, new BigDecimal("500.00"));

        assertEquals(new BigDecimal("0.00"),
                account.balance());

        assertEquals(new BigDecimal("600.00"),
                destinationAccount.balance());

        assertTrue(transactionDao.transferCalled);
    }

    @Test
    void shouldRejectTransferWithInsufficientBalance() {

        assertThrows(InsufficientFundsException.class,
                () -> transactionService.transfer(
                        10L, 1L, 2L, new BigDecimal("600.00")));

        assertEquals(new BigDecimal("500.00"),
                account.balance());

        assertEquals(new BigDecimal("100.00"),
                destinationAccount.balance());

        assertFalse(transactionDao.transferCalled);
    }

    @Test
    void shouldRejectTransferToSameAccount() {

        assertThrows(ValidationException.class,
                () -> transactionService.transfer(
                        10L, 1L, 1L, new BigDecimal("100.00")));

        assertFalse(transactionDao.transferCalled);
    }

    @Test
    void shouldRejectNullTransferAmount() {

        assertThrows(ValidationException.class,
                () -> transactionService.transfer(
                        10L, 1L, 2L, null));

        assertFalse(transactionDao.transferCalled);
    }

    @Test
    void shouldRejectZeroTransferAmount() {

        assertThrows(ValidationException.class,
                () -> transactionService.transfer(
                        10L, 1L, 2L, BigDecimal.ZERO));

        assertFalse(transactionDao.transferCalled);
    }

    @Test
    void shouldRejectNegativeTransferAmount() {

        assertThrows(ValidationException.class,
                () -> transactionService.transfer(
                        10L, 1L, 2L, new BigDecimal("-100.00")));

        assertFalse(transactionDao.transferCalled);
    }

    @Test
    void shouldRejectTransferWithInvalidCustomerId() {

        assertThrows(ValidationException.class,
                () -> transactionService.transfer(
                        0L, 1L, 2L, new BigDecimal("100.00")));

        assertFalse(transactionDao.transferCalled);
    }

    @Test
    void shouldRejectInvalidSourceAccountId() {

        assertThrows(ValidationException.class,
                () -> transactionService.transfer(
                        10L, 0L, 2L, new BigDecimal("100.00")));

        assertFalse(transactionDao.transferCalled);
    }

    @Test
    void shouldRejectInvalidDestinationAccountId() {

        assertThrows(ValidationException.class,
                () -> transactionService.transfer(
                        10L, 1L, 0L, new BigDecimal("100.00")));

        assertFalse(transactionDao.transferCalled);
    }

    @Test
    void shouldRejectTransferFromNonexistentAccount() {

        assertThrows(AccountNotFoundException.class,
                () -> transactionService.transfer(
                        10L, 999L, 2L, new BigDecimal("100.00")));

        assertFalse(transactionDao.transferCalled);
    }

    @Test
    void shouldRejectTransferToNonexistentAccount() {

        assertThrows(AccountNotFoundException.class,
                () -> transactionService.transfer(
                        10L, 1L, 999L, new BigDecimal("100.00")));

        assertFalse(transactionDao.transferCalled);
    }

    @Test
    void shouldRejectUnauthorizedTransfer() {

        assertThrows(UnauthorizedAccessException.class,
                () -> transactionService.transfer(
                        20L, 1L, 2L, new BigDecimal("100.00")));

        assertFalse(transactionDao.transferCalled);
    }

    @Test
    void shouldRejectTransferFromFrozenAccount() {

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
                () -> transactionService.transfer(
                        10L, 1L, 2L, new BigDecimal("100.00")));

        assertFalse(transactionDao.transferCalled);
    }

    @Test
    void shouldRejectTransferToFrozenAccount() {

        destinationAccount = new BankAccount(
                2L,
                10L,
                "9876543210",
                AccountType.SAVINGS,
                new BigDecimal("100.00"),
                AccountStatus.FROZEN,
                Instant.now()
        );

        assertThrows(InvalidAccountStatusException.class,
                () -> transactionService.transfer(
                        10L, 1L, 2L, new BigDecimal("100.00")));

        assertFalse(transactionDao.transferCalled);
    }

    @Test
    void shouldRejectTransferFromClosedAccount() {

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
                () -> transactionService.transfer(
                        10L, 1L, 2L, new BigDecimal("100.00")));

        assertFalse(transactionDao.transferCalled);
    }

    @Test
    void shouldRejectTransferToClosedAccount() {

        destinationAccount = new BankAccount(
                2L,
                10L,
                "9876543210",
                AccountType.SAVINGS,
                BigDecimal.ZERO,
                AccountStatus.CLOSED,
                Instant.now()
        );

        assertThrows(InvalidAccountStatusException.class,
                () -> transactionService.transfer(
                        10L, 1L, 2L, new BigDecimal("100.00")));

        assertFalse(transactionDao.transferCalled);
    }

    // Fake AccountDao

    private class FakeAccountDao implements AccountDao {

        @Override
        public Optional<BankAccount> findById(long accountId) {

            if (account.accountId() == accountId) {
                return Optional.of(account);
            }

            if (destinationAccount.accountId() == accountId) {
                return Optional.of(destinationAccount);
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
        public boolean closeAccount(long customerId,
                                    long accountId) {
            throw new UnsupportedOperationException();
        }
    }

    // Fake TransactionDao

    private class FakeTransactionDao implements TransactionDao {

        private boolean depositCalled = false;
        private boolean withdrawCalled = false;
        private boolean transferCalled = false;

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
        public void withdraw(long customerId,
                             long accountId,
                             BigDecimal amount) {

            withdrawCalled = true;

            account = new BankAccount(
                    account.accountId(),
                    account.customerId(),
                    account.accountNumber(),
                    account.type(),
                    account.balance().subtract(amount),
                    account.status(),
                    account.createdAt()
            );
        }

        @Override
        public void transfer(long customerId,
                             long sourceAccountId,
                             long destinationAccountId,
                             BigDecimal amount) {

            assertEquals(account.customerId(), customerId);
            assertEquals(account.accountId(), sourceAccountId);
            assertEquals(destinationAccount.accountId(),
                    destinationAccountId);

            transferCalled = true;

            account = new BankAccount(
                    account.accountId(),
                    account.customerId(),
                    account.accountNumber(),
                    account.type(),
                    account.balance().subtract(amount),
                    account.status(),
                    account.createdAt()
            );

            destinationAccount = new BankAccount(
                    destinationAccount.accountId(),
                    destinationAccount.customerId(),
                    destinationAccount.accountNumber(),
                    destinationAccount.type(),
                    destinationAccount.balance().add(amount),
                    destinationAccount.status(),
                    destinationAccount.createdAt()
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
