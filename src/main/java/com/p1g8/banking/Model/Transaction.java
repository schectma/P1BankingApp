package com.p1g8.banking.model;

import java.math.BigDecimal;
import java.time.Instant;

public class Transaction {
    private long transactionId;

    private long accountId;
    private long counterpartyAccountId;

    private TransactionType type;
    private BigDecimal amount;
    private BigDecimal resultingBalance;

    private long initiatedByEmployeeId;
    private Instant createdAt;

    public Transaction(){

    }

    public Transaction(long transactionId, long accountId, long counterpartyAccountId, TransactionType type, BigDecimal amount, BigDecimal resultingBalance, long initiatedByEmployeeId, Instant createdAt) {
        this.transactionId = transactionId;
        this.accountId = accountId;
        this.counterpartyAccountId = counterpartyAccountId;
        this.type = type;
        this.amount = amount;
        this.resultingBalance = resultingBalance;
        this.initiatedByEmployeeId = initiatedByEmployeeId;
        this.createdAt = createdAt;
    }

    public long getTransactionId() {
        return transactionId;
    }

    public long getAccountId() {
        return accountId;
    }

    public long getCounterpartyAccountId() {
        return counterpartyAccountId;
    }

    public TransactionType getType() {
        return type;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public BigDecimal getResultingBalance() {
        return resultingBalance;
    }

    public long getInitiatedByEmployeeId() {
        return initiatedByEmployeeId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
