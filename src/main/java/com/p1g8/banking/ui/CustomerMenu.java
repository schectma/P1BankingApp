package com.p1g8.banking.ui;

import com.p1g8.banking.model.Customer;
import com.p1g8.banking.service.CustomerProfileService;

import java.util.Scanner;

public class CustomerMenu {

    private final Scanner scanner;
    private final CustomerProfileMenu profileMenu;

    public CustomerMenu(Scanner scanner, CustomerProfileService profileService) {
        this.scanner = scanner;
        this.profileMenu = new CustomerProfileMenu(scanner, profileService) ;
    }

    public void show(Customer customer) {

        while (true) {

            System.out.println("\n--- CUSTOMER MENU ---");
            System.out.println("Customer: " + customer.getFirstName());
            System.out.println("1. Manage Profile");
            System.out.println("0. Logout");
            System.out.print("Select an option: ");

            if (!scanner.hasNextLine()) {
                return;
            }

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    if(profileMenu.show(customer)){
                        return;
                    }
                    break;

                case "0":
                    System.out.println("Logout successful!");
                    return;

                default:
                    System.out.println("Invalid option. Please try again.");
            }
        }
    }
}
