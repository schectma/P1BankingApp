package com.p1g8.banking.dao;

import com.p1g8.banking.model.AccountNote;
import com.p1g8.banking.model.NoteFilter;

import java.util.List;
import java.util.Optional;

public interface AccountNoteDao {
    AccountNote create(AccountNote note);
    Optional<AccountNote> findByText(String text);
    List<AccountNote> findByAccountId(long accountId);
    List<AccountNote> findByFilter(NoteFilter filter);
    List<String> findDistinctTags();
}
