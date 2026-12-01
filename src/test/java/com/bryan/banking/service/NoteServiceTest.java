package com.bryan.banking.service;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

import com.bryan.banking.dao.InMemoryLogDAO;
import com.bryan.banking.dao.InMemoryNoteDAO;

class NoteServiceTest {

    private final InMemoryNoteDAO notes = new InMemoryNoteDAO();
    private final InMemoryLogDAO logs = new InMemoryLogDAO();
    private final NoteService service = new NoteService(notes, new ActivityLogService(logs));

    @Test
    void savesNoteWithCleanTagsAndLogsIt() {
        service.createNote(3, 42, "Called customer", List.of(" Customer Contact "), null);

        assertEquals(List.of("customer-contact"), service.getNotes(42).get(0).getTags());
        assertEquals(1, logs.findByAccountId(42).size());
    }

    @Test
    void rejectsBlankText() {
        assertThrows(IllegalArgumentException.class,
                () -> service.createNote(3, 42, "  ", List.of("general"), null));
        assertEquals(0, notes.findByAccountId(42).size());
    }

    @Test
    void findsNotesByTagEvenWhenTypedDifferently() {
        service.createNote(3, 42, "Odd transfer", List.of("Suspicious Activity"), null);
        service.createNote(3, 99, "Phone call", List.of("customer-contact"), null);

        assertEquals(1, service.searchByTags(List.of(" suspicious activity"), false, null).size());
    }

    @Test
    void findsNotesWrittenByOneEmployee() {
        service.createNote(3,42, "Phone call", List.of("customer-contact"), null);
        service.createNote(7,42, "Visit", List.of("customer-contact"), null);
        assertEquals(1, service.getNotesByEmployee(3).size());
        assertEquals("Phone call", service.getNotesByEmployee(3).get(0).getText());
    }
}