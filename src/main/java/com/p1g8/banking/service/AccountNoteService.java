package com.p1g8.banking.service;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.dao.AccountNoteDao;
import com.p1g8.banking.dao.EmployeeDao;
import com.p1g8.banking.exception.AccountNotFoundException;
import com.p1g8.banking.exception.UnauthorizedAccessException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.AccountNote;

import java.time.Instant;
import java.util.List;

public class AccountNoteService {
    static final String DEFAULT_TAG = "general";

    private final AccountDao accountDao;
    private final AccountNoteDao noteDao;
    private final EmployeeDao employeeDao;

    public AccountNoteService(AccountDao accountDao, AccountNoteDao noteDao, EmployeeDao employeeDao) {
        this.accountDao = accountDao;
        this.noteDao = noteDao;
        this.employeeDao = employeeDao;
    }

    //Add a text note to an account, according to US-27; untagged notes are "general"
    public AccountNote addNote(long employeeId, long accountId, String text) {
        return addNote(employeeId, accountId, text, DEFAULT_TAG);
    }

    //Add a note categorized by a tag, according to US-28
    public AccountNote addNote(long employeeId, long accountId, String text, String tag) {
        if (employeeId <= 0 || accountId <= 0) {
            throw new ValidationException("Invalid employee or account ID");
        }
        if (text == null || text.isBlank()) {
            throw new ValidationException("Note text is required");
        }
        employeeDao.findById(employeeId)
                .orElseThrow(() -> new UnauthorizedAccessException("Only employees can add account notes"));
        accountDao.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException("Account not found"));

        return noteDao.create(new AccountNote(accountId, employeeId, text.trim(),
                List.of(tag == null || tag.isBlank() ? DEFAULT_TAG : tag.trim()), null, Instant.now()));
    }
}
