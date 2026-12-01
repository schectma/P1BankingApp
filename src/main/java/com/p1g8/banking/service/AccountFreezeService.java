package com.p1g8.banking.service;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.exception.AccountNotFoundException;
import com.p1g8.banking.exception.InvalidAccountStatusException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.AccountStatus;
import com.p1g8.banking.model.BankAccount;

public class AccountFreezeService {
    private final AccountDao accountDao;

    public AccountFreezeService(AccountDao accountDao) {
        this.accountDao = accountDao;
    }

    //Freeze a compromised account, according to US 24
    public void freezeAccount(long employeeId, long accountId) {
        if (employeeId <= 0 || accountId <= 0) {
            throw new ValidationException("Invalid employee or account ID");
        }
        BankAccount account = accountDao.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException("Account not found"));

        if (account.status() != AccountStatus.ACTIVE) {
            throw new InvalidAccountStatusException("Only active accounts can be frozen");
        }
        if (!accountDao.updateStatus(accountId, AccountStatus.FROZEN)) {
            throw new ValidationException("Unable to freeze account");
        }
    }
}
