package com.bryan.banking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;

import com.bryan.banking.dao.InMemoryLogDAO;
import com.bryan.banking.model.ActionType;
import com.bryan.banking.model.ActivityLog;
import com.bryan.banking.model.Employee;

class ActivityLogServiceTest {

    private final InMemoryLogDAO logs = new InMemoryLogDAO();
    private final ActivityLogService service = new ActivityLogService(logs);
    private final Employee viewer = new Employee(3, "emp3", "hash", "Employee 3", "emp3@bank.com", LocalDateTime.now());

    @Test
    void findsOnlyTheLogsOfOneEmployee() {
        service.record(3, ActionType.CREATE_NOTE, 42, null, "Created a note");
        service.record(7, ActionType.FREEZE_ACCOUNT, 42, null, "Froze account");

        assertEquals(1, service.getLogsByEmployee(viewer, 3).size());
        assertEquals(ActionType.CREATE_NOTE, service.getLogsByEmployee(viewer, 3).get(0).getActionType());
    }

    @Test
    void findsOnlyTheLogsOfOneAction() {
        service.record(3, ActionType.CREATE_NOTE, 42, null, "Created a note");
        service.record(7, ActionType.FREEZE_ACCOUNT, 42, null, "Froze account");

        assertEquals(1, service.getLogsByAction(viewer, ActionType.FREEZE_ACCOUNT).size());
        assertEquals(7, service.getLogsByAction(viewer, ActionType.FREEZE_ACCOUNT).get(0).getEmployeeId());
    }

    @Test
    void findsLogsBetweenTwoDatesIncludingBothDays() {
        saveLogOn(LocalDate.of(2026, 10, 31));
        saveLogOn(LocalDate.of(2026, 11, 1));
        saveLogOn(LocalDate.of(2026, 11, 30));
        saveLogOn(LocalDate.of(2026, 12, 1));

        assertEquals(2, service.getLogsBetween(viewer,
                LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30)).size());
    }

    @Test
    void rejectsStartDateAfterEndDate() {
        assertThrows(IllegalArgumentException.class, () -> service.getLogsBetween(viewer,
                LocalDate.of(2026, 11, 30), LocalDate.of(2026, 11, 1)));
    }

    private void saveLogOn(LocalDate day) {
        Instant noon = day.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant();
        logs.save(new ActivityLog(null, 3, ActionType.CREATE_NOTE, 42, null, "Test", noon));
    }
}
