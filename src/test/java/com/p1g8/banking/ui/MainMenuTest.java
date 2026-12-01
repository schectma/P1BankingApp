package com.p1g8.banking.ui;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.*;

class MainMenuTest {

    private ByteArrayOutputStream outputStream;
    private PrintStream originalOut;

    @BeforeEach
    void setUp() {
        originalOut = System.out;
        outputStream = new ByteArrayOutputStream();
        System.setOut(new PrintStream(outputStream));
    }

    @AfterEach
    void tearDown() {
        System.setOut(originalOut);
    }

    // Helper method to simulate user input
    private String runMenu(String input) {

        ByteArrayInputStream inputStream =
                new ByteArrayInputStream(input.getBytes());

        try (Scanner scanner = new Scanner(inputStream)) {
            MainMenu mainMenu = new MainMenu(scanner);
            mainMenu.show();
        }

        return outputStream.toString();
    }

    // Test 1: Display main menu
    @Test
    void shouldDisplayMainMenu() {

        String output = runMenu("0\n");

        assertTrue(output.contains("BANKING APPLICATION"));
        assertTrue(output.contains("1. Customer Registration"));
        assertTrue(output.contains("2. Customer Login"));
        assertTrue(output.contains("3. Employee Login"));
        assertTrue(output.contains("0. Exit"));
    }

    // Test 2: Customer registration option
    @Test
    void shouldSelectCustomerRegistration() {

        String output = runMenu("1\n0\n");

        assertTrue(output.contains(
                "Select an option: Customer Registration"));
    }

    // Test 3: Customer login option
    @Test
    void shouldSelectCustomerLogin() {

        String output = runMenu("2\n0\n");

        assertTrue(output.contains(
                "Select an option: Customer Login"));
    }

    // Test 4: Employee login option
    @Test
    void shouldSelectEmployeeLogin() {

        String output = runMenu("3\n0\n");

        assertTrue(output.contains(
                "Select an option: Employee Login"));
    }

    // Test 5: Exit application
    @Test
    void shouldExitApplication() {

        String output = runMenu("0\n");

        assertTrue(output.contains(
                "Thank you for using our banking application."));
    }

    // Test 6: Invalid numeric option
    @Test
    void shouldRejectInvalidNumericOption() {

        String output = runMenu("9\n0\n");

        assertTrue(output.contains(
                "Invalid option. Please try again."));
    }

    // Test 7: Invalid text input
    @Test
    void shouldRejectInvalidTextInput() {

        String output = runMenu("abc\n0\n");

        assertTrue(output.contains(
                "Invalid option. Please try again."));
    }

    // Test 8: Empty input
    @Test
    void shouldRejectEmptyInput() {

        String output = runMenu("\n0\n");

        assertTrue(output.contains(
                "Invalid option. Please try again."));
    }

    // Test 9: Accept input with spaces
    @Test
    void shouldAcceptInputWithWhitespace() {

        String output = runMenu("  0  \n");

        assertTrue(output.contains(
                "Thank you for using our banking application."));

        assertFalse(output.contains("Invalid option"));
    }

    // Test 10: Continue after invalid input
    @Test
    void shouldContinueAfterInvalidInput() {

        String output = runMenu("9\n2\n0\n");

        assertTrue(output.contains(
                "Invalid option. Please try again."));

        assertTrue(output.contains(
                "Select an option: Customer Login"));

        assertTrue(output.contains(
                "Thank you for using our banking application."));
    }
}