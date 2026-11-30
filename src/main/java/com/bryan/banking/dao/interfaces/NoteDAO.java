package com.bryan.banking.dao.interfaces;

import java.util.List;

import com.bryan.banking.model.AccountNote;

public interface NoteDAO {

    /** Saves a new note and returns it with its id filled in. */
    AccountNote save(AccountNote note);

    /** Returns the notes on one account, newest first. */
    List<AccountNote> findByAccountId(int accountId);

        /** accountId null means all accounts. matchAll false means "any of these tags". */
    List<AccountNote> findByTags(List<String> tags, boolean matchAll, Integer accountId);

    List<String> findAllTags();
}