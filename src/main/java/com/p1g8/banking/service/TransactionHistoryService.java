package com.p1g8.banking.service;

import com.p1g8.banking.dao.TransactionDao;
import com.p1g8.banking.model.Transaction;

import java.util.List;

public class TransactionHistoryService {

    private final AccountService accountService;
    private final TransactionDao transactionDao;

    public TransactionHistoryService(
            AccountService accountService,
            TransactionDao transactionDao) {
        this.accountService = accountService;
        this.transactionDao = transactionDao;
    }

    public List<Transaction> getTransactionHistory(
            long customerId,
            long accountId) {
        accountService.getCustomerAccount(customerId, accountId);
        return transactionDao.findByAccountId(accountId);
    }
}
