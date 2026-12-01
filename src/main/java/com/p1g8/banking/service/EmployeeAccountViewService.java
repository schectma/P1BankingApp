package com.p1g8.banking.service;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.dao.EmployeeDao;
import com.p1g8.banking.exception.UnauthorizedAccessException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.ActionType;
import com.p1g8.banking.model.BankAccount;

import java.util.List;

public class EmployeeAccountViewService {
    private final AccountDao accountDao;
    private final EmployeeDao employeeDao;
    private final ActivityLogService activityLog;

    public EmployeeAccountViewService(AccountDao accountDao, EmployeeDao employeeDao, ActivityLogService activityLog) {
        this.accountDao = accountDao;
        this.employeeDao = employeeDao;
        this.activityLog = activityLog;
    }

    //Employee views a customer's accounts; each viewed account is logged, according to US-40
    public List<BankAccount> viewCustomerAccounts(long employeeId, long customerId) {
        if (employeeId <= 0 || customerId <= 0) {
            throw new ValidationException("Invalid employee or customer ID");
        }
        employeeDao.findById(employeeId)
                .orElseThrow(() -> new UnauthorizedAccessException("Only employees can view customer accounts"));
        List<BankAccount> accounts = accountDao.findByCustomerId(customerId);
        for (BankAccount account : accounts) {
            activityLog.record(employeeId, account.accountId(), ActionType.VIEW, "Account viewed");
        }
        return accounts;
    }
}
