package com.p1g8.banking.model;

import java.time.Instant;

public class LogFilter {
    private final Long accountId;
    private final Long employeeId;
    private final ActionType actionType;
    private final Instant from;
    private final Instant toExclusive;

    public LogFilter(
            Long accountId,
            Long employeeId,
            ActionType actionType,
            Instant from,
            Instant toExclusive) {
        this.accountId = accountId;
        this.employeeId = employeeId;
        this.actionType = actionType;
        this.from = from;
        this.toExclusive = toExclusive;
    }

    public Long getAccountId() {
        return accountId;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    public ActionType getActionType() {
        return actionType;
    }

    public Instant getFrom() {
        return from;
    }

    public Instant getToExclusive() {
        return toExclusive;
    }
}
