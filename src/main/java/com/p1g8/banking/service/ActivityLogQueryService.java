package com.p1g8.banking.service;

import com.p1g8.banking.dao.EmployeeDao;
import com.p1g8.banking.dao.LogDao;
import com.p1g8.banking.exception.UnauthorizedAccessException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.Log;
import com.p1g8.banking.model.LogFilter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class ActivityLogQueryService {
    private final LogDao logDao;
    private final EmployeeDao employeeDao;

    public ActivityLogQueryService(LogDao logDao, EmployeeDao employeeDao) {
        this.logDao = logDao;
        this.employeeDao = employeeDao;
    }

    //View which employees acted on an account and when, newest first, according to US-41
    public List<Log> getAccountLog(long employeeId, long accountId) {
        requireEmployee(employeeId);
        if (accountId <= 0) {
            throw new ValidationException("Invalid account ID");
        }
        return newestFirst(logDao.findByAccountId(accountId));
    }

    //Filter logs by employee, action type or date range, according to US-42
    public List<Log> searchLogs(long employeeId, LogFilter filter) {
        requireEmployee(employeeId);
        return newestFirst(logDao.findByFilter(filter));
    }

    private List<Log> newestFirst(List<Log> found) {
        List<Log> logs = new ArrayList<>(found);
        logs.sort(Comparator.comparing(Log::getCreatedAt).reversed());
        return logs;
    }

    private void requireEmployee(long employeeId) {
        employeeDao.findById(employeeId)
                .orElseThrow(() -> new UnauthorizedAccessException("Only employees can view activity logs"));
    }
}
