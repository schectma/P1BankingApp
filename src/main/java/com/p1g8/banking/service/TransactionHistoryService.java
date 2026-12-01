package com.p1g8.banking.service;

import com.p1g8.banking.dao.TransactionDao;
import com.p1g8.banking.model.Transaction;
import com.p1g8.banking.model.TransactionFilter;
import com.p1g8.banking.model.TransactionType;

import java.time.Instant;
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

    public List<Transaction> filterTransactionHistory(
            long customerId,
            long accountId,
            TransactionType type,
            Instant from,
            Instant toExclusive) {
        accountService.getCustomerAccount(customerId, accountId);
        return transactionDao.findByFilter(new TransactionFilter(
                accountId, type, from, toExclusive));
    }
}
