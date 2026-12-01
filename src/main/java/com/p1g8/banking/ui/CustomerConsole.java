package com.p1g8.banking.ui;

import com.p1g8.banking.exception.BankingException;
import com.p1g8.banking.model.BankAccount;
import com.p1g8.banking.model.Customer;
import com.p1g8.banking.service.AccountService;
import com.p1g8.banking.service.CustomerAuthenticationService;
import com.p1g8.banking.service.CustomerRegistrationService;
import com.p1g8.banking.service.TransactionService;

import java.math.BigDecimal;
import java.util.List;

/** Console screens for the customer role: register, log in, and manage accounts. */
public class CustomerConsole {
    private final ConsoleIO io;
    private final CustomerRegistrationService registrationService;
    private final CustomerAuthenticationService authenticationService;
    private final AccountService accountService;
    private final TransactionService transactionService;

    public CustomerConsole(ConsoleIO io,
                            CustomerRegistrationService registrationService,
                            CustomerAuthenticationService authenticationService,
                            AccountService accountService,
                            TransactionService transactionService) {
        this.io = io;
        this.registrationService = registrationService;
        this.authenticationService = authenticationService;
        this.accountService = accountService;
        this.transactionService = transactionService;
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
            io.print("1) View my accounts");
            io.print("2) View account balance");
            io.print("3) Open a checking account");
            io.print("4) Open a savings account");
            io.print("5) Close an account");
            io.print("6) Deposit");
            io.print("7) Withdraw");
            io.print("8) Transfer to another account");
            io.print("9) Log out");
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
                    case 9 -> loggedOut = true;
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

    private void printAccount(BankAccount account) {
        io.print("ID " + account.accountId() + " - " + account.accountNumber()
                + " (" + account.type() + ", " + account.status() + "): $" + account.balance());
    }
}
