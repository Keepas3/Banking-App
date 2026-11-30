package com.bryan.rules;

import java.time.Instant;
import java.util.List;

import com.bryan.storage.NoteData;
import com.bryan.records.AccountNote;
import com.bryan.records.ActionType;
import com.bryan.helpers.TagNormalizer;

/** Rules for creating and reading account notes. */
public class NoteService {

    private final NoteData noteData;
    private final ActivityLogService logService;

    public NoteService(NoteData noteData, ActivityLogService logService) {
        this.noteData = noteData;
        this.logService = logService;
    }

    public AccountNote createNote(long employeeId, long accountId, String text,
                                  List<String> tags, Long relatedTransactionId) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Note text cannot be blank");
        }
        List<String> cleanTags = TagNormalizer.normalize(tags);

        AccountNote saved = noteData.save(new AccountNote(accountId, Instant.now(), employeeId,
                null, relatedTransactionId, cleanTags, text.trim()));

        logService.record(employeeId, ActionType.CREATE_NOTE, accountId, null, "Created a note");
        return saved;
    }

    public List<AccountNote> getNotes(long accountId) {
        return noteData.findByAccountId(accountId);
    }

    /** Search terms are normalized the same way saved tags are. accountId null searches all accounts. */
    public List<AccountNote> searchByTags(List<String> tags, boolean matchAll, Long accountId) {
        return noteData.findByTags(TagNormalizer.normalize(tags), matchAll, accountId);
    }

    public List<String> getTagsInUse() {
        return noteData.findAllTags();
    }
}