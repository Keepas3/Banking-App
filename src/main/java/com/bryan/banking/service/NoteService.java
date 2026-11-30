package com.bryan.banking.service;

import java.time.Instant;
import java.util.List;

import com.bryan.banking.dao.interfaces.NoteDAO;
import com.bryan.banking.model.AccountNote;
import com.bryan.banking.model.ActionType;
import com.bryan.banking.util.TagNormalizer;

/** Rules for creating and reading account notes. */
public class NoteService {

    private final NoteDAO noteDAO;
    private final ActivityLogService logService;

    public NoteService(NoteDAO noteDAO, ActivityLogService logService) {
        this.noteDAO = noteDAO;
        this.logService = logService;
    }

    public AccountNote createNote(int employeeId, int accountId, String text,
                                  List<String> tags, Integer relatedTransactionId) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Note text cannot be blank");
        }
        List<String> cleanTags = TagNormalizer.normalize(tags);

        AccountNote saved = noteDAO.save(new AccountNote(accountId, Instant.now(), employeeId,
                null, relatedTransactionId, cleanTags, text.trim()));

        logService.record(employeeId, ActionType.CREATE_NOTE, accountId, null, "Created a note");
        return saved;
    }

    public List<AccountNote> getNotes(int accountId) {
        return noteDAO.findByAccountId(accountId);
    }

    /** Search terms are normalized the same way saved tags are. accountId null searches all accounts. */
    public List<AccountNote> searchByTags(List<String> tags, boolean matchAll, Integer accountId) {
        return noteDAO.findByTags(TagNormalizer.normalize(tags), matchAll, accountId);
    }

    public List<String> getTagsInUse() {
        return noteDAO.findAllTags();
    }
}