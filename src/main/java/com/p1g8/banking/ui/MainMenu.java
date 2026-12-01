package com.p1g8.banking.ui;

import com.p1g8.banking.exception.BankingException;
import com.p1g8.banking.model.Customer;
import com.p1g8.banking.service.CustomerAuthenticationService;
import com.p1g8.banking.service.CustomerRegistrationService;
import java.util.Scanner;

public class MainMenu {
    private final Scanner scanner;
    private final CustomerRegistrationService registrationService;
    private final CustomerAuthenticationService authenticationService;

    public MainMenu(Scanner scanner, CustomerRegistrationService registrationService, CustomerAuthenticationService authenticationService) {
        this.scanner = scanner;
        this.registrationService = registrationService;
        this.authenticationService = authenticationService;
    }
    public void show(){
        while (true){
            System.out.println("\n=====================");
            System.out.println(" BANKING APPLICATION");
            System.out.println("========================");
            System.out.println("1. Customer Registration");
            System.out.println("2. Customer Login");
            System.out.println("3. Employee Login");
            System.out.println("0. Exit");
            System.out.print("Select an option: ");

            String choice = scanner.nextLine().trim();

            switch(choice){
                case "1":
                    registerCustomer();
                    break;
                case "2":
                    loginCustomer();
                    break;
                case "3":
                    System.out.println("Employee Login");
                    break;
                case "0":
                    System.out.println("Thank you for using our banking application.");
                    return;
                default:
                    System.out.println("Invalid option. Please try again.");
            }
        }
    }

    //Customer registration according to US-01
    public void registerCustomer() {
        System.out.println("\n---- Customer Registration ----");

        System.out.println("First name: ");
        String firstName = scanner.nextLine();

        System.out.println("Last name: ");
        String lastName = scanner.nextLine();

        System.out.println("Username: ");
        String userName = scanner.nextLine();

        System.out.println("Password: ");
        String password = scanner.nextLine();

        try {
            Customer customer = registrationService.register(firstName, lastName, userName, password);

            System.out.println("Registration successful! ");
            System.out.println("Customer ID: " + customer.getCustomerId());

        } catch (BankingException e) {
            System.out.println("Registration failed: " + e.getMessage());
        }
    }

    private void loginCustomer(){
        System.out.println("\n--- Customer Login ---");

        System.out.println("Username: ");
        String username = scanner.nextLine();

        System.out.println("Password: ");
        String password = scanner.nextLine();

        try{
            Customer customer = authenticationService.authenticate(username, password);

            System.out.println("Login successful!");
            System.out.println("Welcome, " + customer.getFirstName());

            showCustomerMenu(customer);

        } catch (BankingException e){
            System.out.println("Login failed: " + e.getMessage());
        }
    }
    private void showCustomerMenu(Customer customer){
        while(true){
            System.out.println("\n---- CUSTOMER MENU ----");
            System.out.println("Customer: " + customer.getFirstName());
            System.out.println("0. Logout");
            System.out.print("Select an option: ");

            if(!scanner.hasNext()){
                return;
            }
            String choice = scanner.nextLine().trim();
            switch (choice){
                case "0":
                    System.out.println("Logout successful!");
                    return;
                default:
                    System.out.println("Invalid option. Please try again.");
            }
        }
    }
}
