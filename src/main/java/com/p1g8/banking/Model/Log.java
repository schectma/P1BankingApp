package com.p1g8.banking.model;

import java.time.Instant;

public class Log {
    private final long id;
    private final long employeeId;
    private final long customerId;
    private final long accountId;

    private final ActionType actionType;

    private final String details;
    private final Instant createdAt;

    public Log(
            long id,
            long employeeId,
            long customerId,
            long accountId,
            ActionType actionType,
            String details,
            Instant createdAt) {

        this.id = id;
        this.employeeId = employeeId;
        this.customerId = customerId;
        this.accountId = accountId;
        this.actionType = actionType;
        this.details = details;
        this.createdAt = createdAt;
    }

    public long getId() {
        return id;
    }

    public long getEmployeeId() {
        return employeeId;
    }

    public long getCustomerId() {
        return customerId;
    }

    public long getAccountId() {
        return accountId;
    }

    public ActionType getActionType() {
        return actionType;
    }

    public String getDetails() {
        return details;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
