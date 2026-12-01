package com.bryan.banking.dao.interfaces;

import java.time.Instant;
import java.util.List;

import com.bryan.banking.model.AccountNote;

public interface NoteDAO {

    AccountNote save(AccountNote note);

    List<AccountNote> findByAccountId(int accountId);

    List<AccountNote> findByTags(List<String> tags, boolean matchAll, Integer accountId);

    List<String> findAllTags();

    List <AccountNote> findByEmployeeId(int employeeId);

    List<AccountNote> findByDateRange(Instant start, Instant end);
}