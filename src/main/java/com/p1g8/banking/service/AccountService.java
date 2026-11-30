package com.p1g8.banking.service;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.exception.AccountNotFoundException;
import com.p1g8.banking.exception.UnauthorizedAccessException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.BankAccount;

import java.math.BigDecimal;
import java.util.List;

public class AccountService {

    private final AccountDao accountDao;

    public AccountService(AccountDao accountDao) {
        this.accountDao = accountDao;
    }

    //View all customer accounts
    public List<BankAccount> getCustomerAccounts (Long customerId){
        if(customerId <=0 || customerId == null){
            throw new ValidationException("Invalid customer Id");
        }
        return accountDao.findByCustomerId(customerId);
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

    //View balance of account
    public BigDecimal getBalance(long customerId, long accountId){
        return getCustomerAccount(customerId, accountId).balance();
    }
}
