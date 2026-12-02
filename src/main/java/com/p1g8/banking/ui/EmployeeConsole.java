package com.p1g8.banking.ui;

import com.p1g8.banking.exception.BankingException;
import com.p1g8.banking.model.AccountNote;
import com.p1g8.banking.model.ActionType;
import com.p1g8.banking.model.BankAccount;
import com.p1g8.banking.model.CustomerSummary;
import com.p1g8.banking.model.Employee;
import com.p1g8.banking.model.Log;
import com.p1g8.banking.model.LogFilter;
import com.p1g8.banking.model.NoteFilter;
import com.p1g8.banking.model.Transaction;
import com.p1g8.banking.service.AccountFreezeService;
import com.p1g8.banking.service.AccountNoteService;
import com.p1g8.banking.service.ActivityLogQueryService;
import com.p1g8.banking.service.EmployeeAuthenticationService;
import com.p1g8.banking.service.EmployeeCustomerLookupService;
import com.p1g8.banking.service.WireTransferService;
import com.p1g8.banking.exception.PostTransactionException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;

/** Console screens for the employee role: log in, then look up customers and manage accounts. */
public class EmployeeConsole {
    private final ConsoleIO io;
    private final EmployeeAuthenticationService authenticationService;
    private final EmployeeCustomerLookupService lookupService;
    private final WireTransferService wireTransferService;
    private final AccountFreezeService freezeService;
    private final AccountNoteService noteService;
    private final ActivityLogQueryService logQueryService;

    public EmployeeConsole(ConsoleIO io,
                            EmployeeAuthenticationService authenticationService,
                            EmployeeCustomerLookupService lookupService,
                            WireTransferService wireTransferService,
                            AccountFreezeService freezeService,
                            AccountNoteService noteService,
                            ActivityLogQueryService logQueryService) {
        this.io = io;
        this.authenticationService = authenticationService;
        this.lookupService = lookupService;
        this.wireTransferService = wireTransferService;
        this.freezeService = freezeService;
        this.noteService = noteService;
        this.logQueryService = logQueryService;
    }

    public void run() {
        boolean back = false;
        while (!back) {
            io.print("");
            io.print("-- Employee --");
            io.print("1) Log in");
            io.print("2) Back");
            int choice = io.readInt("Choose an option: ");
            switch (choice) {
                case 1 -> login();
                case 2 -> back = true;
                default -> io.print("Please choose 1 or 2.");
            }
        }
    }

    private void login() {
        String username = io.readNonBlank("Username: ");
        String password = io.readNonBlank("Password: ");
        Employee employee;
        try {
            employee = authenticationService.authenticate(username, password);
        } catch (BankingException e) {
            io.print("Could not log in: " + e.getMessage());
            return;
        }
        io.print("Welcome, " + employee.getFirstName() + "!");
        employeeMenu(employee);
    }

    private void employeeMenu(Employee employee) {
        boolean loggedOut = false;
        while (!loggedOut) {
            io.print("");
            io.print("-- Employee Menu --");
            io.print("1) Search customers by name");
            io.print("2) View a customer's accounts");
            io.print("3) View a customer's transaction history");
            io.print("4) Wire transfer");
            io.print("5) Freeze an account");
            io.print("6) Unfreeze an account");
            io.print("7) Add a note to an account");
            io.print("8) Flag suspicious activity");
            io.print("9) View an account's notes");
            io.print("10) Search notes by tags");
            io.print("11) Filter notes by author or date");
            io.print("12) View accounts with open suspicious-activity flags");
            io.print("13) View an account's activity log");
            io.print("14) Filter activity logs");
            io.print("15) Log out");
            int choice = io.readInt("Choose an option: ");
            try {
                switch (choice) {
                    case 1 -> searchCustomers(employee);
                    case 2 -> viewCustomerAccounts(employee);
                    case 3 -> viewCustomerTransactionHistory(employee);
                    case 4 -> wireTransfer(employee);
                    case 5 -> freezeAccount(employee);
                    case 6 -> unfreezeAccount(employee);
                    case 7 -> addNote(employee);
                    case 8 -> flagSuspiciousActivity(employee);
                    case 9 -> viewNotes(employee);
                    case 10 -> searchNotesByTags(employee);
                    case 11 -> filterNotes(employee);
                    case 12 -> viewOpenSuspiciousFlags(employee);
                    case 13 -> viewAccountActivityLog(employee);
                    case 14 -> filterActivityLogs(employee);
                    case 15 -> loggedOut = true;
                    default -> io.print("Please choose a number from the menu.");
                }
            } catch (PostTransactionException e) {
                io.print("Warning: " + e.getMessage());

                for (Throwable suppressed : e.getSuppressed()) {
                    io.print("Additional warning: " + suppressed.getMessage());
                }

                io.print("Do not repeat the completed action.");
            } catch (BankingException e) {
                io.print("Could not complete that action: " + e.getMessage());
            }
        }
        io.print("Logged out.");
    }

