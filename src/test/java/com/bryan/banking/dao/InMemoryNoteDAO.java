package com.bryan.banking.dao;

import java.util.ArrayList;
import java.util.List;

import com.bryan.banking.dao.interfaces.NoteDAO;
import com.bryan.banking.model.AccountNote;

public class InMemoryNoteDAO implements NoteDAO {

    private final List<AccountNote> notes = new ArrayList<>();

    @Override
    public AccountNote save(AccountNote note) {
        notes.add(note);
        return note;
    }

    @Override
    public List<AccountNote> findByAccountId(int accountId) {
        return notes.stream().filter(n -> n.getAccountId() == accountId).toList();
    }

    @Override
    public List<AccountNote> findByTags(List<String> tags, boolean matchAll, Integer accountId) {
        return notes.stream()
                .filter(n -> accountId == null || n.getAccountId() == accountId)
                .filter(n -> matchAll ? n.getTags().containsAll(tags)
                        : tags.stream().anyMatch(n.getTags()::contains))
                .toList();
    }

    @Override
    public List<String> findAllTags() {
        return notes.stream().flatMap(n -> n.getTags().stream()).distinct().toList();
    }
    @Override 
    public List <AccountNote> findByEmployeeId(int employeeId) {
        return notes.stream().filter(n -> n.getEmployeeId() == employeeId).toList();
    }
}
