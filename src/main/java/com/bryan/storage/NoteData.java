package com.bryan.storage;

import java.util.List;

import com.bryan.records.AccountNote;

public interface NoteData {

    /** Saves a new note and returns it with its id filled in. */
    AccountNote save(AccountNote note);

    /** Returns the notes on one account, newest first. */
    List<AccountNote> findByAccountId(long accountId);

        /** accountId null means all accounts. matchAll false means "any of these tags". */
    List<AccountNote> findByTags(List<String> tags, boolean matchAll, Long accountId);

    List<String> findAllTags();
}