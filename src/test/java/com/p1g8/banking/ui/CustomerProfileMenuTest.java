package com.p1g8.banking.ui;

import com.p1g8.banking.dao.CustomerDao;
import com.p1g8.banking.model.Customer;
import com.p1g8.banking.service.CustomerProfileService;
import com.p1g8.banking.service.CustomerAuthenticationService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Optional;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.*;

class CustomerProfileMenuTest {

    private ByteArrayOutputStream outputStream;
    private PrintStream originalOut;

    private FakeCustomerDao customerDao;
    private CustomerProfileService profileService;
    private Customer customer;

    @BeforeEach
    void setUp() {

        originalOut = System.out;
        outputStream = new ByteArrayOutputStream();
        System.setOut(new PrintStream(outputStream));

        customerDao = new FakeCustomerDao();

        profileService = new CustomerProfileService(customerDao);

        customer = new Customer(
                1L,
                "John",
                "Smith",
                "john123",
                "oldHash"
        );

        customerDao.create(customer);

        customerDao.create(new Customer(
                2L,
                "Jane",
                "Smith",
                "jane123",
                "anotherHash"
        ));
    }

    @AfterEach
    void tearDown() {
        System.setOut(originalOut);
    }

    private boolean runMenu(String input) {

        ByteArrayInputStream inputStream =
                new ByteArrayInputStream(input.getBytes());

        try (Scanner scanner = new Scanner(inputStream)) {

            CustomerProfileMenu profileMenu =
                    new CustomerProfileMenu(scanner, profileService);

            return profileMenu.show(customer);
        }
    }

    private String getOutput() {
        return outputStream.toString();
    }

    // Test 1: Display profile menu
    @Test
    void shouldDisplayProfileMenu() {

        runMenu("0\n");

        String output = getOutput();

        assertTrue(output.contains("--- CUSTOMER PROFILE ---"));
        assertTrue(output.contains("1. View Profile"));
        assertTrue(output.contains("2. Update Username"));
        assertTrue(output.contains("3. Update Password"));
        assertTrue(output.contains("0. Back to Customer Menu"));
    }

    // Test 2: View customer profile
    @Test
    void shouldDisplayCustomerProfile() {

        runMenu("1\n0\n");

        String output = getOutput();

        assertTrue(output.contains("Customer ID: 1"));
        assertTrue(output.contains("First name: John"));
        assertTrue(output.contains("Last name: Smith"));
        assertTrue(output.contains("Username: john123"));

        assertFalse(output.contains("oldHash"));
    }

    // Test 3: Successfully update username
    @Test
    void shouldUpdateUsernameSuccessfully() {

        runMenu("2\njohn456\n0\n");

        assertTrue(getOutput().contains(
                "Username updated successfully!"));

        Customer updatedCustomer =
                customerDao.findById(1L).orElseThrow();

        assertEquals("john456", updatedCustomer.getUsername());
        assertTrue(customerDao.findByUsername("john123").isEmpty());
        assertTrue(customerDao.findByUsername("john456").isPresent());
    }

    // Test 4: Reject duplicate username
    @Test
    void shouldRejectDuplicateUsername() {

        runMenu("2\njane123\n0\n");

        assertTrue(getOutput().contains(
                "Username update failed:"));

        assertFalse(getOutput().contains(
                "Username updated successfully!"));

        assertEquals("john123",
                customerDao.findById(1L)
                        .orElseThrow()
                        .getUsername());
    }

    // Test 5: Reject blank username
    @Test
    void shouldRejectBlankUsername() {

        runMenu("2\n\n0\n");

        assertTrue(getOutput().contains(
                "Username update failed:"));

        assertEquals("john123",
                customerDao.findById(1L)
                        .orElseThrow()
                        .getUsername());
    }

