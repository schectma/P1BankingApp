package com.p1g8.banking.ui;

import java.util.Scanner;

public class MainMenu {
    private final Scanner scanner;

    public MainMenu(Scanner scanner) {
        this.scanner = scanner;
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
                    System.out.println("Customer Registration");
                    break;
                case "2":
                    System.out.println("Customer Login");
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
}
