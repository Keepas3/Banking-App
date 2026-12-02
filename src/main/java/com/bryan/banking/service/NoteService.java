package com.bryan.banking.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.bryan.banking.dao.interfaces.AccountDAO;
import com.bryan.banking.dao.interfaces.NoteDAO;
import com.bryan.banking.exception.BankingException;
import com.bryan.banking.model.AccountNote;
import com.bryan.banking.model.ActionType;
import com.bryan.banking.model.Employee;
import com.bryan.banking.util.SuggestedTags;
import com.bryan.banking.util.TagNormalizer;

public class NoteService {

    private final NoteDAO noteDAO;
    private final ActivityLogService logService;
    private final AccountDAO accountDAO;

    public NoteService(NoteDAO noteDAO, ActivityLogService logService) {
        this(noteDAO, logService, null);
    }

    public NoteService(NoteDAO noteDAO, ActivityLogService logService, AccountDAO accountDAO) {
        this.noteDAO = noteDAO;
        this.logService = logService;
        this.accountDAO = accountDAO;
    }

    public AccountNote createNote(Employee employee, int accountId, String text, List<String> tags, Integer relatedTransactionId) {
        requireEmployee(employee);
        requireAccountExists(accountId);
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Note text cannot be blank");
        }
        List<String> cleanTags = TagNormalizer.normalize(tags);

        AccountNote saved = noteDAO.save(new AccountNote(accountId, Instant.now(), employee.getId(),
                null, relatedTransactionId, cleanTags, text.trim()));

        logService.record(employee.getId(), ActionType.CREATE_NOTE, accountId, null, "Created a note");
        return saved;
    }

    public List<AccountNote> getNotes(Employee employee, int accountId) {
        requireEmployee(employee);
        requireAccountExists(accountId);
        return noteDAO.findByAccountId(accountId);
    }

    public List<AccountNote> getNotesByEmployee(Employee employee, int authorId) {
        requireEmployee(employee);
        return noteDAO.findByEmployeeId(authorId);
    }

    public List<AccountNote> getNotesBetween(Employee employee, LocalDate from, LocalDate to) {
        requireEmployee(employee);
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("Start date cannot be after end date");
        }
        ZoneId zone = ZoneId.systemDefault();
        Instant start = from.atStartOfDay(zone).toInstant();
        Instant end = to.plusDays(1).atStartOfDay(zone).toInstant();
        return noteDAO.findByDateRange(start, end);
    }

    public List<AccountNote> searchByTags(Employee employee, List<String> tags, boolean matchAll, Integer accountId) {
        requireEmployee(employee);
        return noteDAO.findByTags(TagNormalizer.normalize(tags), matchAll, accountId);
    }

    public List<String> getTagsInUse(Employee employee) {
        requireEmployee(employee);
        return noteDAO.findAllTags();
    }

    public List<String> getSuggestedTags(Employee employee) {
        requireEmployee(employee);
        return SuggestedTags.STARTER;
    }

    public List<String> getOtherTagsInUse(Employee employee) {
        requireEmployee(employee);
        return noteDAO.findAllTags().stream()
                .filter(tag -> !SuggestedTags.STARTER.contains(tag))
                .sorted()
                .toList();
    }

    public AccountNote flagSuspicious(Employee employee, int accountId, String text,
                                      List<String> extraTags, Integer relatedTransactionId) {
        requireEmployee(employee);
        List<String> tags = new ArrayList<>();
        tags.add(SuggestedTags.SUSPICIOUS_ACTIVITY);
        if (extraTags != null) {
            tags.addAll(extraTags);
        }
        return createNote(employee, accountId, text, tags, relatedTransactionId);
    }

    public List<AccountNote> getOpenSuspiciousFlags(Employee employee) {
        requireEmployee(employee);
        List<AccountNote> flagsAndResolutions = noteDAO.findByTags(
                List.of(SuggestedTags.SUSPICIOUS_ACTIVITY, SuggestedTags.RESOLVED), false, null);

        Map<Integer, AccountNote> latestFlag = new HashMap<>();
        Map<Integer, Instant> latestResolved = new HashMap<>();
        for (AccountNote note : flagsAndResolutions) {
            if (note.getTags().contains(SuggestedTags.SUSPICIOUS_ACTIVITY)) {
                latestFlag.merge(note.getAccountId(), note,
                        (a, b) -> a.getCreatedAt().isAfter(b.getCreatedAt()) ? a : b);
            }
            if (note.getTags().contains(SuggestedTags.RESOLVED)) {
                latestResolved.merge(note.getAccountId(), note.getCreatedAt(),
                        (a, b) -> a.isAfter(b) ? a : b);
            }
        }

        List<AccountNote> open = new ArrayList<>();
        for (AccountNote flag : latestFlag.values()) {
            Instant resolvedAt = latestResolved.get(flag.getAccountId());
            if (resolvedAt == null || !resolvedAt.isAfter(flag.getCreatedAt())) {
                open.add(flag);
            }
        }
        open.sort(Comparator.comparing(AccountNote::getCreatedAt).reversed());
        return open;
    }

    private void requireEmployee(Employee employee) {
        if (employee == null) {
            throw new BankingException("Employee authorization required.");
        }
    }

    private void requireAccountExists(int accountId) {
        if (accountDAO != null && accountDAO.findById(accountId).isEmpty()) {
            throw new BankingException("Account not found: " + accountId);
        }
    }
}