    // Test 6: Successfully update password
    @Test
    void shouldUpdatePasswordSuccessfully() {

        runMenu("3\nNewPassword123\nNewPassword123\n0\n");

        assertTrue(getOutput().contains(
                "Password updated successfully!"));

        String updatedHash =
                customerDao.findById(1L)
                        .orElseThrow()
                        .getPasswordHash();

        assertNotNull(updatedHash);
        assertNotEquals("oldHash", updatedHash);
        assertNotEquals("NewPassword123", updatedHash);

        CustomerAuthenticationService authenticationService =
                new CustomerAuthenticationService(customerDao);

        Customer authenticatedCustomer =
                authenticationService.authenticate(
                        "john123",
                        "NewPassword123"
                );

        assertEquals(1L, authenticatedCustomer.getCustomerId());
    }

    // Test 7: Reject blank password
    @Test
    void shouldRejectBlankPassword() {

        runMenu("3\n\n\n0\n");

        assertTrue(getOutput().contains(
                "Password update failed:"));

        assertEquals("oldHash",
                customerDao.findById(1L)
                        .orElseThrow()
                        .getPasswordHash());
    }

    // Test 8: Reject mismatched passwords
    @Test
    void shouldRejectMismatchedPasswords() {

        runMenu("3\nPassword123\nDifferentPassword\n0\n");

        assertTrue(getOutput().contains(
                "Passwords do not match."));

        assertEquals("oldHash",
                customerDao.findById(1L)
                        .orElseThrow()
                        .getPasswordHash());
    }

    // Test 9: Reject invalid menu option
    @Test
    void shouldRejectInvalidMenuOption() {

        runMenu("9\n0\n");

        assertTrue(getOutput().contains(
                "Invalid option. Please try again."));
    }

    // Test 10: Return to customer menu
    @Test
    void shouldReturnToCustomerMenu() {

        boolean requiresLogout = runMenu("0\n");

        assertFalse(requiresLogout);
    }

    // Test 11: Require logout after username change
    @Test
    void shouldRequireLogoutAfterUsernameChange() {

        boolean requiresLogout =
                runMenu("2\nnewUsername\n");

        assertTrue(requiresLogout);

        assertTrue(getOutput().contains(
                "Please log in again."));
    }

    // Test 12: Require logout after password change
    @Test
    void shouldRequireLogoutAfterPasswordChange() {

        boolean requiresLogout =
                runMenu("3\nNewPassword123\nNewPassword123\n");

        assertTrue(requiresLogout);

        assertTrue(getOutput().contains(
                "Please log in again."));
    }

    // ==========================================
    // Fake CustomerDao for unit testing
    // ==========================================

    private static class FakeCustomerDao implements CustomerDao {

        private final Map<Long, Customer> customers =
                new HashMap<>();

        @Override
        public Customer create(Customer customer) {

            customers.put(customer.getCustomerId(), customer);

            return customer;
        }

        @Override
        public Optional<Customer> findById(long customerId) {

            return Optional.ofNullable(customers.get(customerId));
        }

        @Override
        public Optional<Customer> findByUsername(String username) {

            return customers.values()
                    .stream()
                    .filter(customer ->
                            customer.getUsername().equals(username))
                    .findFirst();
        }

        @Override
        public boolean updateUsername(
                long customerId,
                String username) {

            Customer existing = customers.get(customerId);

            if (existing == null) {
                return false;
            }

            Customer updated = new Customer(
                    existing.getCustomerId(),
                    existing.getFirstName(),
                    existing.getLastName(),
                    username,
                    existing.getPasswordHash()
            );

            customers.put(customerId, updated);

            return true;
        }

        @Override
        public boolean updatePassword(
                long customerId,
                String passwordHash) {

            Customer existing = customers.get(customerId);

            if (existing == null) {
                return false;
            }

            Customer updated = new Customer(
                    existing.getCustomerId(),
                    existing.getFirstName(),
                    existing.getLastName(),
                    existing.getUsername(),
                    passwordHash
            );

            customers.put(customerId, updated);

            return true;
        }

        @Override
        public List<Customer> searchByName(String name) {

            throw new UnsupportedOperationException();
        }
    }
}