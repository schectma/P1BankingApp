package com.p1g8.banking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.p1g8.banking.dao.CustomerDao;
import com.p1g8.banking.exception.DuplicateDataException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.Customer;

class CustomerRegistrationServiceTest {
    @Test
    void registerTrimsProfileFieldsAndPersistsSaltedPasswordHash() {
        InMemoryCustomerDao customerDao = new InMemoryCustomerDao();
        CustomerRegistrationService service =
                new CustomerRegistrationService(customerDao);

        Customer registered = service.register(
                "  Ada ",
                " Lovelace  ",
                " ada ",
                "correct horse battery staple");

        assertEquals("Ada", registered.getFirstName());
        assertEquals("Lovelace", registered.getLastName());
        assertEquals("ada", registered.getUsername());
        assertNotEquals("correct horse battery staple", registered.getPasswordHash());
        assertTrue(registered.getPasswordHash().startsWith("pbkdf2-sha256$"));
        assertEquals(registered.getPasswordHash(), customerDao.saved.get("ada").getPasswordHash());
    }

    @Test
    void registerRejectsAnExistingUsername() {
        InMemoryCustomerDao customerDao = new InMemoryCustomerDao();
        customerDao.create(new Customer(1, "Existing", "Customer", "taken", "hash"));
        CustomerRegistrationService service =
                new CustomerRegistrationService(customerDao);

        assertThrows(
                DuplicateDataException.class,
                () -> service.register("New", "Customer", "taken", "password"));
        assertEquals(1, customerDao.saved.size());
    }

    @Test
    void registerRejectsBlankOrOversizedRequiredFields() {
        CustomerRegistrationService service =
                new CustomerRegistrationService(new InMemoryCustomerDao());

        assertThrows(
                ValidationException.class,
                () -> service.register(" ", "Customer", "new-user", "password"));
        assertThrows(
                ValidationException.class,
                () -> service.register("New", "Customer", "new-user", "  "));
        assertThrows(
                ValidationException.class,
                () -> service.register("N".repeat(121), "Customer", "new-user", "password"));
    }

    @Test
    void registerPreservesDatabaseDuplicateProtectionAfterPrecheck() {
        CustomerDao customerDao = new InMemoryCustomerDao() {
            @Override
            public Optional<Customer> findByUsername(String username) {
                return Optional.empty();
            }

            @Override
            public Customer create(Customer customer) {
                throw new DuplicateDataException("Username is already registered");
            }
        };
        CustomerRegistrationService service =
                new CustomerRegistrationService(customerDao);

        assertThrows(
                DuplicateDataException.class,
                () -> service.register("New", "Customer", "racing-user", "password"));
    }

    private static class InMemoryCustomerDao implements CustomerDao {
        private final Map<String, Customer> saved = new HashMap<>();
        private long nextId = 1;

        @Override
        public Customer create(Customer customer) {
            Customer created = new Customer(
                    nextId++,
                    customer.getFirstName(),
                    customer.getLastName(),
                    customer.getUsername(),
                    customer.getPasswordHash());
            saved.put(created.getUsername(), created);
            return created;
        }

        @Override
        public Optional<Customer> findById(long customerId) {
            return saved.values().stream()
                    .filter(customer -> customer.getCustomerId() == customerId)
                    .findFirst();
        }

        @Override
        public Optional<Customer> findByUsername(String username) {
            return Optional.ofNullable(saved.get(username));
        }

        @Override
        public List<Customer> searchByName(String name) {
            String query = name.toLowerCase(java.util.Locale.ROOT);
            return saved.values().stream()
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
