package com.p1g8.banking.service;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.dao.TransactionDao;
import com.p1g8.banking.dao.TransferDao;
import com.p1g8.banking.exception.*;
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
        if(account.status() == AccountStatus.FROZEN){
            throw new InvalidAccountStatusException("This account is frozen. Please contact the bank.");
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
        if(account.status() == AccountStatus.FROZEN){
            throw new InvalidAccountStatusException("This account is frozen. Please contact the bank.");
        }
        if(account.status() != AccountStatus.ACTIVE){
            throw new InvalidAccountStatusException("Account is not active");
        }
        if(account.balance().compareTo(amount) < 0){
            throw new ValidationException("Insufficient balance");
        }
        transactionDao.withdraw(customerId, accountId, amount);
    }

    //Transfer Money according to US-13, 14, and 15
    public void transfer(long customerId, long sourceAccountId, long destinationAccountId, BigDecimal amount){
        if(customerId <= 0 || sourceAccountId <= 0 || destinationAccountId <= 0){
            throw new ValidationException("Invalid customer or account Id");
        }
        if(sourceAccountId == destinationAccountId){
            throw new ValidationException("Cannot transfer to the same account");
        }
        if(amount == null || amount.compareTo(BigDecimal.ZERO) <=0){
            throw new ValidationException("Transfer amount must be positive.");
        }
        BankAccount sourceAccount = accountDao.findById(sourceAccountId).orElseThrow(() -> new AccountNotFoundException("Source account not found"));
        BankAccount destinationAccount = accountDao.findById(destinationAccountId).orElseThrow(() -> new AccountNotFoundException("Destination account not found"));

        if(sourceAccount.customerId() != customerId){
            throw new UnauthorizedAccessException("You do not own this account");
        }
        if(sourceAccount.status() == AccountStatus.FROZEN || destinationAccount.status() == AccountStatus.FROZEN){
            throw new InvalidAccountStatusException("This account is frozen. Please contact the bank.");
        }
        if(sourceAccount.status() != AccountStatus.ACTIVE){
            throw new InvalidAccountStatusException("Source account is not active.");
        }
        if(destinationAccount.status() != AccountStatus.ACTIVE){
            throw new InvalidAccountStatusException("Destination account is not active");
        }
        if(sourceAccount.balance().compareTo(amount) < 0){
            throw new InsufficientFundsException("Insufficient balance.");
        }
        transactionDao.transfer(customerId, sourceAccountId, destinationAccountId, amount);
    }
}
