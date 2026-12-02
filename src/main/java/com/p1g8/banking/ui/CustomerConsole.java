package com.p1g8.banking.ui;

import com.p1g8.banking.exception.BankingException;
import com.p1g8.banking.model.AccountStatus;
import com.p1g8.banking.model.BankAccount;
import com.p1g8.banking.model.Customer;
import com.p1g8.banking.model.Transaction;
import com.p1g8.banking.model.TransactionType;
import com.p1g8.banking.service.AccountService;
import com.p1g8.banking.service.CustomerAuthenticationService;
import com.p1g8.banking.service.CustomerProfileService;
import com.p1g8.banking.service.CustomerRegistrationService;
import com.p1g8.banking.service.TransactionHistoryService;
import com.p1g8.banking.service.TransactionService;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Console screens for the customer role: register, log in, and manage accounts. */
public class CustomerConsole {
    private final ConsoleIO io;
    private final CustomerRegistrationService registrationService;
    private final CustomerAuthenticationService authenticationService;
    private final CustomerProfileService profileService;
    private final AccountService accountService;
    private final TransactionService transactionService;
    private final TransactionHistoryService transactionHistoryService;

    public CustomerConsole(ConsoleIO io,
                            CustomerRegistrationService registrationService,
                            CustomerAuthenticationService authenticationService,
                            CustomerProfileService profileService,
                            AccountService accountService,
                            TransactionService transactionService,
                            TransactionHistoryService transactionHistoryService) {
        this.io = io;
        this.registrationService = registrationService;
        this.authenticationService = authenticationService;
        this.profileService = profileService;
        this.accountService = accountService;
        this.transactionService = transactionService;
        this.transactionHistoryService = transactionHistoryService;
    }

    public void run() {
        boolean back = false;
        while (!back) {
            io.print("");
            io.print("-- Customer --");
            io.print("1) Register");
            io.print("2) Log in");
            io.print("3) Back");
            int choice = io.readInt("Choose an option: ");
            switch (choice) {
                case 1 -> register();
                case 2 -> login();
                case 3 -> back = true;
                default -> io.print("Please choose 1, 2, or 3.");
            }
        }
    }

    private void register() {
        String firstName = io.readNonBlank("First name: ");
        String lastName = io.readNonBlank("Last name: ");
        String username = io.readNonBlank("Choose a username: ");
        String password = io.readNonBlank("Choose a password: ");
        try {
            Customer customer = registrationService.register(firstName, lastName, username, password);
            io.print("Account created. Welcome, " + customer.getFirstName() + "!");
        } catch (BankingException e) {
            io.print("Could not register: " + e.getMessage());
        }
    }

    private void login() {
        String username = io.readNonBlank("Username: ");
        String password = io.readNonBlank("Password: ");
        Customer customer;
        try {
            customer = authenticationService.authenticate(username, password);
        } catch (BankingException e) {
            io.print("Could not log in: " + e.getMessage());
            return;
        }
        io.print("Welcome, " + customer.getFirstName() + "!");
        accountMenu(customer);
    }

    private void accountMenu(Customer customer) {
        boolean loggedOut = false;
        while (!loggedOut) {
            io.print("");
            io.print("-- My Accounts --");
            for (BankAccount account : accountService.getCustomerAccounts(customer.getCustomerId())) {
                if (account.status() == AccountStatus.FROZEN) {
                    io.print("NOTICE: Account " + account.accountNumber() + " is frozen. Please contact the bank.");
                }
            }
            io.print("1) View my accounts");
            io.print("2) View account balance");
            io.print("3) Open a checking account");
            io.print("4) Open a savings account");
            io.print("5) Close an account");
            io.print("6) Deposit");
            io.print("7) Withdraw");
            io.print("8) Transfer to another account");
            io.print("9) View transaction history");
            io.print("10) Update username");
            io.print("11) Update password");
            io.print("12) Log out");
            int choice = io.readInt("Choose an option: ");
            try {
                switch (choice) {
                    case 1 -> viewAccounts(customer);
                    case 2 -> viewBalance(customer);
                    case 3 -> openAccount(customer, true);
                    case 4 -> openAccount(customer, false);
                    case 5 -> closeAccount(customer);
                    case 6 -> deposit(customer);
                    case 7 -> withdraw(customer);
                    case 8 -> transfer(customer);
                    case 9 -> viewTransactionHistory(customer);
                    case 10 -> updateUsername(customer);
                    case 11 -> updatePassword(customer);
                    case 12 -> loggedOut = true;
                    default -> io.print("Please choose a number from the menu.");
                }
            } catch (BankingException e) {
                io.print("Could not complete that action: " + e.getMessage());
            }
        }
        io.print("Logged out.");
    }

