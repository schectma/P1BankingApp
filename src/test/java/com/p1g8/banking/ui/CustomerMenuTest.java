package com.p1g8.banking.ui;

import com.p1g8.banking.dao.CustomerDao;
import com.p1g8.banking.model.Customer;
import com.p1g8.banking.service.CustomerProfileService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.*;

class CustomerMenuTest {

    private ByteArrayOutputStream outputStream;
    private PrintStream originalOut;

    private Customer customer;
    private FakeCustomerDao customerDao;
    private CustomerProfileService profileService;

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

        customerDao = new FakeCustomerDao();
        customerDao.create(customer);

        profileService = new CustomerProfileService(customerDao);
    }

    @AfterEach
    void tearDown() {
        System.setOut(originalOut);
    }

    private String runMenu(String input) {

        ByteArrayInputStream inputStream =
                new ByteArrayInputStream(input.getBytes());

        try (Scanner scanner = new Scanner(inputStream)) {

            CustomerMenu customerMenu =
                    new CustomerMenu(scanner, profileService);

            customerMenu.show(customer);
        }

        return outputStream.toString();
    }

    // Test 1: Display customer menu
    @Test
    void shouldDisplayCustomerMenu() {

        String output = runMenu("0\n");

        assertTrue(output.contains("--- CUSTOMER MENU ---"), output);
        assertTrue(output.contains("Customer: John"), output);
        assertTrue(output.contains("1. Manage Profile"), output);
        assertTrue(output.contains("0. Logout"), output);
        assertTrue(output.contains("Select an option:"), output);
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

    // ==========================================
    // Customer Profile Navigation Tests - US-03
    // ==========================================

    // Test 9: Open profile menu
    @Test
    void shouldOpenCustomerProfileMenu() {

        String output = runMenu("1\n0\n0\n");

        assertTrue(output.contains("--- CUSTOMER PROFILE ---"));
        assertTrue(output.contains("1. View Profile"));
        assertTrue(output.contains("2. Update Username"));
        assertTrue(output.contains("3. Update Password"));
    }

    // Test 10: Return from profile menu
    @Test
    void shouldReturnFromProfileMenu() {

        String output = runMenu("1\n0\n0\n");

        assertTrue(
                output.lastIndexOf("--- CUSTOMER MENU ---")
                        > output.indexOf("--- CUSTOMER PROFILE ---")
        );

        assertTrue(output.contains("Logout successful!"));
    }

    // Test 11: End session after username update
    @Test
    void shouldEndSessionAfterUsernameUpdate() {

        String output = runMenu("1\n2\njohn456\n0\n");

        assertTrue(output.contains(
                "Username updated successfully!"));

        assertTrue(output.contains("Please log in again."));

        assertEquals(
                "john456",
                customerDao.findById(1L)
                        .orElseThrow()
                        .getUsername()
        );

        assertTrue(
                output.lastIndexOf("--- CUSTOMER MENU ---")
                        < output.indexOf("Username updated successfully!")
        );

        assertFalse(output.contains("Logout successful!"));
    }

    // Test 12: End session after password update
    @Test
    void shouldEndSessionAfterPasswordUpdate() {

        String output = runMenu(
                "1\n3\nNewPassword123\nNewPassword123\n0\n");

        assertTrue(output.contains(
                "Password updated successfully!"));

        assertTrue(output.contains("Please log in again."));

        String updatedHash = customerDao.findById(1L)
                .orElseThrow()
                .getPasswordHash();

        assertNotEquals("hashedPassword", updatedHash);
        assertNotEquals("NewPassword123", updatedHash);

        assertTrue(
                output.lastIndexOf("--- CUSTOMER MENU ---")
                        < output.indexOf("Password updated successfully!")
        );

        assertFalse(output.contains("Logout successful!"));
    }

    // ==========================================
    // Fake CustomerDao for unit testing
    // ==========================================

    private static class FakeCustomerDao implements CustomerDao {

        private Customer savedCustomer;

        @Override
        public Customer create(Customer customer) {

            savedCustomer = customer;

            return savedCustomer;
        }

        @Override
        public Optional<Customer> findById(long customerId) {

            if (savedCustomer != null
                    && savedCustomer.getCustomerId() == customerId) {

                return Optional.of(savedCustomer);
            }

            return Optional.empty();
        }

        @Override
        public Optional<Customer> findByUsername(String username) {

            if (savedCustomer != null
                    && savedCustomer.getUsername().equals(username)) {

                return Optional.of(savedCustomer);
            }

            return Optional.empty();
        }

        @Override
        public boolean updateUsername(
                long customerId,
                String username) {

            if (findById(customerId).isEmpty()) {
                return false;
            }

            savedCustomer = new Customer(
                    savedCustomer.getCustomerId(),
                    savedCustomer.getFirstName(),
                    savedCustomer.getLastName(),
                    username,
                    savedCustomer.getPasswordHash()
            );

            return true;
        }

        @Override
        public boolean updatePassword(
                long customerId,
                String passwordHash) {

            if (findById(customerId).isEmpty()) {
                return false;
            }

            savedCustomer = new Customer(
                    savedCustomer.getCustomerId(),
                    savedCustomer.getFirstName(),
                    savedCustomer.getLastName(),
                    savedCustomer.getUsername(),
                    passwordHash
            );

            return true;
        }

        @Override
        public List<Customer> searchByName(String name) {

            throw new UnsupportedOperationException();
        }
    }
}