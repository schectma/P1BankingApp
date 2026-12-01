package com.p1g8.banking.ui;

import com.p1g8.banking.exception.BankingException;
import com.p1g8.banking.model.Customer;
import com.p1g8.banking.service.CustomerProfileService;

import java.util.Scanner;

public class CustomerProfileMenu {

    private final Scanner scanner;
    private final CustomerProfileService profileService;

    public CustomerProfileMenu(
            Scanner scanner,
            CustomerProfileService profileService) {

        this.scanner = scanner;
        this.profileService = profileService;
    }

    public boolean show(Customer customer) {

        while (true) {

            System.out.println("\n--- CUSTOMER PROFILE ---");
            System.out.println("1. View Profile");
            System.out.println("2. Update Username");
            System.out.println("3. Update Password");
            System.out.println("0. Back to Customer Menu");
            System.out.print("Select an option: ");

            if (!scanner.hasNextLine()) {
                return false;
            }

            String choice = scanner.nextLine().trim();

            switch (choice) {

                case "1":
                    viewProfile(customer);
                    break;

                case "2":
                    if (updateUsername(customer.getCustomerId())) {
                        return true;
                    }
                    break;

                case "3":
                    if (updatePassword(customer.getCustomerId())) {
                        return true;
                    }
                    break;

                case "0":
                    return false;

                default:
                    System.out.println(
                            "Invalid option. Please try again.");
            }
        }
    }

    private void viewProfile(Customer customer) {

        System.out.println("\n--- Profile Details ---");

        System.out.println("Customer ID: "
                + customer.getCustomerId());

        System.out.println("First name: "
                + customer.getFirstName());

        System.out.println("Last name: "
                + customer.getLastName());

        System.out.println("Username: "
                + customer.getUsername());
    }

    private boolean updateUsername(long customerId) {

        System.out.print("Enter new username: ");

        if (!scanner.hasNextLine()) {
            return false;
        }

        String username = scanner.nextLine();

        try {

            boolean updated =
                    profileService.updateUsername(customerId, username);

            if (updated) {

                System.out.println("Username updated successfully!");
                System.out.println("Please log in again.");
                return true;

            } else {

                System.out.println("Username update failed.");
            }

        } catch (BankingException e) {

            System.out.println(
                    "Username update failed: " + e.getMessage());
        }

        return false;
    }

    private boolean updatePassword(long customerId) {

        System.out.print("Enter new password: ");

        if (!scanner.hasNextLine()) {
            return false;
        }

        String password = scanner.nextLine();

        System.out.print("Confirm new password: ");

        if (!scanner.hasNextLine()) {
            return false;
        }

        String confirmPassword = scanner.nextLine();

        if (!password.equals(confirmPassword)) {

            System.out.println("Passwords do not match.");
            return false;
        }

        try {

            boolean updated =
                    profileService.updatePassword(customerId, password);

            if (updated) {

                System.out.println("Password updated successfully!");
                System.out.println("Please log in again.");
                return true;

            } else {

                System.out.println("Password update failed.");
            }

        } catch (BankingException e) {

            System.out.println(
                    "Password update failed: " + e.getMessage());
        }

        return false;
    }
}