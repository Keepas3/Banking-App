package com.bryan.rules;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

import com.bryan.storage.InMemoryLogData;
import com.bryan.storage.InMemoryNoteData;

class NoteServiceTest {

    private final InMemoryNoteData notes = new InMemoryNoteData();
    private final InMemoryLogData logs = new InMemoryLogData();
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
}