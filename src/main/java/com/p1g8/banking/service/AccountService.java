package com.p1g8.banking.service;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.exception.AccountNotFoundException;
import com.p1g8.banking.exception.InvalidAccountStatusException;
import com.p1g8.banking.exception.UnauthorizedAccessException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.AccountStatus;
import com.p1g8.banking.model.AccountType;
import com.p1g8.banking.model.BankAccount;
import java.security.SecureRandom;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class AccountService {

    private final AccountDao accountDao;
    private final SecureRandom random = new SecureRandom();

    public AccountService(AccountDao accountDao) {
        this.accountDao = accountDao;
    }

    //View all customer accounts
    public List<BankAccount> getCustomerAccounts (Long customerId){
        if(customerId == null || customerId <=0){
            throw new ValidationException("Invalid customer Id");
        }
       List<BankAccount> accounts = accountDao.findByCustomerId(customerId);
        List<BankAccount> visibleAccounts = new ArrayList<>();

        for(BankAccount account : accounts){
            if(account.status() != AccountStatus.CLOSED){
                visibleAccounts.add(account);
            }
        }
        return visibleAccounts;
    }

    //Validate account ownership
    public BankAccount getCustomerAccount (long customerId, long accountId){
        if(customerId <=0 || accountId <=0){
            throw new ValidationException("Invalid customer or account ID.");
        }
        BankAccount account = accountDao.findById(accountId).orElseThrow(() ->
                new AccountNotFoundException("Account not found."));

        if(account.customerId() != customerId){
            throw new UnauthorizedAccessException("You don't have access to this account.");
        }
        return account;
    }

    //View the balance of account
    public BigDecimal getBalance(long customerId, long accountId){
        return getCustomerAccount(customerId, accountId).balance();
    }

    //Let's open checking account according to US-5
    public BankAccount openCheckingAccount(long customerId){
        return openAccount(customerId, AccountType.CHECKING);
    }

    //Let's open savings account according to Us-6
    public BankAccount openSavingsAccount(long customerId){
        return openAccount(customerId, AccountType.SAVINGS);
    }

    //Here is the account creation logic
    private BankAccount openAccount(long customerId, AccountType type){
        if(customerId <=0){
            throw new ValidationException("Invalid customer Id.");
        }

        BankAccount account = new BankAccount(0L, customerId, generateAccountNumber(), type, new BigDecimal("0.00"), AccountStatus.ACTIVE, Instant.now());
        return accountDao.create(account);
    }

    private String generateAccountNumber(){
        StringBuilder number = new StringBuilder();
        number.append(random.nextInt(9) + 1); //Generates a random number between 1 and 9
        for(int i =0; i<9; i++){
            number.append(random.nextInt(10)); //Generates a random number between 0 and 9 -- combining a/c no looks like 4627382018
        }
        return number.toString();
    }

    //Close an eligible account - based on US-9
    public void closeAccount(long customerId, long accountId){
        BankAccount account = getCustomerAccount(customerId, accountId);
        if(account.status() == AccountStatus.FROZEN){
            throw new InvalidAccountStatusException("This account is frozen. Please contact the bank.");
        }
        if(account.status() != AccountStatus.ACTIVE){
            throw new ValidationException("Only active accounts can be closed. ");
        }
        if(account.balance().compareTo(BigDecimal.ZERO) !=0){
            throw new ValidationException("Account balance must be zero before closing.");
        }
        if(!accountDao.closeAccount(customerId, accountId)){
            throw new ValidationException("Unable to close account.");
        }
    }
}
