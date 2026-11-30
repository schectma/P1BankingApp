package com.p1g8.banking.model;

import java.time.Instant;

public class TransactionFilter {
    private final long accountId;
    private final TransactionType type;
    private final Instant from;
    private final Instant toExclusive;

    public TransactionFilter(
            long accountId,
            TransactionType type,
            Instant from,
            Instant toExclusive) {
        this.accountId = accountId;
        this.type = type;
        this.from = from;
        this.toExclusive = toExclusive;
    }

    public long getAccountId() {
        return accountId;
    }

    public TransactionType getType() {
        return type;
    }

    public Instant getFrom() {
        return from;
    }

    public Instant getToExclusive() {
        return toExclusive;
    }
}
