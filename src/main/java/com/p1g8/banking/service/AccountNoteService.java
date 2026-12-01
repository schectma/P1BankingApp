package com.p1g8.banking.service;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.dao.AccountNoteDao;
import com.p1g8.banking.dao.EmployeeDao;
import com.p1g8.banking.dao.TransactionDao;
import com.p1g8.banking.exception.AccountNotFoundException;
import com.p1g8.banking.exception.DataAccessException;
import com.p1g8.banking.exception.UnauthorizedAccessException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.AccountNote;
import com.p1g8.banking.model.ActionType;
import com.p1g8.banking.model.NoteFilter;
import com.p1g8.banking.model.Transaction;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

public class AccountNoteService {
    static final String DEFAULT_TAG = "general";
    static final String SUSPICIOUS_TAG = "suspicious-activity";
    static final String RESOLVED_TAG = "resolved";
    private static final List<String> SUGGESTED_TAGS =
            List.of(DEFAULT_TAG, "wire-transfer", SUSPICIOUS_TAG, "customer-contact");

    private final AccountDao accountDao;
    private final AccountNoteDao noteDao;
    private final EmployeeDao employeeDao;
    private final TransactionDao transactionDao;
    private final ActivityLogService activityLog;

    public AccountNoteService(AccountDao accountDao, AccountNoteDao noteDao, EmployeeDao employeeDao,
                              TransactionDao transactionDao, ActivityLogService activityLog) {
        this.activityLog = activityLog;
        this.transactionDao = transactionDao;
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
        return addNote(employeeId, accountId, text, Collections.singletonList(tag));
    }

    //Add a note with several tags so it appears under each of them, according to US-32
    public AccountNote addNote(long employeeId, long accountId, String text, List<String> tags) {
        List<String> normalized = TagNormalizer.normalizeAll(tags);
        return createNote(employeeId, accountId, text,
                normalized.isEmpty() ? List.of(DEFAULT_TAG) : normalized, null);
    }

    //Flag suspicious activity, optionally linked to a transaction, according to US-29
    public AccountNote flagSuspiciousActivity(long employeeId, long accountId, String text, Long transactionId) {
        if (transactionId != null) {
            Transaction transaction = transactionDao.findById(transactionId)
                    .orElseThrow(() -> new ValidationException("Transaction not found"));
            if (transaction.getAccountId() != accountId) {
                throw new ValidationException("Transaction does not belong to this account");
            }
        }
        return createNote(employeeId, accountId, text, List.of(SUSPICIOUS_TAG), transactionId);
    }

    private AccountNote createNote(long employeeId, long accountId, String text, List<String> tags, Long transactionId) {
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

        AccountNote note;
        try {
            note = noteDao.create(new AccountNote(accountId, employeeId, text.trim(),
                    tags, transactionId, Instant.now()));
        } catch (RuntimeException e) {
            throw new DataAccessException("The note could not be saved", e);
        }
        activityLog.record(employeeId, accountId, ActionType.NOTE, "Note added with tags " + tags);
        return note;
    }

    //View all notes on an account, newest first, according to US-30
    public List<AccountNote> getNotes(long employeeId, long accountId) {
        requireEmployee(employeeId);
        return newestFirst(noteDao.findByAccountId(accountId));
    }

    //Filter notes by tag, author or date range, according to US-31
    public List<AccountNote> searchNotes(long employeeId, NoteFilter filter) {
        requireEmployee(employeeId);
        return newestFirst(noteDao.findByFilter(filter));
    }

    //Search by one or more tags on one account (accountId set) or all accounts (null), according to US-34
    public List<AccountNote> searchByTags(long employeeId, Long accountId, List<String> tags, boolean matchAll) {
        List<String> normalized = TagNormalizer.normalizeAll(tags);
        if (normalized.isEmpty()) {
            throw new ValidationException("At least one tag is required");
        }
        return searchNotes(employeeId, new NoteFilter(accountId, null, normalized, matchAll, null, null));
    }

    //Tags to offer while writing a note, according to US-35
    public List<String> getSuggestedTags() {
        return SUGGESTED_TAGS;
    }

    //Tags already used on any note, sorted, so employees reuse them instead of making near-duplicates
    public List<String> getTagsInUse(long employeeId) {
        requireEmployee(employeeId);
        Set<String> tags = new TreeSet<>();
        for (AccountNote note : noteDao.findByFilter(new NoteFilter(null, null, null, false, null, null))) {
            tags.addAll(note.getTags());
        }
        return new ArrayList<>(tags);
    }

    //Accounts with a suspicious-activity note and no later "resolved" note, according to US-37
    public List<Long> getAccountsWithOpenSuspiciousFlags(long employeeId) {
        requireEmployee(employeeId);
        Map<Long, Instant> lastFlagged = new HashMap<>();
        Map<Long, Instant> lastResolved = new HashMap<>();
        NoteFilter filter = new NoteFilter(null, null, List.of(SUSPICIOUS_TAG, RESOLVED_TAG), false, null, null);
        for (AccountNote note : noteDao.findByFilter(filter)) {
            if (note.getTags().contains(SUSPICIOUS_TAG)) {
                lastFlagged.merge(note.getAccountId(), note.getCreatedAt(), this::later);
            }
            if (note.getTags().contains(RESOLVED_TAG)) {
                lastResolved.merge(note.getAccountId(), note.getCreatedAt(), this::later);
            }
        }
        List<Long> open = new ArrayList<>();
        for (Map.Entry<Long, Instant> flagged : lastFlagged.entrySet()) {
            Instant resolved = lastResolved.get(flagged.getKey());
            if (resolved == null || !resolved.isAfter(flagged.getValue())) {
                open.add(flagged.getKey());
            }
        }
        Collections.sort(open);
        return open;
    }

    private Instant later(Instant a, Instant b) {
        return a.isAfter(b) ? a : b;
    }

    private List<AccountNote> newestFirst(List<AccountNote> found) {
        List<AccountNote> notes = new ArrayList<>(found);
        notes.sort(Comparator.comparing(AccountNote::getCreatedAt).reversed());
        return notes;
    }

    private void requireEmployee(long employeeId) {
        employeeDao.findById(employeeId)
                .orElseThrow(() -> new UnauthorizedAccessException("Only employees can access account notes"));
    }
}
