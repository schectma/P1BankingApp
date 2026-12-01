package com.p1g8.banking.ui;

import com.p1g8.banking.model.Customer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.*;

class CustomerMenuTest {

    private ByteArrayOutputStream outputStream;
    private PrintStream originalOut;
    private Customer customer;

    @BeforeEach
    void setUp() {

        originalOut = System.out;
        outputStream = new ByteArrayOutputStream();
        System.setOut(new PrintStream(outputStream));

        customer = new Customer(
                1L,
                "John",
                "Smith",
                "john123",
                "hashedPassword"
        );
    }

    @AfterEach
    void tearDown() {
        System.setOut(originalOut);
    }

    // Helper method to simulate customer input
    private String runMenu(String input) {

        ByteArrayInputStream inputStream =
                new ByteArrayInputStream(input.getBytes());

        try (Scanner scanner = new Scanner(inputStream)) {

            CustomerMenu customerMenu =
                    new CustomerMenu(scanner);

            customerMenu.show(customer);
        }

        return outputStream.toString();
    }

    // Test 1: Display customer menu
    @Test
    void shouldDisplayCustomerMenu() {

        String output = runMenu("0\n");

        assertTrue(output.contains("--- CUSTOMER MENU ---"));
        assertTrue(output.contains("Customer: John"));
        assertTrue(output.contains("0. Logout"));
        assertTrue(output.contains("Select an option:"));
    }

    // Test 2: Successful logout
    @Test
    void shouldLogoutSuccessfully() {

        String output = runMenu("0\n");

        assertTrue(output.contains("Logout successful!"));
    }

    // Test 3: Reject invalid numeric option
    @Test
    void shouldRejectInvalidNumericOption() {

        String output = runMenu("9\n0\n");

        assertTrue(output.contains(
                "Invalid option. Please try again."));
    }

    // Test 4: Reject invalid text input
    @Test
    void shouldRejectInvalidTextInput() {

        String output = runMenu("abc\n0\n");

        assertTrue(output.contains(
                "Invalid option. Please try again."));
    }

    // Test 5: Reject empty input
    @Test
    void shouldRejectEmptyInput() {

        String output = runMenu("\n0\n");

        assertTrue(output.contains(
                "Invalid option. Please try again."));
    }

    // Test 6: Accept input with whitespace
    @Test
    void shouldAcceptInputWithWhitespace() {

        String output = runMenu("  0  \n");

        assertTrue(output.contains("Logout successful!"));
        assertFalse(output.contains("Invalid option"));
    }

    // Test 7: Continue after invalid input
    @Test
    void shouldContinueAfterInvalidInput() {

        String output = runMenu("9\nabc\n0\n");

        assertTrue(output.contains(
                "Invalid option. Please try again."));

        assertTrue(output.contains("Logout successful!"));
    }

    // Test 8: Handle end of input
    @Test
    void shouldHandleEndOfInput() {

        assertDoesNotThrow(() -> runMenu(""));
    }
}