package com.bryan.banking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import com.bryan.banking.dao.InMemoryAccountDAO;
import com.bryan.banking.dao.InMemoryLogDAO;
import com.bryan.banking.dao.InMemoryNoteDAO;
import com.bryan.banking.exception.BankingException;
import com.bryan.banking.model.Account;
import com.bryan.banking.model.AccountNote;
import com.bryan.banking.model.AccountType;
import com.bryan.banking.model.ActionType;
import com.bryan.banking.model.Employee;

class NoteAndLogRoleTest {

    private static final String DENIED = "Employee authorization required.";

    private InMemoryNoteDAO notes;
    private InMemoryLogDAO logs;
    private NoteService noteService;
    private ActivityLogService logService;
    private Employee employee;
    private int accountId;

    @BeforeEach
    void setUp() {
        notes = new InMemoryNoteDAO();
        logs = new InMemoryLogDAO();
        logService = new ActivityLogService(logs);

        InMemoryAccountDAO accountDAO = new InMemoryAccountDAO();
        Account account = new Account();
        account.setCustomerId(1);
        account.setType(AccountType.CHECKING);
        accountDAO.create(account);
        accountId = account.getId();

        noteService = new NoteService(notes, logService, accountDAO);
        employee = new Employee(3, "emp3", "hash", "Employee 3", "emp3@bank.com", LocalDateTime.now());
    }

    @Test
    void everyNoteOperationRejectsACallerWhoIsNotAnEmployee() {
        assertDenied(() -> noteService.createNote(null, accountId, "text", List.of("general"), null));
        assertDenied(() -> noteService.flagSuspicious(null, accountId, "text", List.of(), null));
        assertDenied(() -> noteService.getNotes(null, accountId));
        assertDenied(() -> noteService.getNotesByEmployee(null, 3));
        assertDenied(() -> noteService.getNotesBetween(null, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 2)));
        assertDenied(() -> noteService.searchByTags(null, List.of("general"), false, null));
        assertDenied(() -> noteService.getTagsInUse(null));
        assertDenied(() -> noteService.getSuggestedTags(null));
        assertDenied(() -> noteService.getOtherTagsInUse(null));
        assertDenied(() -> noteService.getOpenSuspiciousFlags(null));
    }

    @Test
    void everyLogReadRejectsACallerWhoIsNotAnEmployee() {
        assertDenied(() -> logService.getLogs(null, accountId));
        assertDenied(() -> logService.getLogsByEmployee(null, 3));
        assertDenied(() -> logService.getLogsByAction(null, ActionType.CREATE_NOTE));
        assertDenied(() -> logService.getLogsBetween(null, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 2)));
    }

    @Test
    void aRejectedCallSavesNoNoteAndWritesNoLog() {
        assertThrows(BankingException.class,
                () -> noteService.createNote(null, accountId, "text", List.of("general"), null));
        assertThrows(BankingException.class,
                () -> noteService.flagSuspicious(null, accountId, "text", List.of(), null));

        assertEquals(0, notes.findByAccountId(accountId).size());
        assertEquals(0, logs.findByAccountId(accountId).size());
    }

    @Test
    void theNoteAuthorComesFromTheEmployeeObject() {
        AccountNote saved = noteService.createNote(employee, accountId, "Called", List.of("customer-contact"), null);

        assertEquals(3, saved.getEmployeeId());
        assertEquals(3, logs.findByAccountId(accountId).get(0).getEmployeeId());
    }

    @Test
    void notesOnAnAccountThatDoesNotExistAreRejectedAndNothingIsSaved() {
        assertThrows(BankingException.class,
                () -> noteService.createNote(employee, 999, "text", List.of("general"), null));
        assertThrows(BankingException.class,
                () -> noteService.flagSuspicious(employee, 999, "text", List.of(), null));
        assertThrows(BankingException.class, () -> noteService.getNotes(employee, 999));

        assertEquals(0, notes.findByAccountId(999).size());
        assertEquals(0, logs.findByAccountId(999).size());
    }

    private void assertDenied(Executable call) {
        BankingException error = assertThrows(BankingException.class, call);
        assertEquals(DENIED, error.getMessage());
    }
}
