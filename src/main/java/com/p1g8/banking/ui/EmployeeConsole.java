package com.p1g8.banking.ui;

import com.p1g8.banking.exception.BankingException;
import com.p1g8.banking.model.BankAccount;
import com.p1g8.banking.model.CustomerSummary;
import com.p1g8.banking.model.Employee;
import com.p1g8.banking.model.Transaction;
import com.p1g8.banking.service.AccountFreezeService;
import com.p1g8.banking.service.EmployeeAuthenticationService;
import com.p1g8.banking.service.EmployeeCustomerLookupService;
import com.p1g8.banking.service.WireTransferService;

import java.math.BigDecimal;
import java.util.List;

/** Console screens for the employee role: log in, then look up customers and manage accounts. */
public class EmployeeConsole {
    private final ConsoleIO io;
    private final EmployeeAuthenticationService authenticationService;
    private final EmployeeCustomerLookupService lookupService;
    private final WireTransferService wireTransferService;
    private final AccountFreezeService freezeService;

    public EmployeeConsole(ConsoleIO io,
                            EmployeeAuthenticationService authenticationService,
                            EmployeeCustomerLookupService lookupService,
                            WireTransferService wireTransferService,
                            AccountFreezeService freezeService) {
        this.io = io;
        this.authenticationService = authenticationService;
        this.lookupService = lookupService;
        this.wireTransferService = wireTransferService;
        this.freezeService = freezeService;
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
            io.print("7) Log out");
            int choice = io.readInt("Choose an option: ");
            try {
                switch (choice) {
                    case 1 -> searchCustomers(employee);
                    case 2 -> viewCustomerAccounts(employee);
                    case 3 -> viewCustomerTransactionHistory(employee);
                    case 4 -> wireTransfer(employee);
                    case 5 -> freezeAccount(employee);
                    case 6 -> unfreezeAccount(employee);
                    case 7 -> loggedOut = true;
                    default -> io.print("Please choose a number from the menu.");
                }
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
}