    private void searchCustomers(Employee employee) {
        String name = io.readNonBlank("Customer name to search for: ");
        List<CustomerSummary> customers = lookupService.searchCustomers(employee, name);
        if (customers.isEmpty()) {
            io.print("No matching customers.");
            return;
        }
        for (CustomerSummary customer : customers) {
            io.print("ID " + customer.customerId() + " - " + customer.firstName() + " " + customer.lastName());
        }
    }

    private void viewCustomerAccounts(Employee employee) {
        long customerId = io.readLong("Customer ID: ");
        List<BankAccount> accounts = lookupService.getCustomerAccounts(employee, customerId);
        if (accounts.isEmpty()) {
            io.print("This customer has no accounts.");
            return;
        }
        for (BankAccount account : accounts) {
            io.print("ID " + account.accountId() + " - " + account.accountNumber()
                    + " (" + account.type() + ", " + account.status() + "): $" + account.balance());
        }
    }

    private void viewCustomerTransactionHistory(Employee employee) {
        long customerId = io.readLong("Customer ID: ");
        List<Transaction> transactions = lookupService.getCustomerTransactionHistory(employee, customerId);
        if (transactions.isEmpty()) {
            io.print("This customer has no transactions.");
            return;
        }
        for (Transaction transaction : transactions) {
            io.print("ID " + transaction.getTransactionId() + " [" + transaction.getCreatedAt() + "] account "
                    + transaction.getAccountId() + " " + transaction.getType() + " $" + transaction.getAmount());
        }
    }

    private void wireTransfer(Employee employee) {
        long sourceAccountId = io.readLong("From account ID: ");
        long destinationAccountId = io.readLong("To account ID: ");
        BigDecimal amount = io.readAmount("Transfer amount: ");
        String note = io.readNonBlank("Note (required): ");
        wireTransferService.wireTransfer(employee.getEmployeeId(), sourceAccountId, destinationAccountId, amount, note);
        io.print("Wire transfer of $" + amount + " completed.");
    }

    private void freezeAccount(Employee employee) {
        long accountId = io.readLong("Account ID to freeze: ");
        freezeService.freezeAccount(employee.getEmployeeId(), accountId);
        io.print("Account frozen.");
    }

    private void unfreezeAccount(Employee employee) {
        long accountId = io.readLong("Account ID to unfreeze: ");
        String note = io.readNonBlank("Note explaining the review outcome (required): ");
        freezeService.unfreezeAccount(employee.getEmployeeId(), accountId, note);
        io.print("Account unfrozen.");
    }

    private void addNote(Employee employee) {
        long accountId = io.readLong("Account ID: ");
        io.print("Suggested tags: " + noteService.getSuggestedTags());
        io.print("Tags already in use: " + noteService.getTagsInUse(employee.getEmployeeId()));
        List<String> tags = readTags("Tags, separated by commas (blank for general): ");
        String text = io.readNonBlank("Note text: ");
        AccountNote note = noteService.addNote(employee.getEmployeeId(), accountId, text, tags);
        io.print("Note saved with tags " + note.getTags() + ".");
    }

