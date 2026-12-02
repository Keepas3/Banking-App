package com.bryan.banking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.bryan.banking.dao.InMemoryLogDAO;
import com.bryan.banking.dao.InMemoryNoteDAO;
import com.bryan.banking.model.AccountNote;
import com.bryan.banking.model.Employee;

class NoteServiceTest {

    private final InMemoryNoteDAO notes = new InMemoryNoteDAO();
    private final InMemoryLogDAO logs = new InMemoryLogDAO();
    private final NoteService service = new NoteService(notes, new ActivityLogService(logs));
    private final Employee employee3 = employee(3);
    private final Employee employee7 = employee(7);

    @Test
    void savesNoteWithCleanTagsAndLogsIt() {
        service.createNote(employee3, 42, "Called customer", List.of(" Customer Contact "), null);

        assertEquals(List.of("customer-contact"), service.getNotes(employee3, 42).get(0).getTags());
        assertEquals(1, logs.findByAccountId(42).size());
    }

    @Test
    void rejectsBlankText() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createNote(employee3, 42, "  ", List.of("general"), null));
        assertEquals(0, notes.findByAccountId(42).size());
    }

    @Test
    void findsNotesByTagEvenWhenTypedDifferently() {
        service.createNote(employee3, 42, "Odd transfer", List.of("Suspicious Activity"), null);
        service.createNote(employee3, 99, "Phone call", List.of("customer-contact"), null);

        assertEquals(1, service.searchByTags(employee3, List.of(" suspicious activity"), false, null).size());
    }

    @Test
    void findsNotesWrittenByOneEmployee() {
        service.createNote(employee3, 42, "Phone call", List.of("customer-contact"), null);
        service.createNote(employee7, 42, "Visit", List.of("customer-contact"), null);

        assertEquals(1, service.getNotesByEmployee(employee3, 3).size());
        assertEquals("Phone call", service.getNotesByEmployee(employee3, 3).get(0).getText());
    }

    @Test
    void findsNotesBetweenTwoDatesIncludingBothDays() {
        saveNoteOn(LocalDate.of(2026, 10, 31), "Too early");
        saveNoteOn(LocalDate.of(2026, 11, 1), "First day");
        saveNoteOn(LocalDate.of(2026, 11, 30), "Last day");
        saveNoteOn(LocalDate.of(2026, 12, 1), "Too late");

        List<AccountNote> found = service.getNotesBetween(employee3,
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));

        assertEquals(List.of("Last day", "First day"), // newest first
                found.stream().map(AccountNote::getText).toList());
    }

    @Test
    void rejectsStartDateAfterEndDate() {
        assertThrows(IllegalArgumentException.class, () -> service.getNotesBetween(employee3,
                LocalDate.of(2026, 11, 30), LocalDate.of(2026, 11, 1)));
    }

    /** Saves straight to the DAO so the test can choose the date. */
    private void saveNoteOn(LocalDate day, String text) {
        Instant noon = day.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant();
        notes.save(new AccountNote(42, noon, 3, null, null, List.of("general"), text));
    }

    private static Employee employee(int id) {
        return new Employee(id, "emp" + id, "hash", "Employee " + id, "emp" + id + "@bank.com", LocalDateTime.now());
    }
}
