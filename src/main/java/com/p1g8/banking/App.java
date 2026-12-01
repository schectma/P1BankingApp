package com.p1g8.banking;

import java.util.Properties;

import com.p1g8.banking.config.DaoFactory;
import com.p1g8.banking.config.PropertiesLoader;
import com.p1g8.banking.service.AccountService;
import com.p1g8.banking.service.CustomerAuthenticationService;
import com.p1g8.banking.service.CustomerRegistrationService;
import com.p1g8.banking.service.TransactionService;
import com.p1g8.banking.ui.ConsoleIO;
import com.p1g8.banking.ui.CustomerConsole;

public class App {
    public static void main(String[] args) {
        Properties properties = PropertiesLoader.load();

        try (DaoFactory daoFactory = new DaoFactory(properties)) {
            ConsoleIO io = new ConsoleIO(System.in, System.out);

            CustomerConsole customerConsole = new CustomerConsole(
                    io,
                    new CustomerRegistrationService(daoFactory.getCustomerDao()),
                    new CustomerAuthenticationService(daoFactory.getCustomerDao()),
                    new AccountService(daoFactory.getAccountDao()),
                    new TransactionService(daoFactory.getAccountDao(), daoFactory.getTransactionDao()));

            runMainMenu(io, customerConsole);
        }
    }

    private static void runMainMenu(ConsoleIO io, CustomerConsole customerConsole) {
        io.print("Welcome to the P1 Banking App.");
        boolean running = true;
        while (running) {
            io.print("");
            io.print("-- Main Menu --");
            io.print("1) Customer");
            io.print("2) Exit");
            int choice = io.readInt("Choose an option: ");
            switch (choice) {
                case 1 -> customerConsole.run();
                case 2 -> running = false;
                default -> io.print("Please choose 1 or 2.");
            }
        }
        io.print("Goodbye.");
    }
}
