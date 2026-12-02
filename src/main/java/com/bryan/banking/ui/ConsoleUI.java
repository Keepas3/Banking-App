package com.bryan.banking.ui;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

import com.bryan.banking.config.AppContext;
import com.bryan.banking.exception.BankingException;
import com.bryan.banking.model.Account;
import com.bryan.banking.model.AccountNote;
import com.bryan.banking.model.AccountType;
import com.bryan.banking.model.ActionType;
import com.bryan.banking.model.ActivityLog;
import com.bryan.banking.model.Customer;
import com.bryan.banking.model.Employee;
import com.bryan.banking.model.Transaction;
import com.bryan.banking.model.TransactionType;
import com.bryan.banking.service.AccountService;
import com.bryan.banking.service.ActivityLogService;
import com.bryan.banking.service.AuthService;
import com.bryan.banking.service.NoteService;
import com.bryan.banking.service.TransactionService;

public class ConsoleUI {

    private final AuthService authService;
    private final AccountService accountService;
    private final TransactionService transactionService;
    private final NoteService noteService;                // null if MongoDB is not connected
    private final ActivityLogService activityLogService;  // null if MongoDB is not connected
    private final Scanner scanner;

    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    public ConsoleUI(AppContext ctx) {
        this.authService        = ctx.getAuthService();
        this.accountService     = ctx.getAccountService();
        this.transactionService = ctx.getTransactionService();
        this.noteService        = ctx.getNoteService();
        this.activityLogService = ctx.getActivityLogService();
        this.scanner            = new Scanner(System.in);
    }

    public void start() {
        System.out.println("=============================");
        System.out.println("   Welcome to BankApp");
        System.out.println("=============================");

        while (true) {
            System.out.println("\n1. Login as Customer");
            System.out.println("2. Register as Customer");
            System.out.println("3. Login as Employee");
            System.out.println("4. Exit");
            System.out.print("Choice: ");

            switch (scanner.nextLine().trim()) {
                case "1" -> customerLogin();
                case "2" -> customerRegister();
                case "3" -> employeeLogin();
                case "4" -> { System.out.println("Goodbye!"); return; }
                default  -> System.out.println("Invalid choice.");
            }
        }
    }

