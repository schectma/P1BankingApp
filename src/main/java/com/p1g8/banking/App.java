package com.p1g8.banking;

import java.util.Properties;

import com.p1g8.banking.config.DaoFactory;
import com.p1g8.banking.config.PropertiesLoader;
import com.p1g8.banking.service.AccountFreezeService;
import com.p1g8.banking.service.AccountNoteService;
import com.p1g8.banking.service.AccountService;
import com.p1g8.banking.service.ActivityLogQueryService;
import com.p1g8.banking.service.ActivityLogService;
import com.p1g8.banking.service.CustomerAuthenticationService;
import com.p1g8.banking.service.CustomerProfileService;
import com.p1g8.banking.service.CustomerRegistrationService;
import com.p1g8.banking.service.EmployeeAuthenticationService;
import com.p1g8.banking.service.EmployeeCustomerLookupService;
import com.p1g8.banking.service.TransactionHistoryService;
import com.p1g8.banking.service.TransactionService;
import com.p1g8.banking.service.WireTransferService;
import com.p1g8.banking.ui.ConsoleIO;
import com.p1g8.banking.ui.CustomerConsole;
import com.p1g8.banking.ui.EmployeeConsole;

public class App {
    public static void main(String[] args) {
        Properties properties = PropertiesLoader.load();

        try (DaoFactory daoFactory = new DaoFactory(properties)) {
            ConsoleIO io = new ConsoleIO(System.in, System.out);

            AccountService accountService = new AccountService(daoFactory.getAccountDao());

            CustomerConsole customerConsole = new CustomerConsole(
                    io,
                    new CustomerRegistrationService(daoFactory.getCustomerDao()),
                    new CustomerAuthenticationService(daoFactory.getCustomerDao()),
                    new CustomerProfileService(daoFactory.getCustomerDao()),
                    accountService,
                    new TransactionService(daoFactory.getAccountDao(), daoFactory.getTransactionDao()),
                    new TransactionHistoryService(accountService, daoFactory.getTransactionDao()));

            ActivityLogService activityLogService =
                    new ActivityLogService(daoFactory.getLogDao(), daoFactory.getAccountDao());

            EmployeeConsole employeeConsole = new EmployeeConsole(
                    io,
                    new EmployeeAuthenticationService(daoFactory.getEmployeeDao()),
                    new EmployeeCustomerLookupService(
                            daoFactory.getEmployeeDao(),
                            daoFactory.getCustomerDao(),
                            daoFactory.getAccountDao(),
                            daoFactory.getTransactionDao()),
                    new WireTransferService(
                            daoFactory.getAccountDao(),
                            daoFactory.getTransferDao(),
                            daoFactory.getAccountNoteDao(),
                            activityLogService),
                    new AccountFreezeService(
                            daoFactory.getAccountDao(),
                            daoFactory.getAccountNoteDao(),
                            activityLogService),
                    new AccountNoteService(
                            daoFactory.getAccountDao(),
                            daoFactory.getAccountNoteDao(),
                            daoFactory.getEmployeeDao(),
                            daoFactory.getTransactionDao(),
                            activityLogService),
                    new ActivityLogQueryService(daoFactory.getLogDao(), daoFactory.getEmployeeDao()));

            runMainMenu(io, customerConsole, employeeConsole);
        }
    }

    private static void runMainMenu(ConsoleIO io, CustomerConsole customerConsole, EmployeeConsole employeeConsole) {
        io.print("Welcome to the P1 Banking App.");
        boolean running = true;
        while (running) {
            io.print("");
            io.print("-- Main Menu --");
            io.print("1) Customer");
            io.print("2) Employee");
            io.print("3) Exit");
            int choice = io.readInt("Choose an option: ");
            switch (choice) {
                case 1 -> customerConsole.run();
                case 2 -> employeeConsole.run();
                case 3 -> running = false;
                default -> io.print("Please choose 1, 2, or 3.");
            }
        }
        io.print("Goodbye.");
    }
}
