package com.p1g8.banking.service;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.dao.TransferDao;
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

// US-22: Employee wire transfer
class WireTransferServiceTest {

    private AccountDao accountDao;
    private TransferDao transferDao;
    private WireTransferService service;

    @BeforeEach
    void setUp() {
        accountDao = mock(AccountDao.class);
        transferDao = mock(TransferDao.class);
        service = new WireTransferService(accountDao, transferDao);
        givenAccount(1L, "500.00", AccountStatus.ACTIVE);
        givenAccount(2L, "50.00", AccountStatus.ACTIVE);
    }

    private void givenAccount(long id, String balance, AccountStatus status) {
        when(accountDao.findById(id)).thenReturn(Optional.of(new BankAccount(
                id, 10L + id, "000000000" + id, AccountType.CHECKING,
                new BigDecimal(balance), status, Instant.now())));
    }

    @Test
    void shouldTransferBetweenAnyCustomersAccounts() {
        service.wireTransfer(99L, 1L, 2L, new BigDecimal("100.00"));

        verify(transferDao).transfer(1L, 2L, new BigDecimal("100.00"));
    }

    @Test
    void shouldRejectInvalidAmount() {
        assertThrows(ValidationException.class, () -> service.wireTransfer(99L, 1L, 2L, null));
        assertThrows(ValidationException.class, () -> service.wireTransfer(99L, 1L, 2L, BigDecimal.ZERO));
        assertThrows(ValidationException.class, () -> service.wireTransfer(99L, 1L, 2L, new BigDecimal("1.001")));
        verify(transferDao, never()).transfer(anyLong(), anyLong(), any());
    }

    @Test
    void shouldRejectSameAccount() {
        assertThrows(ValidationException.class, () -> service.wireTransfer(99L, 1L, 1L, BigDecimal.TEN));
    }

    @Test
    void shouldRejectInsufficientFunds() {
        assertThrows(ValidationException.class, () -> service.wireTransfer(99L, 2L, 1L, new BigDecimal("50.01")));
        verify(transferDao, never()).transfer(anyLong(), anyLong(), any());
    }

    @Test
    void shouldRejectNonActiveAccount() {
        givenAccount(2L, "50.00", AccountStatus.FROZEN);

        assertThrows(InvalidAccountStatusException.class, () -> service.wireTransfer(99L, 1L, 2L, BigDecimal.TEN));
        assertThrows(InvalidAccountStatusException.class, () -> service.wireTransfer(99L, 2L, 1L, BigDecimal.TEN));
        verify(transferDao, never()).transfer(anyLong(), anyLong(), any());
    }

    @Test
    void shouldRejectMissingAccount() {
        when(accountDao.findById(2L)).thenReturn(Optional.empty());

        assertThrows(AccountNotFoundException.class, () -> service.wireTransfer(99L, 1L, 2L, BigDecimal.TEN));
    }
}
