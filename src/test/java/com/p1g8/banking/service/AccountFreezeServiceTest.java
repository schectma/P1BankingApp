package com.p1g8.banking.service;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.exception.AccountNotFoundException;
import com.p1g8.banking.exception.InvalidAccountStatusException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.AccountStatus;
import com.p1g8.banking.model.AccountType;
import com.p1g8.banking.model.BankAccount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// US-24: Freeze account
class AccountFreezeServiceTest {

    private AccountDao accountDao;
    private AccountFreezeService service;

    @BeforeEach
    void setUp() {
        accountDao = mock(AccountDao.class);
        service = new AccountFreezeService(accountDao);
    }

    private void givenAccount(AccountStatus status) {
        when(accountDao.findById(1L)).thenReturn(Optional.of(new BankAccount(
                1L, 10L, "1234567890", AccountType.CHECKING, new BigDecimal("100.00"), status, Instant.now())));
    }

    @Test
    void shouldFreezeActiveAccount() {
        givenAccount(AccountStatus.ACTIVE);
        when(accountDao.updateStatus(1L, AccountStatus.FROZEN)).thenReturn(true);

        service.freezeAccount(99L, 1L);

        verify(accountDao).updateStatus(1L, AccountStatus.FROZEN);
    }

    @Test
    void shouldRejectNonActiveAccount() {
        givenAccount(AccountStatus.FROZEN);
        assertThrows(InvalidAccountStatusException.class, () -> service.freezeAccount(99L, 1L));

        givenAccount(AccountStatus.CLOSED);
        assertThrows(InvalidAccountStatusException.class, () -> service.freezeAccount(99L, 1L));
        verify(accountDao, never()).updateStatus(anyLong(), any());
    }

    @Test
    void shouldRejectMissingAccount() {
        when(accountDao.findById(1L)).thenReturn(Optional.empty());

        assertThrows(AccountNotFoundException.class, () -> service.freezeAccount(99L, 1L));
    }

    @Test
    void shouldRejectInvalidIds() {
        assertThrows(ValidationException.class, () -> service.freezeAccount(0L, 1L));
        assertThrows(ValidationException.class, () -> service.freezeAccount(99L, 0L));
    }
}
