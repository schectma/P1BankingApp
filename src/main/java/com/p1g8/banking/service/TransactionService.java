package com.p1g8.banking.service;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.dao.TransactionDao;
import com.p1g8.banking.exception.AccountNotFoundException;
import com.p1g8.banking.exception.InvalidAccountStatusException;
import com.p1g8.banking.exception.UnauthorizedAccessException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.AccountStatus;
import com.p1g8.banking.model.BankAccount;

import java.math.BigDecimal;

public class TransactionService {
    private final AccountDao accountDao;
    private final TransactionDao transactionDao;

    public TransactionService(AccountDao accountDao, TransactionDao transactionDao) {
        this.accountDao = accountDao;
        this.transactionDao = transactionDao;
    }

    //Deposit money into account, according to US 10
    public void deposit(long customerId, long accountId, BigDecimal amount){
        if(customerId <=0 || accountId <= 0){
            throw new ValidationException("Invalid customer or account Id");
        }
        if(amount == null || amount.compareTo(BigDecimal.ZERO) <= 0){
            throw new ValidationException("Deposit amount must be positive");
        }
        if(amount.stripTrailingZeros().scale() > 2){
            throw new ValidationException("Amount cannot exceed two decimal places");
        }
        BankAccount account = accountDao.findById(accountId).orElseThrow(() -> new AccountNotFoundException("Account not found"));

        if(account.customerId() != customerId){
            throw new UnauthorizedAccessException("You do not have access to this account.");
        }
        if(account.status() != AccountStatus.ACTIVE){
            throw new InvalidAccountStatusException("Account is not currenly active");
        }
        transactionDao.deposit(customerId, accountId, amount);
    }

    //Withdraw money from account, according to US 11 and US 12
    public void withdraw(long customerId, long accountId, BigDecimal amount){

        if(customerId <= 0 || accountId <= 0){
            throw new ValidationException("Invalid customer or account ID");
        }
        if(amount == null || amount.compareTo(BigDecimal.ZERO) <= 0){
            throw new ValidationException("Withdrawal amount must be positive");
        }
        BankAccount account = accountDao.findById(accountId).orElseThrow(() -> new AccountNotFoundException("Account not found"));

        if(account.customerId() != customerId){
            throw new UnauthorizedAccessException("You do not own this account.");
        }
        if(account.status() != AccountStatus.ACTIVE){
            throw new InvalidAccountStatusException("Account is not active");
        }
        if(account.balance().compareTo(amount) < 0){
            throw new ValidationException("Insufficient balance");
        }
        transactionDao.withdraw(customerId, accountId, amount);
    }
}
