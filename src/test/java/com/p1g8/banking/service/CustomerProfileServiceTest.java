package com.p1g8.banking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.p1g8.banking.dao.CustomerDao;
import com.p1g8.banking.exception.DuplicateDataException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.Customer;
import com.p1g8.banking.security.PasswordHasher;

class CustomerProfileServiceTest {
    @Test
    void updateUsernameTrimsAndPersistsUsername() {
        InMemoryCustomerDao customerDao = new InMemoryCustomerDao();
        customerDao.create(new Customer(1, "Ada", "Lovelace", "ada", "hash"));
        CustomerProfileService service = new CustomerProfileService(customerDao);

        assertTrue(service.updateUsername(1, "  ada-new  "));

        assertTrue(customerDao.findByUsername("ada").isEmpty());
        assertEquals(1, customerDao.findByUsername("ada-new").orElseThrow().getCustomerId());
    }

    @Test
    void updateUsernameRejectsDuplicatesAndInvalidValues() {
        InMemoryCustomerDao customerDao = new InMemoryCustomerDao();
        customerDao.create(new Customer(1, "Ada", "Lovelace", "ada", "hash"));
        customerDao.create(new Customer(2, "Grace", "Hopper", "grace", "hash"));
        CustomerProfileService service = new CustomerProfileService(customerDao);

        assertThrows(
                DuplicateDataException.class,
                () -> service.updateUsername(1, "grace"));
        assertThrows(
                ValidationException.class,
                () -> service.updateUsername(1, " "));
        assertThrows(
                ValidationException.class,
                () -> service.updateUsername(1, "u".repeat(121)));
    }

    @Test
    void updatePasswordStoresHashAndReturnsFalseForMissingCustomer() {
        InMemoryCustomerDao customerDao = new InMemoryCustomerDao();
        customerDao.create(new Customer(1, "Ada", "Lovelace", "ada", "old-hash"));
        CustomerProfileService service = new CustomerProfileService(customerDao);

        assertTrue(service.updatePassword(1, "new-password"));
        String passwordHash =
                customerDao.findById(1).orElseThrow().getPasswordHash();
        assertNotEquals("new-password", passwordHash);
        assertTrue(new PasswordHasher().verify("new-password", passwordHash));
        assertFalse(service.updatePassword(99, "new-password"));
        assertThrows(
                ValidationException.class,
                () -> service.updatePassword(1, " "));
    }

    private static class InMemoryCustomerDao implements CustomerDao {
        private final Map<Long, Customer> customers = new HashMap<>();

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
            return customers.values().stream()
                    .filter(customer -> customer.getUsername().equals(username))
                    .findFirst();
        }

        @Override
        public boolean updateUsername(long customerId, String username) {
            Customer customer = customers.get(customerId);
            if (customer == null) {
                return false;
            }
            customers.put(customerId, new Customer(
                    customer.getCustomerId(),
                    customer.getFirstName(),
                    customer.getLastName(),
                    username,
                    customer.getPasswordHash()));
            return true;
        }

        @Override
        public boolean updatePassword(long customerId, String passwordHash) {
            Customer customer = customers.get(customerId);
            if (customer == null) {
                return false;
            }
            customers.put(customerId, new Customer(
                    customer.getCustomerId(),
                    customer.getFirstName(),
                    customer.getLastName(),
                    customer.getUsername(),
                    passwordHash));
            return true;
        }

        @Override
        public List<Customer> searchByName(String name) {
            String query = name.toLowerCase(Locale.ROOT);
            return customers.values().stream()
                    .filter(customer -> (customer.getFirstName() + " " + customer.getLastName())
                            .toLowerCase(Locale.ROOT)
                            .contains(query))
                    .toList();
        }
    }
}