    private void customerLogin() {
        System.out.print("Username: ");
        String username = scanner.nextLine().trim();
        System.out.print("Password: ");
        String password = scanner.nextLine().trim();
        try {
            Customer customer = authService.loginCustomer(username, password);
            System.out.println("\nWelcome back, " + customer.getFullName() + "!");
            customerMenu(customer);
        } catch (BankingException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (RuntimeException e) {
            System.out.println("System error: " + e.getMessage());
        }
    }

    private void customerRegister() {
        System.out.print("Username: ");
        String username = scanner.nextLine().trim();
        System.out.print("Password: ");
        String password = scanner.nextLine().trim();
        System.out.print("Full Name: ");
        String fullName = scanner.nextLine().trim();
        System.out.print("Email: ");
        String email = scanner.nextLine().trim();
        System.out.print("Phone (optional): ");
        String phone = scanner.nextLine().trim();
        try {
            Customer customer = authService.registerCustomer(username, password, fullName, email, phone);
            System.out.println("Account created! Welcome, " + customer.getFullName() + "!");
            customerMenu(customer);
        } catch (BankingException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (RuntimeException e) {
            System.out.println("System error: " + e.getMessage());
        }
    }

    private void employeeLogin() {
        System.out.print("Employee Username: ");
        String username = scanner.nextLine().trim();
        System.out.print("Password: ");
        String password = scanner.nextLine().trim();
        try {
            Employee employee = authService.loginEmployee(username, password);
            System.out.println("\nWelcome, " + employee.getFullName() + " (Employee)");
            employeeMenu(employee);
        } catch (BankingException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (RuntimeException e) {
            System.out.println("System error: " + e.getMessage());
        }
    }

    private void customerMenu(Customer customer) {
        while (true) {
            System.out.println("\n── Customer Menu ──────────────");
            System.out.println("1. View my accounts");
            System.out.println("2. Open new account");
            System.out.println("3. Deposit");
            System.out.println("4. Withdraw");
            System.out.println("5. Transfer");
            System.out.println("6. Transaction history");
            System.out.println("7. Update profile");
            System.out.println("8. Change password");
            System.out.println("9. Close an account");
            System.out.println("0. Logout");
            System.out.print("Choice: ");

            switch (scanner.nextLine().trim()) {
                case "1" -> viewAccounts(customer);
                case "2" -> openAccount(customer);
                case "3" -> deposit(customer);
                case "4" -> withdraw(customer);
                case "5" -> transfer(customer);
                case "6" -> transactionHistory(customer);
                case "7" -> updateProfile(customer);
                case "8" -> changePassword(customer);
                case "9" -> closeAccount(customer);
                case "0" -> { System.out.println("Logged out."); return; }
                default  -> System.out.println("Invalid choice.");
            }
        }
    }

    private void viewAccounts(Customer customer) {
        List<Account> accounts = accountService.getAccounts(customer);
        if (accounts.isEmpty()) { System.out.println("No accounts found."); return; }
        System.out.println("\n── Your Accounts ──────────────");
        accounts.forEach(a -> System.out.printf("  ID: %-4d | %-8s | %-6s | $%.2f%n",
            a.getId(), a.getType(), a.getStatus(), a.getBalance()));
    }

    private void openAccount(Customer customer) {
        System.out.println("Account type: 1. CHECKING  2. SAVINGS");
        System.out.print("Choice: ");
        String choice = scanner.nextLine().trim();
        AccountType type = choice.equals("1") ? AccountType.CHECKING
                         : choice.equals("2") ? AccountType.SAVINGS
                         : null;
        if (type == null) { System.out.println("Invalid choice."); return; }
        try {
            Account account = accountService.openAccount(customer, type);
            System.out.println("Opened " + type + " account. ID: " + account.getId());
        } catch (BankingException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (RuntimeException e) {
            System.out.println("System error: " + e.getMessage());
        }
    }

    private void deposit(Customer customer) {
        viewAccounts(customer);
        int accountId = promptInt("Account ID: ");
        BigDecimal amount = promptAmount("Amount: $");
        try {
            Transaction t = accountService.deposit(customer, accountId, amount);
            System.out.printf("Deposited $%.2f. New balance: $%.2f%n", t.getAmount(), t.getBalanceAfter());
        } catch (BankingException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (RuntimeException e) {
            System.out.println("System error: " + e.getMessage());
        }
    }

    private void withdraw(Customer customer) {
        viewAccounts(customer);
        int accountId = promptInt("Account ID: ");
        BigDecimal amount = promptAmount("Amount: $");
        try {
            Transaction t = accountService.withdraw(customer, accountId, amount);
            System.out.printf("Withdrew $%.2f. New balance: $%.2f%n", t.getAmount(), t.getBalanceAfter());
        } catch (BankingException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (RuntimeException e) {
            System.out.println("System error: " + e.getMessage());
        }
    }

    private void transfer(Customer customer) {
        viewAccounts(customer);
        int fromId = promptInt("From Account ID: ");
        int toId   = promptInt("To Account ID:   ");
        BigDecimal amount = promptAmount("Amount: $");
        try {
            accountService.transfer(customer, fromId, toId, amount);
            System.out.printf("Transferred $%.2f from account #%d to account #%d.%n", amount, fromId, toId);
        } catch (BankingException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (RuntimeException e) {
            System.out.println("System error: " + e.getMessage());
        }
    }

    private void transactionHistory(Customer customer) {
        viewAccounts(customer);
        int accountId = promptInt("Account ID: ");
        System.out.println("Filter: 1. All  2. By type  3. By date range");
        System.out.print("Choice: ");
        String choice = scanner.nextLine().trim();

        try {
            List<Transaction> txns = switch (choice) {
                case "2" -> {
                    System.out.print("Type (DEPOSIT/WITHDRAWAL/TRANSFER_IN/TRANSFER_OUT/WIRE_TRANSFER): ");
                    TransactionType type = TransactionType.valueOf(scanner.nextLine().trim().toUpperCase());
                    yield transactionService.getCustomerHistoryByType(customer, accountId, type);
                }
                case "3" -> {
                    System.out.print("From date (yyyy-MM-dd): ");
                    LocalDateTime from = LocalDateTime.parse(scanner.nextLine().trim() + " 00:00", DT_FMT);
                    System.out.print("To date   (yyyy-MM-dd): ");
                    LocalDateTime to = LocalDateTime.parse(scanner.nextLine().trim() + " 23:59", DT_FMT);
                    yield transactionService.getCustomerHistoryByDateRange(customer, accountId, from, to);
                }
                default -> transactionService.getCustomerHistory(customer, accountId);
            };
            printTransactions(txns);
        } catch (IllegalArgumentException | DateTimeParseException e) {
            System.out.println("Invalid input: " + e.getMessage());
        } catch (BankingException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (RuntimeException e) {
            System.out.println("System error: " + e.getMessage());
        }
    }

    private void updateProfile(Customer customer) {
        System.out.print("Full Name [" + customer.getFullName() + "]: ");
        String name = scanner.nextLine().trim();
        System.out.print("Email    [" + customer.getEmail() + "]: ");
        String email = scanner.nextLine().trim();
        System.out.print("Phone    [" + (customer.getPhone() != null ? customer.getPhone() : "") + "]: ");
        String phone = scanner.nextLine().trim();

        String newName  = name.isEmpty()  ? customer.getFullName() : name;
        String newEmail = email.isEmpty() ? customer.getEmail()    : email;
        String newPhone = phone.isEmpty() ? customer.getPhone()    : phone;

        try {
            authService.updateProfile(customer, newName, newEmail, newPhone);
            System.out.println("Profile updated.");
        } catch (BankingException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (RuntimeException e) {
            System.out.println("System error: " + e.getMessage());
        }
    }

    private void changePassword(Customer customer) {
        System.out.print("Current password: ");
        String oldPass = scanner.nextLine().trim();
        System.out.print("New password:     ");
        String newPass = scanner.nextLine().trim();
        try {
            authService.updatePassword(customer, oldPass, newPass);
            System.out.println("Password changed.");
        } catch (BankingException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (RuntimeException e) {
            System.out.println("System error: " + e.getMessage());
        }
    }

    private void closeAccount(Customer customer) {
        viewAccounts(customer);
        int accountId = promptInt("Account ID to close: ");
        System.out.print("Are you sure? (yes/no): ");
        if (!scanner.nextLine().trim().equalsIgnoreCase("yes")) {
            System.out.println("Cancelled.");
            return;
        }
        try {
            accountService.closeAccount(customer, accountId);
            System.out.println("Account #" + accountId + " closed.");
        } catch (BankingException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (RuntimeException e) {
            System.out.println("System error: " + e.getMessage());
        }
    }

    private void employeeMenu(Employee employee) {
        while (true) {
            System.out.println("\n── Employee Menu ──────────────");
            System.out.println("1. Look up customer accounts");
            System.out.println("2. View account transaction history");
            System.out.println("3. Wire transfer");
            System.out.println("4. Freeze account");
            System.out.println("5. Unfreeze account");
            System.out.println("6. Add note to account");
            System.out.println("7. View or search notes");
            System.out.println("8. View activity log");
            System.out.println("9. Flag suspicious activity");
            System.out.println("10. View open suspicious-activity flags");
            System.out.println("0. Logout");
            System.out.print("Choice: ");

            switch (scanner.nextLine().trim()) {
                case "1" -> employeeLookupCustomer(employee);
                case "2" -> employeeViewHistory(employee);
                case "3" -> employeeWireTransfer(employee);
                case "4" -> employeeFreeze(employee);
                case "5" -> employeeUnfreeze(employee);
                case "6" -> employeeAddNote(employee);
                case "7" -> employeeViewNotes(employee);
                case "8" -> employeeViewLogs(employee);
                case "9" -> employeeFlagSuspicious(employee);
                case "10" -> employeeViewOpenFlags(employee);
                case "0" -> { System.out.println("Logged out."); return; }
                default  -> System.out.println("Invalid choice.");
            }
            warnIfLogFailed();
        }
    }

    private void warnIfLogFailed() {
        if (activityLogService != null && activityLogService.takeFailure()) {
            System.out.println("Warning: the action was completed, but its activity log entry could not be "
                + "saved because MongoDB is not responding.");
        }
    }

    private void employeeLookupCustomer(Employee employee) {
        System.out.print("Search by Customer ID, username, name, or email: ");
        String query = scanner.nextLine().trim();
        try {
            List<Customer> matches;
            if (query.matches("\\d+")) {
                matches = List.of(authService.getCustomerById(employee, Integer.parseInt(query)));
            } else {
                matches = authService.searchCustomers(employee, query);
            }
            if (matches.isEmpty()) {
                System.out.println("No customers found matching '" + query + "'.");
                return;
            }
            for (Customer c : matches) {
                System.out.printf("%nCustomer #%d: %s (@%s) | %s | Phone: %s%n",
                    c.getId(), c.getFullName(), c.getUsername(), c.getEmail(),
                    c.getPhone() != null ? c.getPhone() : "N/A");
                List<Account> accounts = accountService.getAccounts(employee, c.getId());
                if (accounts.isEmpty()) {
                    System.out.println("  No active accounts.");
                } else {
                    accounts.forEach(a -> System.out.printf("  ID: %-4d | %-8s | %-6s | $%.2f%n",
                        a.getId(), a.getType(), a.getStatus(), a.getBalance()));
                }
            }
        } catch (BankingException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (RuntimeException e) {
            System.out.println("System error: " + e.getMessage());
        }
    }

    private void employeeViewHistory(Employee employee) {
        int accountId = promptInt("Account ID: ");
        try {
            printTransactions(transactionService.getHistory(employee, accountId));
        } catch (BankingException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (RuntimeException e) {
            System.out.println("System error: " + e.getMessage());
        }
    }

    private void employeeWireTransfer(Employee employee) {
        int fromId = promptInt("From Account ID: ");
        int toId   = promptInt("To Account ID:   ");
        BigDecimal amount = promptAmount("Amount: $");
        System.out.print("Note (required): ");
        String note = scanner.nextLine().trim();
        try {
            Transaction t = accountService.wireTransfer(employee, fromId, toId, amount, note);
            System.out.printf("Wire transfer of $%.2f completed. Transaction ID: %d%n", t.getAmount(), t.getId());
        } catch (BankingException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (RuntimeException e) {
            System.out.println("System error: " + e.getMessage());
        }
    }

    private void employeeFreeze(Employee employee) {
        int accountId = promptInt("Account ID to freeze: ");
        try {
            accountService.freezeAccount(employee, accountId);
            System.out.println("Account #" + accountId + " frozen.");
        } catch (BankingException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (RuntimeException e) {
            System.out.println("System error: " + e.getMessage());
        }
    }

    private void employeeUnfreeze(Employee employee) {
        int accountId = promptInt("Account ID to unfreeze: ");
        System.out.print("Outcome note (required): ");
        String note = scanner.nextLine().trim();
        try {
            accountService.unfreezeAccount(employee, accountId, note);
            System.out.println("Account #" + accountId + " unfrozen.");
        } catch (BankingException e) {
            System.out.println("Error: " + e.getMessage());
        } catch (RuntimeException e) {
            System.out.println("System error: " + e.getMessage());
        }
    }

    // MongoDB stuff 

    private void employeeAddNote(Employee employee) {
        if (!mongoAvailable()) return;
        int accountId = promptInt("Account ID: ");
        try {
            accountService.getAccount(employee, accountId);   // stops here if the account does not exist
            System.out.print("Note text: ");
            String text = scanner.nextLine().trim();
            showSuggestedTags(employee);
            System.out.print("Tags (comma separated, at least one): ");
            List<String> tags = parseTags(scanner.nextLine());
            Integer transactionId = promptRelatedTransaction(employee, accountId);
            AccountNote saved = noteService.createNote(employee, accountId, text, tags, transactionId);
            System.out.println("Note saved with tags " + saved.getTags());
        } catch (RuntimeException e) {
            showMongoError(e);
        }
    }

    private void employeeFlagSuspicious(Employee employee) {
        if (!mongoAvailable()) return;
        int accountId = promptInt("Account ID to flag: ");
        try {
            accountService.getAccount(employee, accountId);
            System.out.print("What looks suspicious? ");
            String text = scanner.nextLine().trim();
            System.out.println("The note is tagged 'suspicious-activity' automatically.");
            showSuggestedTags(employee);
            System.out.print("Extra tags (comma separated, or leave blank): ");
            List<String> extraTags = parseTags(scanner.nextLine());
            Integer transactionId = promptRelatedTransaction(employee, accountId);
            AccountNote saved = noteService.flagSuspicious(employee, accountId, text, extraTags, transactionId);
            System.out.println("Account #" + accountId + " flagged. Note tags: " + saved.getTags());
        } catch (RuntimeException e) {
            showMongoError(e);
        }
    }

    private void employeeViewOpenFlags(Employee employee) {
        if (!mongoAvailable()) return;
        try {
            List<AccountNote> open = noteService.getOpenSuspiciousFlags(employee);
            if (open.isEmpty()) {
                System.out.println("No accounts have open suspicious-activity flags.");
                return;
            }
            System.out.println("Accounts with open flags (latest flag shown, newest first):");
            printNotes(open);
            System.out.println("To close a flag, add a note tagged 'resolved' to the account (menu option 6).");
        } catch (RuntimeException e) {
            showMongoError(e);
        }
    }

    private void showSuggestedTags(Employee employee) {
        System.out.println("Suggested tags: " + String.join(", ", noteService.getSuggestedTags(employee)));
        List<String> others = noteService.getOtherTagsInUse(employee);
        if (!others.isEmpty()) {
            System.out.println("Other tags already in use: " + String.join(", ", others));
        }
        System.out.println("(You can also type a new tag.)");
    }

    private List<String> parseTags(String line) {
        if (line.isBlank()) return List.of();
        return Arrays.asList(line.split(","));
    }

    private Integer promptRelatedTransaction(Employee employee, int accountId) {
        System.out.print("Related transaction ID (leave blank for none): ");
        String typed = scanner.nextLine().trim();
        if (typed.isEmpty()) return null;
        int transactionId = Integer.parseInt(typed);
        transactionService.getTransaction(employee, accountId, transactionId);
        return transactionId;
    }

    private void employeeViewNotes(Employee employee) {
        if (!mongoAvailable()) return;
        System.out.println("1. Notes on one account  2. Search by tags  3. Notes by employee  4. Notes by date range");
        System.out.print("Choice: ");
        String choice = scanner.nextLine().trim();
        try {
            switch (choice) {
                case "1" -> {
                    int accountId = promptInt("Account ID: ");
                    accountService.getAccount(employee, accountId);
                    printNotes(noteService.getNotes(employee, accountId));
                }
                case "2" -> {
                    System.out.print("Tags (comma separated): ");
                    List<String> tags = Arrays.asList(scanner.nextLine().split(","));
                    System.out.print("Match 1. any of the tags  2. all of the tags: ");
                    boolean matchAll = scanner.nextLine().trim().equals("2");
                    System.out.print("Account ID (leave blank for all accounts): ");
                    String typed = scanner.nextLine().trim();
                    Integer accountId = typed.isEmpty() ? null : Integer.valueOf(typed);
                    printNotes(noteService.searchByTags(employee, tags, matchAll, accountId));
                }
                case "3" -> printNotes(noteService.getNotesByEmployee(employee, promptInt("Employee ID: ")));
                case "4" -> {
                    LocalDate from = promptDate("From (yyyy-MM-dd): ");
                    LocalDate to = promptDate("To   (yyyy-MM-dd): ");
                    printNotes(noteService.getNotesBetween(employee, from, to));
                }
                default -> System.out.println("Invalid choice.");
            }
        } catch (RuntimeException e) {
            showMongoError(e);
        }
    }

    private void employeeViewLogs(Employee employee) {
        if (!mongoAvailable()) return;
        System.out.println("1. Log for one account  2. By employee  3. By action  4. By date range");
        System.out.print("Choice: ");
        String choice = scanner.nextLine().trim();
        try {
            switch (choice) {
                case "1" -> {
                    int accountId = promptInt("Account ID: ");
                    accountService.getAccount(employee, accountId);
                    printLogs(activityLogService.getLogs(employee, accountId));
                }
                case "2" -> printLogs(activityLogService.getLogsByEmployee(employee, promptInt("Employee ID: ")));
                case "3" -> {
                    System.out.println("Actions: " + Arrays.toString(ActionType.values()));
                    System.out.print("Action: ");
                    String typed = scanner.nextLine().trim().toUpperCase();
                    ActionType action = Arrays.stream(ActionType.values())
                        .filter(a -> a.name().equals(typed))
                        .findFirst()
                        .orElseThrow(() -> new IllegalArgumentException("Please type one of the listed actions."));
                    printLogs(activityLogService.getLogsByAction(employee, action));
                }
                case "4" -> {
                    LocalDate from = promptDate("From (yyyy-MM-dd): ");
                    LocalDate to = promptDate("To   (yyyy-MM-dd): ");
                    printLogs(activityLogService.getLogsBetween(employee, from, to));
                }
                default -> System.out.println("Invalid choice.");
            }
        } catch (RuntimeException e) {
            showMongoError(e);
        }
    }

    private boolean mongoAvailable() {
        if (noteService == null || activityLogService == null) {
            System.out.println("Notes and activity logs are unavailable because MongoDB is not connected.");
            return false;
        }
        return true;
    }

    private void showMongoError(RuntimeException e) {
        if (e instanceof NumberFormatException) {
            System.out.println("IDs must be whole numbers.");
        } else if (e instanceof DateTimeParseException) {
            System.out.println("Dates must look like 2026-11-30.");
        } else if (e instanceof BankingException || e instanceof IllegalArgumentException) {
            System.out.println("Error: " + e.getMessage());
        } else {
            System.out.println("System error: could not use MongoDB. " + e.getMessage());
        }
    }

    private void printNotes(List<AccountNote> notes) {
        if (notes.isEmpty()) { System.out.println("No notes found."); return; }
        for (AccountNote n : notes) {
            String linked = n.getRelatedTransactionId() != null
                ? " (transaction #" + n.getRelatedTransactionId() + ")" : "";
            System.out.printf("[%s] account #%d, employee #%d %s: %s%s%n",
                formatInstant(n.getCreatedAt()), n.getAccountId(), n.getEmployeeId(), n.getTags(), n.getText(), linked);
        }
    }

    private void printLogs(List<ActivityLog> logs) {
        if (logs.isEmpty()) { System.out.println("No log entries found."); return; }
        for (ActivityLog l : logs) {
            System.out.printf("[%s] employee #%d %s | account %s | customer %s | %s%n",
                formatInstant(l.getTimestamp()), l.getEmployeeId(), l.getActionType(),
                l.getAccountId() != null ? "#" + l.getAccountId() : "-",
                l.getCustomerId() != null ? "#" + l.getCustomerId() : "-",
                l.getDetails() != null ? l.getDetails() : "");
        }
    }

    private String formatInstant(Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneId.systemDefault()).format(DT_FMT);
    }

    private LocalDate promptDate(String prompt) {
        System.out.print(prompt);
        return LocalDate.parse(scanner.nextLine().trim());
    }

    private void printTransactions(List<Transaction> txns) {
        if (txns.isEmpty()) { System.out.println("No transactions found."); return; }
        System.out.println("\n── Transactions ───────────────────────────────────────────────");
        System.out.printf("%-6s %-16s %-10s %-12s %-12s %s%n",
            "ID", "Date", "Type", "Amount", "Balance", "Description");
        System.out.println("─".repeat(75));
        for (Transaction t : txns) {
            System.out.printf("%-6d %-16s %-10s $%-11.2f $%-11.2f %s%n",
                t.getId(),
                t.getTimestamp().format(DT_FMT),
                t.getType(),
                t.getAmount(),
                t.getBalanceAfter(),
                t.getDescription() != null ? t.getDescription() : "");
        }
    }

    private int promptInt(String prompt) {
        while (true) {
            System.out.print(prompt);
            try { return Integer.parseInt(scanner.nextLine().trim()); }
            catch (NumberFormatException e) { System.out.println("Please enter a valid number."); }
        }
    }

    private BigDecimal promptAmount(String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                BigDecimal val = new BigDecimal(scanner.nextLine().trim());
                if (val.compareTo(BigDecimal.ZERO) <= 0) { System.out.println("Amount must be greater than zero."); continue; }
                return val;
            } catch (NumberFormatException e) { System.out.println("Please enter a valid amount."); }
        }
    }
}
