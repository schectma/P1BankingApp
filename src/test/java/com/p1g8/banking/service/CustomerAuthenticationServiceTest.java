package com.p1g8.banking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.p1g8.banking.dao.CustomerDao;
import com.p1g8.banking.exception.AuthenticationException;
import com.p1g8.banking.model.Customer;
import com.p1g8.banking.security.PasswordHasher;

class CustomerAuthenticationServiceTest {
    @Test
    void authenticateReturnsCustomerAfterVerifyingPassword() {
        InMemoryCustomerDao customerDao = new InMemoryCustomerDao();
        String passwordHash = new PasswordHasher().hash("customer-password");
        Customer customer = customerDao.create(new Customer(
                7,
                "Ada",
                "Lovelace",
                "ada",
                passwordHash));
        CustomerAuthenticationService service =
                new CustomerAuthenticationService(customerDao);

        Customer authenticated =
                service.authenticate(" ada ", "customer-password");

        assertEquals(customer, authenticated);
        assertEquals(7, authenticated.getCustomerId());
        assertEquals("ada", authenticated.getUsername());
        assertEquals(passwordHash, authenticated.getPasswordHash());
    }

    @Test
    void authenticateUsesSameFailureForUnknownCustomerAndWrongPassword() {
        InMemoryCustomerDao customerDao = new InMemoryCustomerDao();
        customerDao.create(new Customer(
                7,
                "Ada",
                "Lovelace",
                "ada",
                new PasswordHasher().hash("customer-password")));
        CustomerAuthenticationService service =
                new CustomerAuthenticationService(customerDao);

        AuthenticationException wrongPassword = assertThrows(
                AuthenticationException.class,
                () -> service.authenticate("ada", "wrong-password"));
        AuthenticationException unknownCustomer = assertThrows(
                AuthenticationException.class,
                () -> service.authenticate("not-registered", "customer-password"));

        assertEquals(wrongPassword.getMessage(), unknownCustomer.getMessage());
    }

    @Test
    void authenticateRejectsBlankCredentialsAndMalformedStoredHash() {
        InMemoryCustomerDao customerDao = new InMemoryCustomerDao();
        customerDao.create(new Customer(
                8,
                "Grace",
                "Hopper",
                "grace",
                "invalid-hash"));
        CustomerAuthenticationService service =
                new CustomerAuthenticationService(customerDao);

        assertThrows(
                AuthenticationException.class,
                () -> service.authenticate(" ", "password"));
        assertThrows(
                AuthenticationException.class,
                () -> service.authenticate("grace", " "));
        assertThrows(
                AuthenticationException.class,
                () -> service.authenticate("grace", "password"));
    }

    private static class InMemoryCustomerDao implements CustomerDao {
        private final Map<String, Customer> customers = new HashMap<>();

        @Override
        public Customer create(Customer customer) {
            customers.put(customer.getUsername(), customer);
            return customer;
        }

        @Override
        public Optional<Customer> findById(long customerId) {
            return customers.values().stream()
                    .filter(customer -> customer.getCustomerId() == customerId)
                    .findFirst();
        }

        @Override
        public Optional<Customer> findByUsername(String username) {
            return Optional.ofNullable(customers.get(username));
        }

        @Override
        public List<Customer> searchByName(String name) {
            String query = name.toLowerCase(java.util.Locale.ROOT);
            return customers.values().stream()
                    .filter(customer -> (customer.getFirstName() + " "
                            + customer.getLastName())
                            .toLowerCase(java.util.Locale.ROOT)
                            .contains(query))
                    .toList();
        }

        @Override
        public boolean updateUsername(long customerId, String username) {
            return false;
        }

        @Override
        public boolean updatePassword(long customerId, String passwordHash) {
            return false;
        }
    }
}
