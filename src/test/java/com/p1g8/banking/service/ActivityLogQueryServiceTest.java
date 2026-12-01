package com.p1g8.banking.service;

import com.p1g8.banking.dao.EmployeeDao;
import com.p1g8.banking.dao.LogDao;
import com.p1g8.banking.exception.UnauthorizedAccessException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.ActionType;
import com.p1g8.banking.model.Employee;
import com.p1g8.banking.model.Log;
import com.p1g8.banking.model.LogFilter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

// US-41: View the activity log for an account
class ActivityLogQueryServiceTest {

    private LogDao logDao;
    private EmployeeDao employeeDao;
    private ActivityLogQueryService service;

    @BeforeEach
    void setUp() {
        logDao = mock(LogDao.class);
        employeeDao = mock(EmployeeDao.class);
        service = new ActivityLogQueryService(logDao, employeeDao);
        when(employeeDao.findById(5L)).thenReturn(Optional.of(new Employee(5L, "Ann", "Lee", "alee", "hash", Instant.now())));
    }

    @Test
    void shouldReturnAccountLogNewestFirst() {
        Log older = new Log(5L, 10L, 1L, ActionType.FREEZE, "Account frozen", Instant.parse("2026-01-01T00:00:00Z"));
        Log newer = new Log(6L, 10L, 1L, ActionType.UNFREEZE, "Account unfrozen", Instant.parse("2026-02-01T00:00:00Z"));
        when(logDao.findByAccountId(1L)).thenReturn(List.of(older, newer));

        assertEquals(List.of(newer, older), service.getAccountLog(5L, 1L));
    }

    @Test
    void shouldRejectNonEmployee() {
        when(employeeDao.findById(7L)).thenReturn(Optional.empty());

        assertThrows(UnauthorizedAccessException.class, () -> service.getAccountLog(7L, 1L));

        verify(logDao, never()).findByAccountId(anyLong());
    }

    @Test
    void shouldRejectInvalidAccountId() {
        assertThrows(ValidationException.class, () -> service.getAccountLog(5L, 0L));
    }

    // US-42: Filter activity logs
    @Test
    void shouldFilterLogsNewestFirst() {
        LogFilter filter = new LogFilter(null, 5L, ActionType.FREEZE, null, null);
        Log older = new Log(5L, 10L, 1L, ActionType.FREEZE, "Account frozen", Instant.parse("2026-01-01T00:00:00Z"));
        Log newer = new Log(5L, 11L, 2L, ActionType.FREEZE, "Account frozen", Instant.parse("2026-02-01T00:00:00Z"));
        when(logDao.findByFilter(filter)).thenReturn(List.of(older, newer));

        assertEquals(List.of(newer, older), service.searchLogs(5L, filter));
    }

    @Test
    void shouldRejectNonEmployeeFilter() {
        when(employeeDao.findById(7L)).thenReturn(Optional.empty());

        assertThrows(UnauthorizedAccessException.class,
                () -> service.searchLogs(7L, new LogFilter(null, null, null, null, null)));
    }
}
