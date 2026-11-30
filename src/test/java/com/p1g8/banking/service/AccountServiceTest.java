
package com.p1g8.banking.service;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.model.*;
import com.p1g8.banking.exception.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class AccountServiceTest {

    private AccountService accountService;
    private BankAccount account;
    private FakeAccountDao accountDao;

    @BeforeEach
    void setUp() {

        account = new BankAccount(
                1L,
                100L,
                "1234567890",
                AccountType.CHECKING,
                new BigDecimal("500.00"),
                AccountStatus.ACTIVE,
                Instant.now()
        );

        accountDao = new FakeAccountDao();
        accountService = new AccountService(accountDao);
    }

    // US-07: View customer accounts

    @Test
    void shouldReturnCustomerAccounts() {

        List<BankAccount> accounts =
                accountService.getCustomerAccounts(100L);

        assertEquals(1, accounts.size());
        assertEquals(account, accounts.get(0));
    }

    @Test
    void shouldReturnEmptyListWhenNoAccountsExist() {

        assertTrue(accountService
                .getCustomerAccounts(200L).isEmpty());
    }

    @Test
    void shouldRejectInvalidCustomerId() {

        assertThrows(ValidationException.class,
                () -> accountService.getCustomerAccounts(0L));
    }

    @Test
    void shouldReturnOwnedAccount() {

        BankAccount result =
                accountService.getCustomerAccount(100L, 1L);

        assertEquals(account, result);
    }

    @Test
    void shouldRejectAccountNotFound() {

        assertThrows(AccountNotFoundException.class,
                () -> accountService.getCustomerAccount(
                        100L, 999L));
    }

    @Test
    void shouldRejectUnauthorizedAccountAccess() {

        assertThrows(UnauthorizedAccessException.class,
                () -> accountService.getCustomerAccount(
                        200L, 1L));
    }

    @Test
    void shouldRejectInvalidAccountId() {

        assertThrows(ValidationException.class,
                () -> accountService.getCustomerAccount(
                        100L, 0L));
    }

    // US-08: View account balance

    @Test
    void shouldReturnAccountBalance() {

        BigDecimal balance =
                accountService.getBalance(100L, 1L);

        assertEquals(new BigDecimal("500.00"), balance);
    }

    @Test
    void shouldRejectUnauthorizedBalanceAccess() {

        assertThrows(UnauthorizedAccessException.class,
                () -> accountService.getBalance(200L, 1L));
    }

    // US-09: Close an eligible account

    @Test
    void shouldCloseEligibleAccount() {

        accountDao.updateBalance(1L, BigDecimal.ZERO);

        accountService.closeAccount(100L, 1L);

        assertEquals(AccountStatus.CLOSED,
                accountDao.findById(1L)
                        .orElseThrow().status());
    }

    @Test
    void shouldRejectClosingAccountWithNonZeroBalance() {

        assertThrows(ValidationException.class,
                () -> accountService.closeAccount(100L, 1L));

        assertEquals(AccountStatus.ACTIVE, account.status());
    }

    @Test
    void shouldRejectClosingFrozenAccount() {

        accountDao.updateBalance(1L, BigDecimal.ZERO);

        accountDao.updateStatus(1L, AccountStatus.FROZEN);

        assertThrows(ValidationException.class,
                () -> accountService.closeAccount(100L, 1L));

        assertEquals(AccountStatus.FROZEN, account.status());
    }

    @Test
    void shouldRejectClosingAlreadyClosedAccount() {

        accountDao.updateBalance(1L, BigDecimal.ZERO);

        accountDao.updateStatus(1L, AccountStatus.CLOSED);

        assertThrows(ValidationException.class,
                () -> accountService.closeAccount(100L, 1L));

        assertEquals(AccountStatus.CLOSED, account.status());
    }

    @Test
    void shouldRejectUnauthorizedAccountClosure() {

        accountDao.updateBalance(1L, BigDecimal.ZERO);

        assertThrows(UnauthorizedAccessException.class,
                () -> accountService.closeAccount(200L, 1L));

        assertEquals(AccountStatus.ACTIVE, account.status());
    }

    @Test
    void shouldRejectClosingNonexistentAccount() {

        assertThrows(AccountNotFoundException.class,
                () -> accountService.closeAccount(100L, 999L));
    }

    @Test
    void shouldRejectClosingWithInvalidCustomerId() {

        assertThrows(ValidationException.class,
                () -> accountService.closeAccount(0L, 1L));
    }

    @Test
    void shouldRejectClosingWithInvalidAccountId() {

        assertThrows(ValidationException.class,
                () -> accountService.closeAccount(100L, 0L));
    }

    @Test
    void shouldHideClosedAccountFromCustomerAccounts() {

        accountDao.updateBalance(1L, BigDecimal.ZERO);

        accountService.closeAccount(100L, 1L);

        assertTrue(accountService
                .getCustomerAccounts(100L).isEmpty());
    }

    @Test
    void shouldPreserveClosedAccountRecord() {

        accountDao.updateBalance(1L, BigDecimal.ZERO);

        accountService.closeAccount(100L, 1L);

        Optional<BankAccount> result =
                accountDao.findById(1L);

        assertTrue(result.isPresent());

        BankAccount closedAccount = result.orElseThrow();

        assertEquals(1L, closedAccount.accountId());
        assertEquals(100L, closedAccount.customerId());
        assertEquals("1234567890",
                closedAccount.accountNumber());
        assertEquals(AccountStatus.CLOSED,
                closedAccount.status());
    }

    @Test
    void shouldRejectClosureWhenDaoReturnsFalse() {

        accountDao.updateBalance(1L, BigDecimal.ZERO);

        accountDao.failClosure = true;

        assertThrows(ValidationException.class,
                () -> accountService.closeAccount(100L, 1L));

        assertEquals(AccountStatus.ACTIVE, account.status());
    }
@Test
void shouldRejectNullCustomerId() {
    assertThrows(
            ValidationException.class,
            () -> accountService.getCustomerAccounts(null));
}

    // Fake DAO for database-independent unit testing

    private class FakeAccountDao implements AccountDao {

        private boolean failClosure = false;

        @Override
        public BankAccount create(BankAccount account) {

            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<BankAccount> findById(long accountId) {

            return accountId == account.accountId()
                    ? Optional.of(account)
                    : Optional.empty();
        }

        @Override
        public Optional<BankAccount> findByAccountNumber(
                String accountNumber) {

            return account.accountNumber().equals(accountNumber)
                    ? Optional.of(account)
                    : Optional.empty();
        }

        @Override
        public List<BankAccount> findByCustomerId(
                long customerId) {

            return customerId == account.customerId()
                    ? List.of(account)
                    : List.of();
        }

        @Override
        public boolean updateStatus(
                long accountId, AccountStatus status) {

            if (accountId != account.accountId()) {
                return false;
            }

            account = new BankAccount(
                    account.accountId(),
                    account.customerId(),
                    account.accountNumber(),
                    account.type(),
                    account.balance(),
                    status,
                    account.createdAt()
            );

            return true;
        }

        @Override
        public boolean updateBalance(
                long accountId, BigDecimal balance) {

            if (accountId != account.accountId()) {
                return false;
            }

            account = new BankAccount(
                    account.accountId(),
                    account.customerId(),
                    account.accountNumber(),
                    account.type(),
                    balance,
                    account.status(),
                    account.createdAt()
            );

            return true;
        }

        @Override
        public boolean closeAccount(
                long accountId, long customerId) {

            if (failClosure
                    || accountId != account.accountId()
                    || customerId != account.customerId()
                    || account.status() != AccountStatus.ACTIVE
                    || account.balance()
                    .compareTo(BigDecimal.ZERO) != 0) {

                return false;
            }

            return updateStatus(
                    accountId, AccountStatus.CLOSED);
        }
    }
}
