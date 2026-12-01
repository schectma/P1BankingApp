package com.p1g8.banking.ui;

import com.p1g8.banking.dao.CustomerDao;
import com.p1g8.banking.model.Customer;
import com.p1g8.banking.service.CustomerProfileService;
import com.p1g8.banking.service.CustomerRegistrationService;
import com.p1g8.banking.service.CustomerAuthenticationService;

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

class MainMenuTest {

    private ByteArrayOutputStream outputStream;
    private PrintStream originalOut;

    private FakeCustomerDao customerDao;
    private CustomerRegistrationService registrationService;
    private CustomerAuthenticationService authenticationService;
    private CustomerProfileService profileService;
    @BeforeEach
    void setUp() {

        originalOut = System.out;
        outputStream = new ByteArrayOutputStream();
        System.setOut(new PrintStream(outputStream));

        customerDao = new FakeCustomerDao();

        registrationService =
                new CustomerRegistrationService(customerDao);

        authenticationService =
                new CustomerAuthenticationService(customerDao);

        profileService = new CustomerProfileService(customerDao);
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

            MainMenu mainMenu = new MainMenu(
                    scanner,
                    registrationService,
                    authenticationService,
                    profileService
            );

            mainMenu.show();
        }

        return outputStream.toString();
    }

    // Helper method to create an existing customer
    private void createTestCustomer() {

        registrationService.register(
                "John",
                "Smith",
                "john123",
                "Password123"
        );
    }

    // ==========================================
    // Main Menu Tests
    // ==========================================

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

        String output = runMenu(
                "1\nJohn\nSmith\njohn123\nPassword123\n0\n");

        assertTrue(output.contains("--- Customer Registration ---"));
        assertTrue(output.contains("First name:"));
        assertTrue(output.contains("Last name:"));
        assertTrue(output.contains("Username:"));
        assertTrue(output.contains("Password:"));
    }

    // Test 3: Customer login option
    @Test
    void shouldSelectCustomerLogin() {

        createTestCustomer();

        String output = runMenu(
                "2\njohn123\nPassword123\n0\n0\n");

        assertTrue(output.contains("--- Customer Login ---"));
        assertTrue(output.contains("Username:"));
        assertTrue(output.contains("Password:"));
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

        createTestCustomer();

        String output = runMenu(
                "9\n2\njohn123\nPassword123\n0\n0\n");

        assertTrue(output.contains(
                "Invalid option. Please try again."));

        assertTrue(output.contains("--- Customer Login ---"));

        assertTrue(output.contains(
                "Thank you for using our banking application."));
    }

    // ==========================================
    // Customer Registration Tests - US-01
    // ==========================================

    // Test 11: Successful customer registration
    @Test
    void shouldRegisterCustomerSuccessfully() {

        String output = runMenu(
                "1\nJohn\nSmith\njohn123\nPassword123\n0\n");

        assertTrue(
                output.contains("Registration successful!"),
                "Actual output:\n" + output
        );

        assertTrue(
                output.contains("Customer ID: 1"),
                "Actual output:\n" + output
        );

        assertNotNull(customerDao.savedCustomer);

        assertEquals("John",
                customerDao.savedCustomer.getFirstName());

        assertEquals("Smith",
                customerDao.savedCustomer.getLastName());

        assertEquals("john123",
                customerDao.savedCustomer.getUsername());

        assertEquals(1, customerDao.createCount);
    }

    // Test 12: Register customer with hashed password
    @Test
    void shouldRegisterCustomerWithHashedPassword() {

        runMenu(
                "1\nJohn\nSmith\njohn123\nPassword123\n0\n");

        assertNotNull(customerDao.savedCustomer);

        assertNotNull(
                customerDao.savedCustomer.getPasswordHash());

        assertNotEquals(
                "Password123",
                customerDao.savedCustomer.getPasswordHash());
    }

    // Test 13: Reject duplicate username
    @Test
    void shouldRejectDuplicateUsername() {

        customerDao.savedCustomer = new Customer(
                1L,
                "Existing",
                "Customer",
                "john123",
                "hashedPassword"
        );

        String output = runMenu(
                "1\nJohn\nSmith\njohn123\nPassword123\n0\n");

        assertTrue(output.contains("Registration failed:"));

        assertTrue(output.contains(
                "Username is already registered"));

        assertFalse(output.contains("Registration successful!"));

        assertEquals(0, customerDao.createCount);
    }

    // Test 14: Reject blank first name
    @Test
    void shouldRejectBlankFirstName() {

        String output = runMenu(
                "1\n\nSmith\njohn123\nPassword123\n0\n");

        assertTrue(output.contains("Registration failed:"));

        assertTrue(output.contains(
                "First name must not be blank"));

        assertNull(customerDao.savedCustomer);
        assertEquals(0, customerDao.createCount);
    }

    // Test 15: Reject blank last name
    @Test
    void shouldRejectBlankLastName() {

        String output = runMenu(
                "1\nJohn\n\njohn123\nPassword123\n0\n");

        assertTrue(output.contains("Registration failed:"));

        assertTrue(output.contains(
                "Last name must not be blank"));

        assertNull(customerDao.savedCustomer);
        assertEquals(0, customerDao.createCount);
    }

    // Test 16: Reject blank username
    @Test
    void shouldRejectBlankUsername() {

        String output = runMenu(
                "1\nJohn\nSmith\n\nPassword123\n0\n");

        assertTrue(output.contains("Registration failed:"));

        assertTrue(output.contains(
                "Username must not be blank"));

        assertNull(customerDao.savedCustomer);
        assertEquals(0, customerDao.createCount);
    }

    // Test 17: Reject blank password
    @Test
    void shouldRejectBlankPassword() {

        String output = runMenu(
                "1\nJohn\nSmith\njohn123\n\n0\n");

        assertTrue(output.contains("Registration failed:"));

        assertTrue(output.contains(
                "Password must not be blank"));

        assertNull(customerDao.savedCustomer);
        assertEquals(0, customerDao.createCount);
    }

    // Test 18: Return to main menu after registration
    @Test
    void shouldReturnToMenuAfterRegistration() {

        String output = runMenu(
                "1\nJohn\nSmith\njohn123\nPassword123\n0\n");

        assertTrue(output.contains("Registration successful!"));

        assertTrue(output.contains(
                "Thank you for using our banking application."));

        assertTrue(
                output.lastIndexOf("BANKING APPLICATION")
                        > output.indexOf("Registration successful!")
        );
    }

    // Test 19: Continue after failed registration
    @Test
    void shouldContinueAfterRegistrationFailure() {

        String output = runMenu(
                "1\n\nSmith\njohn123\nPassword123\n"
                        + "1\nJohn\nSmith\njohn123\nPassword123\n0\n");

        assertTrue(output.contains("Registration failed:"));

        assertTrue(output.contains("Registration successful!"));

        assertNotNull(customerDao.savedCustomer);

        assertEquals(1, customerDao.createCount);
    }

    // ==========================================
    // Customer Login Tests - US-02
    // ==========================================

    // Test 20: Successful customer login
    @Test
    void shouldLoginCustomerSuccessfully() {

        createTestCustomer();

        String output = runMenu(
                "2\njohn123\nPassword123\n0\n0\n");

        assertTrue(output.contains("Login successful!"));
        assertTrue(output.contains("Welcome, John"));
        assertFalse(output.contains("Login failed:"));
    }

    // Test 21: Reject incorrect password
    @Test
    void shouldRejectIncorrectPassword() {

        createTestCustomer();

        String output = runMenu(
                "2\njohn123\nWrongPassword\n0\n");

        assertTrue(output.contains(
                "Login failed: Invalid username or password"));

        assertFalse(output.contains("Login successful!"));
        assertFalse(output.contains("--- CUSTOMER MENU ---"));
    }

    // Test 22: Reject unknown username
    @Test
    void shouldRejectUnknownUsername() {

        createTestCustomer();

        String output = runMenu(
                "2\nunknownUser\nPassword123\n0\n");

        assertTrue(output.contains(
                "Login failed: Invalid username or password"));

        assertFalse(output.contains("Login successful!"));
        assertFalse(output.contains("--- CUSTOMER MENU ---"));
    }

    // Test 23: Reject blank login username
    @Test
    void shouldRejectBlankLoginUsername() {

        createTestCustomer();

        String output = runMenu(
                "2\n\nPassword123\n0\n");

        assertTrue(output.contains(
                "Login failed: Invalid username or password"));

        assertFalse(output.contains("Login successful!"));
        assertFalse(output.contains("--- CUSTOMER MENU ---"));
    }

    // Test 24: Reject blank login password
    @Test
    void shouldRejectBlankLoginPassword() {

        createTestCustomer();

        String output = runMenu(
                "2\njohn123\n\n0\n");

        assertTrue(output.contains(
                "Login failed: Invalid username or password"));

        assertFalse(output.contains("Login successful!"));
        assertFalse(output.contains("--- CUSTOMER MENU ---"));
    }

    // Test 25: Display customer menu after login
    @Test
    void shouldDisplayCustomerMenuAfterLogin() {

        createTestCustomer();

        String output = runMenu(
                "2\njohn123\nPassword123\n0\n0\n");

        assertTrue(output.contains("Login successful!"));
        assertTrue(output.contains("--- CUSTOMER MENU ---"));
        assertTrue(output.contains("Customer: John"));
        assertTrue(output.contains("0. Logout"));
    }

    // Test 26: Successful customer logout
    @Test
    void shouldLogoutCustomerSuccessfully() {

        createTestCustomer();

        String output = runMenu(
                "2\njohn123\nPassword123\n0\n0\n");

        assertTrue(output.contains("Login successful!"));
        assertTrue(output.contains("Logout successful!"));

        assertTrue(output.contains(
                "Thank you for using our banking application."));

        assertTrue(
                output.lastIndexOf("BANKING APPLICATION")
                        > output.indexOf("Logout successful!")
        );
    }

    // Test 27: Continue after failed login
    @Test
    void shouldContinueAfterFailedLogin() {

        createTestCustomer();

        String output = runMenu(
                "2\njohn123\nWrongPassword\n"
                        + "2\njohn123\nPassword123\n0\n0\n");

        assertTrue(output.contains(
                "Login failed: Invalid username or password"));

        assertTrue(output.contains("Login successful!"));
        assertTrue(output.contains("Welcome, John"));
        assertTrue(output.contains("Logout successful!"));

        assertTrue(
                output.indexOf("Login failed:")
                        < output.indexOf("Login successful!")
        );
    }

    // ==========================================
    // Fake CustomerDao for unit testing
    // ==========================================

    private static class FakeCustomerDao implements CustomerDao {

        private Customer savedCustomer;
        private int createCount;

        @Override
        public Customer create(Customer customer) {

            createCount++;

            savedCustomer = new Customer(
                    1L,
                    customer.getFirstName(),
                    customer.getLastName(),
                    customer.getUsername(),
                    customer.getPasswordHash()
            );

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
        public List<Customer> searchByName(String name) {

            throw new UnsupportedOperationException();
        }

        @Override
        public boolean updateUsername(
                long customerId, String username) {

            throw new UnsupportedOperationException();
        }

        @Override
        public boolean updatePassword(
                long customerId, String passwordHash) {

            throw new UnsupportedOperationException();
        }
    }
}