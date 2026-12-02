package com.p1g8.banking.service;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.dao.AccountNoteDao;
import com.p1g8.banking.dao.TransferDao;
import com.p1g8.banking.exception.AccountNotFoundException;
import com.p1g8.banking.exception.DataAccessException;
import com.p1g8.banking.exception.InvalidAccountStatusException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.exception.PostTransactionException;
import com.p1g8.banking.model.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public class WireTransferService {
    private final AccountDao accountDao;
    private final TransferDao transferDao;
    private final AccountNoteDao noteDao;
    private final ActivityLogService activityLog;

    public WireTransferService(AccountDao accountDao, TransferDao transferDao, AccountNoteDao noteDao,
                               ActivityLogService activityLog) {
        this.activityLog = activityLog;
        this.accountDao = accountDao;
        this.transferDao = transferDao;
        this.noteDao = noteDao;
    }

    //Employee wire transfer on a customer's behalf with a required note, according to US 22 and US 23
    public void wireTransfer(long employeeId, long sourceAccountId, long destinationAccountId, BigDecimal amount, String note) {
        if (employeeId <= 0 || sourceAccountId <= 0 || destinationAccountId <= 0) {
            throw new ValidationException("Invalid employee or account ID");
        }
        if (sourceAccountId == destinationAccountId) {
            throw new ValidationException("Source and destination accounts must differ");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Transfer amount must be positive");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new ValidationException("Amount cannot exceed two decimal places");
        }
        if (note == null || note.isBlank()) {
            throw new ValidationException("A note is required for a wire transfer");
        }
        BankAccount source = findAccount(sourceAccountId);
        BankAccount destination = findAccount(destinationAccountId);

        if (source.status() != AccountStatus.ACTIVE || destination.status() != AccountStatus.ACTIVE) {
            throw new InvalidAccountStatusException("Both accounts must be active");
        }
        if (source.balance().compareTo(amount) < 0) {
            throw new ValidationException("Insufficient balance");
        }
        transferDao.transfer(sourceAccountId, destinationAccountId, amount);

        // US-46: Report secondary failures without undoing the transfer.
        DataAccessException failure = null;

        try {
            noteDao.create(new AccountNote(sourceAccountId, employeeId,
                    note.trim(), List.of("wire-transfer"), null, Instant.now()));
        } catch (RuntimeException e) {
            failure = new PostTransactionException(
                    "Transfer completed but the note could not be saved", e);
        }

        // Save source account activity log.
        try {
            activityLog.record(employeeId, sourceAccountId, ActionType.TRANSFER,
                    "Wire transfer of " + amount + " to account " + destinationAccountId);
        } catch (DataAccessException e) {
            if (failure == null) {
                failure = new PostTransactionException("Transfer completed but the source account activity log could not be saved", e);
            } else {
                failure.addSuppressed(e);
            }
        }

        // Save destination account activity log independently.
        try {
            activityLog.record(employeeId, destinationAccountId, ActionType.TRANSFER,
                    "Wire transfer of " + amount + " from account " + sourceAccountId);
        } catch (DataAccessException e) {
            if (failure == null) {
                failure = new PostTransactionException("Transfer completed but the destination account activity log could not be saved", e);
            } else {
                failure.addSuppressed(e);
            }
        }

        // Report failure after attempting all secondary writes.
        if (failure != null) {
            throw failure;
        }
    }

    private BankAccount findAccount(long accountId) {
        return accountDao.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException("Account not found: " + accountId));
    }
}
