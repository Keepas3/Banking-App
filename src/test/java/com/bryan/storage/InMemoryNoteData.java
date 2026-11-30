package com.bryan.storage;

import java.util.ArrayList;
import java.util.List;

import com.bryan.records.AccountNote;

/** Test double for NoteData that keeps notes in a list instead of MongoDB. */
public class InMemoryNoteData implements NoteData {

    private final List<AccountNote> notes = new ArrayList<>();

    @Override
    public AccountNote save(AccountNote note) {
        notes.add(note);
        return note;
    }

    @Override
    public List<AccountNote> findByAccountId(long accountId) {
        return notes.stream().filter(n -> n.getAccountId() == accountId).toList();
    }

    @Override
    public List<AccountNote> findByTags(List<String> tags, boolean matchAll, Long accountId) {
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
}
