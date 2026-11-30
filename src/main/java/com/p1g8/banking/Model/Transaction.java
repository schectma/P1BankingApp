
package com.p1g8.banking.model;

import java.math.BigDecimal;
import java.time.Instant;

public class Transaction {

    private long transactionId;
    public long accountId;
    private Long counterpartyAccountId;

    private TransactionType type;
    private BigDecimal amount;
    private BigDecimal resultingBalance;

    private Long initiatedByEmployeeId;
    private Instant createdAt;

    public Transaction(
            long transactionId,
            long accountId,
            Long counterpartyAccountId,
            TransactionType type,
            BigDecimal amount,
            BigDecimal resultingBalance,
            Long initiatedByEmployeeId,
            Instant createdAt) {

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

    public Long getCounterpartyAccountId() {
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

    public Long getInitiatedByEmployeeId() {
        return initiatedByEmployeeId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}