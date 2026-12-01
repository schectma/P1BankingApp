package com.p1g8.banking.service;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.dao.EmployeeDao;
import com.p1g8.banking.exception.UnauthorizedAccessException;
import com.p1g8.banking.model.AccountStatus;
import com.p1g8.banking.model.AccountType;
import com.p1g8.banking.model.ActionType;
import com.p1g8.banking.model.BankAccount;
import com.p1g8.banking.model.Employee;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// US-40: Viewing customer accounts is logged
class EmployeeAccountViewServiceTest {

    private AccountDao accountDao;
    private EmployeeDao employeeDao;
    private ActivityLogService activityLog;
    private EmployeeAccountViewService service;

    @BeforeEach
    void setUp() {
        accountDao = mock(AccountDao.class);
        employeeDao = mock(EmployeeDao.class);
        activityLog = mock(ActivityLogService.class);
        service = new EmployeeAccountViewService(accountDao, employeeDao, activityLog);
    }

    @Test
    void shouldLogEachViewedAccount() {
        when(employeeDao.findById(5L)).thenReturn(Optional.of(new Employee(5L, "Ann", "Lee", "alee", "hash", Instant.now())));
        when(accountDao.findByCustomerId(10L)).thenReturn(List.of(
                new BankAccount(1L, 10L, "1111111111", AccountType.CHECKING, BigDecimal.TEN, AccountStatus.ACTIVE, Instant.now()),
                new BankAccount(2L, 10L, "2222222222", AccountType.SAVINGS, BigDecimal.TEN, AccountStatus.ACTIVE, Instant.now())));

        assertEquals(2, service.viewCustomerAccounts(5L, 10L).size());

        verify(activityLog).record(5L, 1L, ActionType.VIEW, "Account viewed");
        verify(activityLog).record(5L, 2L, ActionType.VIEW, "Account viewed");
    }

    @Test
    void shouldRejectNonEmployee() {
        when(employeeDao.findById(7L)).thenReturn(Optional.empty());

        assertThrows(UnauthorizedAccessException.class, () -> service.viewCustomerAccounts(7L, 10L));

        verify(activityLog, never()).record(anyLong(), anyLong(), any(), any());
    }
}