    private void flagSuspiciousActivity(Employee employee) {
        long accountId = io.readLong("Account ID: ");
        Long transactionId = io.readOptionalLong("Related transaction ID (blank for none): ");
        String text = io.readNonBlank("Describe the suspicious activity: ");
        noteService.flagSuspiciousActivity(employee.getEmployeeId(), accountId, text, transactionId);
        io.print("Account flagged for suspicious activity.");
    }

    private void viewNotes(Employee employee) {
        long accountId = io.readLong("Account ID: ");
        printNotes(noteService.getNotes(employee.getEmployeeId(), accountId));
    }

    private void searchNotesByTags(Employee employee) {
        Long accountId = io.readOptionalLong("Account ID (blank for all accounts): ");
        List<String> tags = readTags("Tags to search for, separated by commas: ");
        boolean matchAll = io.readYesNo("Only show notes that have every tag?");
        printNotes(noteService.searchByTags(employee.getEmployeeId(), accountId, tags, matchAll));
    }

    private void filterNotes(Employee employee) {
        Long accountId = io.readOptionalLong("Account ID (blank for all accounts): ");
        Long authorId = io.readOptionalLong("Author employee ID (blank for any): ");
        Instant from = null;
        Instant toExclusive = null;
        if (io.readYesNo("Filter by date range?")) {
            from = io.readDate("From date");
            toExclusive = io.readDate("To date, exclusive");
        }
        NoteFilter filter = new NoteFilter(accountId, authorId, null, false, from, toExclusive);
        printNotes(noteService.searchNotes(employee.getEmployeeId(), filter));
    }

    private void viewOpenSuspiciousFlags(Employee employee) {
        List<Long> accountIds = noteService.getAccountsWithOpenSuspiciousFlags(employee.getEmployeeId());
        if (accountIds.isEmpty()) {
            io.print("No accounts have open suspicious-activity flags.");
            return;
        }
        io.print("Accounts with open suspicious-activity flags:");
        for (Long accountId : accountIds) {
            io.print("Account " + accountId);
        }
    }

    private void viewAccountActivityLog(Employee employee) {
        long accountId = io.readLong("Account ID: ");
        printLogs(logQueryService.getAccountLog(employee.getEmployeeId(), accountId));
    }

    private void filterActivityLogs(Employee employee) {
        Long accountId = io.readOptionalLong("Account ID (blank for any): ");
        Long actingEmployeeId = io.readOptionalLong("Employee ID (blank for any): ");
        ActionType actionType = readOptionalActionType();
        Instant from = null;
        Instant toExclusive = null;
        if (io.readYesNo("Filter by date range?")) {
            from = io.readDate("From date");
            toExclusive = io.readDate("To date, exclusive");
        }
        LogFilter filter = new LogFilter(accountId, actingEmployeeId, actionType, from, toExclusive);
        printLogs(logQueryService.searchLogs(employee.getEmployeeId(), filter));
    }

    private ActionType readOptionalActionType() {
        io.print("Action types: " + List.of(ActionType.values()));
        String typed = io.readLine("Action type (blank for any): ");
        if (typed.isBlank()) {
            return null;
        }
        try {
            return ActionType.valueOf(typed.toUpperCase());
        } catch (IllegalArgumentException e) {
            io.print("Unknown action type; showing all types.");
            return null;
        }
    }

    private void printLogs(List<Log> logs) {
        if (logs.isEmpty()) {
            io.print("No matching activity.");
            return;
        }
        for (Log log : logs) {
            io.print("[" + log.getCreatedAt() + "] employee " + log.getEmployeeId() + " " + log.getActionType()
                    + " account " + log.getAccountId() + ": " + log.getDetails());
        }
    }

    private List<String> readTags(String prompt) {
        String line = io.readLine(prompt);
        if (line.isBlank()) {
            return List.of();
        }
        return Arrays.asList(line.split(","));
    }

    private void printNotes(List<AccountNote> notes) {
        if (notes.isEmpty()) {
            io.print("No matching notes.");
            return;
        }
        for (AccountNote note : notes) {
            io.print("Account " + note.getAccountId() + " " + note);
        }
    }
}
