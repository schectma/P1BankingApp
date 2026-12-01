package com.p1g8.banking.service;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.dao.AccountNoteDao;
import com.p1g8.banking.exception.AccountNotFoundException;
import com.p1g8.banking.exception.DataAccessException;
import com.p1g8.banking.exception.InvalidAccountStatusException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.AccountNote;
import com.p1g8.banking.model.AccountStatus;
import com.p1g8.banking.model.BankAccount;

import java.time.Instant;
import java.util.List;

public class AccountFreezeService {
    private final AccountDao accountDao;
    private final AccountNoteDao noteDao;

    public AccountFreezeService(AccountDao accountDao, AccountNoteDao noteDao) {
        this.accountDao = accountDao;
        this.noteDao = noteDao;
    }

    //Freeze a compromised account, according to US 24
    public void freezeAccount(long employeeId, long accountId) {
        if (employeeId <= 0 || accountId <= 0) {
            throw new ValidationException("Invalid employee or account ID");
        }
        BankAccount account = accountDao.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException("Account not found"));

        if (account.status() != AccountStatus.ACTIVE) {
            throw new InvalidAccountStatusException("Only active accounts can be frozen");
        }
        if (!accountDao.updateStatus(accountId, AccountStatus.FROZEN)) {
            throw new ValidationException("Unable to freeze account");
        }
    }

    //Unfreeze a reviewed account with a required outcome note, according to US 25
    public void unfreezeAccount(long employeeId, long accountId, String note) {
        if (employeeId <= 0 || accountId <= 0) {
            throw new ValidationException("Invalid employee or account ID");
        }
        if (note == null || note.isBlank()) {
            throw new ValidationException("A note explaining the review outcome is required");
        }
        BankAccount account = accountDao.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException("Account not found"));

        if (account.status() != AccountStatus.FROZEN) {
            throw new InvalidAccountStatusException("Only frozen accounts can be unfrozen");
        }
        if (!accountDao.updateStatus(accountId, AccountStatus.ACTIVE)) {
            throw new ValidationException("Unable to unfreeze account");
        }
        // US-46: a note failure must not undo the completed status change, but must be reported
        try {
            noteDao.create(new AccountNote(accountId, employeeId, note.trim(),
                    List.of("general"), null, Instant.now()));
        } catch (RuntimeException e) {
            throw new DataAccessException("Account unfrozen but the note could not be saved", e);
        }
    }
}
