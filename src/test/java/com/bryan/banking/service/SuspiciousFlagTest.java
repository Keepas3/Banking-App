package com.bryan.banking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.bryan.banking.dao.InMemoryAccountDAO;
import com.bryan.banking.dao.InMemoryLogDAO;
import com.bryan.banking.dao.InMemoryNoteDAO;
import com.bryan.banking.dao.InMemoryTransactionDAO;
import com.bryan.banking.exception.BankingException;
import com.bryan.banking.model.Account;
import com.bryan.banking.model.AccountNote;
import com.bryan.banking.model.AccountType;
import com.bryan.banking.model.Employee;
import com.bryan.banking.model.Transaction;
import com.bryan.banking.model.TransactionType;
import com.bryan.banking.util.SuggestedTags;
import com.bryan.banking.util.TagNormalizer;

class SuspiciousFlagTest {

    private static final Instant T1 = Instant.parse("2026-11-01T10:00:00Z");
    private static final Instant T2 = Instant.parse("2026-11-02T10:00:00Z");
    private static final Instant T3 = Instant.parse("2026-11-03T10:00:00Z");

    private final InMemoryNoteDAO notes = new InMemoryNoteDAO();
    private final NoteService service = new NoteService(notes, new ActivityLogService(new InMemoryLogDAO()));
    private final Employee employee = new Employee(3, "emp3", "hash", "Employee 3", "emp3@bank.com", LocalDateTime.now());

    @Test
    void starterTagsAreAlreadyInTheNormalizedFormat() {
        for (String tag : SuggestedTags.STARTER) {
            assertEquals(List.of(tag), TagNormalizer.normalize(List.of(tag)));
        }
        assertEquals(SuggestedTags.STARTER.size(), SuggestedTags.STARTER.stream().distinct().count());
        assertTrue(SuggestedTags.STARTER.contains("suspicious-activity"));
        assertTrue(SuggestedTags.STARTER.contains("resolved"));
    }

    @Test
    void otherTagsInUseListsOnlyTagsOutsideTheStarterSet() {
        service.createNote(employee, 42, "Plan agreed", List.of("General", "Payment Plan"), null);
        service.createNote(employee, 43, "Another", List.of("payment-plan", "audit"), null);

        assertEquals(List.of("audit", "payment-plan"), service.getOtherTagsInUse(employee));
        assertEquals(SuggestedTags.STARTER, service.getSuggestedTags(employee));
    }

    @Test
    void flaggingAddsTheSuspiciousTagKeepsExtraTagsAndLinksTheTransaction() {
        AccountNote flag = service.flagSuspicious(employee, 42, "Odd wire", List.of(" Fraud Review "), 7);

        assertEquals(List.of("suspicious-activity", "fraud-review"), flag.getTags());
        assertEquals(7, flag.getRelatedTransactionId());
        assertEquals(1, service.getNotes(employee, 42).size());
    }

    @Test
    void flaggingWorksWithNoExtraTagsAndStillRejectsBlankText() {
        assertEquals(List.of("suspicious-activity"),
                service.flagSuspicious(employee, 42, "Odd activity", List.of(), null).getTags());
        assertThrows(IllegalArgumentException.class,
                () -> service.flagSuspicious(employee, 42, "  ", List.of(), null));
    }

    @Test
    void accountWithAFlagAndNoResolutionIsOpen() {
        saveNote(42, T1, "suspicious-activity");

        assertEquals(List.of(42), openAccountIds());
    }

    @Test
    void laterResolvedNoteClosesTheFlag() {
        saveNote(42, T1, "suspicious-activity");
        saveNote(42, T2, "resolved");

        assertEquals(List.of(), openAccountIds());
    }

    @Test
    void newFlagAfterAResolutionReopensTheAccount() {
        saveNote(42, T1, "suspicious-activity");
        saveNote(42, T2, "resolved");
        saveNote(42, T3, "suspicious-activity", "follow-up-required");

        assertEquals(List.of(42), openAccountIds());
    }

    @Test
    void resolvedNoteBeforeTheFlagDoesNotCloseIt() {
        saveNote(42, T1, "resolved");
        saveNote(42, T2, "suspicious-activity");

        assertEquals(List.of(42), openAccountIds());
    }

    @Test
    void accountsAreJudgedSeparatelyAndListedWithOnlyTheLatestFlag() {
        saveNote(1, T1, "suspicious-activity");
        saveNote(1, T3, "suspicious-activity");
        saveNote(2, T2, "suspicious-activity");
        saveNote(2, T3, "resolved");
        saveNote(3, T2, "general");

        List<AccountNote> open = service.getOpenSuspiciousFlags(employee);

        assertEquals(1, open.size());
        assertEquals(1, open.get(0).getAccountId());
        assertEquals(T3, open.get(0).getCreatedAt());
    }

    @Test
    void openFlagsAreSortedNewestFirst() {
        saveNote(5, T1, "suspicious-activity");
        saveNote(6, T3, "suspicious-activity");
        saveNote(7, T2, "suspicious-activity");

        assertEquals(List.of(6, 7, 5), openAccountIds());
    }

    @Test
    void linkedTransactionMustBelongToTheAccount() {
        InMemoryAccountDAO accountDAO = new InMemoryAccountDAO();
        InMemoryTransactionDAO transactionDAO = new InMemoryTransactionDAO();
        TransactionService transactionService = new TransactionService(transactionDAO, accountDAO);

        Account first = new Account();
        first.setCustomerId(1);
        first.setType(AccountType.CHECKING);
        accountDAO.create(first);
        Account second = new Account();
        second.setCustomerId(2);
        second.setType(AccountType.CHECKING);
        accountDAO.create(second);

        Transaction onFirst = transactionDAO.create(new Transaction(0, first.getId(), TransactionType.DEPOSIT,
                new BigDecimal("10.00"), new BigDecimal("10.00"), null, "Deposit", LocalDateTime.now()));

        assertEquals(onFirst.getId(),
                transactionService.getTransaction(employee, first.getId(), onFirst.getId()).getId());
        assertThrows(BankingException.class,
                () -> transactionService.getTransaction(employee, second.getId(), onFirst.getId()));
        assertThrows(BankingException.class,
                () -> transactionService.getTransaction(null, first.getId(), onFirst.getId()));
    }

    private void saveNote(int accountId, Instant createdAt, String... tags) {
        notes.save(new AccountNote(accountId, createdAt, 3, null, null, List.of(tags), "note"));
    }

    private List<Integer> openAccountIds() {
        return service.getOpenSuspiciousFlags(employee).stream().map(AccountNote::getAccountId).toList();
    }
}
