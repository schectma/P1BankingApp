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
        if (accountId <= 0) {
            throw new IllegalArgumentException("accountId must be positive");
        }
        if ((from == null) != (toExclusive == null)) {
            throw new IllegalArgumentException(
                    "Both date bounds must be provided");
        }
        if (from != null && !from.isBefore(toExclusive)) {
            throw new IllegalArgumentException(
                    "from must be before toExclusive");
        }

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