    private void viewAccounts(Customer customer) {
        List<BankAccount> accounts = accountService.getCustomerAccounts(customer.getCustomerId());
        if (accounts.isEmpty()) {
            io.print("You have no open accounts.");
            return;
        }
        for (BankAccount account : accounts) {
            printAccount(account);
        }
    }

    private void viewBalance(Customer customer) {
        long accountId = io.readLong("Account ID: ");
        io.print("Balance: $" + accountService.getBalance(customer.getCustomerId(), accountId));
    }

    private void openAccount(Customer customer, boolean checking) {
        BankAccount account = checking
                ? accountService.openCheckingAccount(customer.getCustomerId())
                : accountService.openSavingsAccount(customer.getCustomerId());
        io.print("Opened account:");
        printAccount(account);
    }

    private void closeAccount(Customer customer) {
        long accountId = io.readLong("Account ID to close: ");
        accountService.closeAccount(customer.getCustomerId(), accountId);
        io.print("Account closed.");
    }

    private void deposit(Customer customer) {
        long accountId = io.readLong("Account ID: ");
        BigDecimal amount = io.readAmount("Deposit amount: ");
        transactionService.deposit(customer.getCustomerId(), accountId, amount);
        io.print("Deposited $" + amount + ".");
    }

    private void withdraw(Customer customer) {
        long accountId = io.readLong("Account ID: ");
        BigDecimal amount = io.readAmount("Withdrawal amount: ");
        transactionService.withdraw(customer.getCustomerId(), accountId, amount);
        io.print("Withdrew $" + amount + ".");
    }

    private void transfer(Customer customer) {
        long sourceAccountId = io.readLong("From account ID: ");
        long destinationAccountId = io.readLong("To account ID: ");
        BigDecimal amount = io.readAmount("Transfer amount: ");
        transactionService.transfer(customer.getCustomerId(), sourceAccountId, destinationAccountId, amount);
        io.print("Transferred $" + amount + ".");
    }

    private void viewTransactionHistory(Customer customer) {
        long accountId = io.readLong("Account ID: ");
        boolean filter = io.readYesNo("Filter by type or date range?");

        List<Transaction> transactions;
        if (!filter) {
            transactions = transactionHistoryService.getTransactionHistory(
                    customer.getCustomerId(), accountId);
        } else {
            TransactionType type = readOptionalTransactionType();
            Instant from = null;
            Instant toExclusive = null;
            if (io.readYesNo("Filter by date range?")) {
                from = io.readDate("From date");
                toExclusive = io.readDate("To date, exclusive");
            }
            transactions = transactionHistoryService.filterTransactionHistory(
                    customer.getCustomerId(), accountId, type, from, toExclusive);
        }

        if (transactions.isEmpty()) {
            io.print("No matching transactions.");
            return;
        }
        for (Transaction transaction : transactions) {
            printTransaction(transaction);
        }
    }

    private TransactionType readOptionalTransactionType() {
        io.print("Transaction types: " + List.of(TransactionType.values()));
        String typed = io.readLine("Type to filter by (blank for any): ");
        if (typed.isBlank()) {
            return null;
        }
        try {
            return TransactionType.valueOf(typed.toUpperCase());
        } catch (IllegalArgumentException e) {
            io.print("Unknown type; showing all types.");
            return null;
        }
    }

    private void printTransaction(Transaction transaction) {
        io.print("ID " + transaction.getTransactionId() + " [" + transaction.getCreatedAt() + "] "
                + transaction.getType() + " $" + transaction.getAmount()
                + " -> balance $" + transaction.getResultingBalance());
    }

    private void updateUsername(Customer customer) {
        String username = io.readNonBlank("New username: ");
        boolean updated = profileService.updateUsername(customer.getCustomerId(), username);
        io.print(updated ? "Username updated." : "Could not update username.");
    }

    private void updatePassword(Customer customer) {
        String password = io.readNonBlank("New password: ");
        boolean updated = profileService.updatePassword(customer.getCustomerId(), password);
        io.print(updated ? "Password updated." : "Could not update password.");
    }

    private void printAccount(BankAccount account) {
        io.print("ID " + account.accountId() + " - " + account.accountNumber()
                + " (" + account.type() + ", " + account.status() + "): $" + account.balance());
    }
}
