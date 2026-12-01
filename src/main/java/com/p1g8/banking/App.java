package com.p1g8.banking;

import com.p1g8.banking.ui.MainMenu;

import java.util.Scanner;

public class App {
    public static void main(String[] args) {
        try(Scanner scanner = new Scanner(System.in)){
            MainMenu mainMenu = new MainMenu(scanner);
            mainMenu.show();
        }
    }
}
