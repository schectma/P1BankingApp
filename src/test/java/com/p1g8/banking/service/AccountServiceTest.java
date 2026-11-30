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

        accountService = new AccountService(
                new FakeAccountDao());
    }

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

@Test
void shouldRejectNullCustomerId() {
    assertThrows(
            ValidationException.class,
            () -> accountService.getCustomerAccounts(null));
}

    // Fake DAO for database-independent unit testing
    private class FakeAccountDao implements AccountDao {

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
        public List<BankAccount> findByCustomerId(long customerId) {
            return customerId == account.customerId()
                    ? List.of(account)
                    : List.of();
        }

        @Override
        public boolean updateStatus(
                long accountId, AccountStatus status) {

            throw new UnsupportedOperationException();
        }

        @Override
        public boolean updateBalance(
                long accountId, BigDecimal balance) {

            throw new UnsupportedOperationException();
        }
    }
}