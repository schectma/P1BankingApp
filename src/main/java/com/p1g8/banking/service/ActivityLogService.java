package com.p1g8.banking.service;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.dao.LogDao;
import com.p1g8.banking.exception.DataAccessException;
import com.p1g8.banking.model.ActionType;
import com.p1g8.banking.model.Log;

import java.time.Instant;

public class ActivityLogService {
    private final LogDao logDao;
    private final AccountDao accountDao;

    public ActivityLogService(LogDao logDao, AccountDao accountDao) {
        this.logDao = logDao;
        this.accountDao = accountDao;
    }

    //Record a significant employee action on an account, according to US-40
    //US-46: a logging failure is reported but never undoes the completed action
    public void record(long employeeId, long accountId, ActionType type, String details) {
        try {
            long customerId = accountDao.findById(accountId)
                    .orElseThrow(() -> new IllegalStateException("Account not found: " + accountId))
                    .customerId();
            logDao.create(new Log(employeeId, customerId, accountId, type, details, Instant.now()));
        } catch (RuntimeException e) {
            throw new DataAccessException("Action completed but the activity log could not be saved", e);
        }
    }
}
