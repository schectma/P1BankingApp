package com.p1g8.banking.service;

import java.util.Objects;

import com.p1g8.banking.dao.CustomerDao;
import com.p1g8.banking.exception.DuplicateDataException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.Customer;
import com.p1g8.banking.security.PasswordHasher;

public class CustomerRegistrationService {
    private static final int MAX_NAME_LENGTH = 120;
    private static final int MAX_USERNAME_LENGTH = 120;

    private final CustomerDao customerDao;
    private final PasswordHasher passwordHasher;

    public CustomerRegistrationService(CustomerDao customerDao) {
        this.customerDao = Objects.requireNonNull(customerDao, "customerDao");
        this.passwordHasher = new PasswordHasher();
    }

    public Customer register(
            String firstName,
            String lastName,
            String username,
            String password) {
        String validatedFirstName =
                requireText(firstName, "First name", MAX_NAME_LENGTH);
        String validatedLastName =
                requireText(lastName, "Last name", MAX_NAME_LENGTH);
        String validatedUsername =
                requireText(username, "Username", MAX_USERNAME_LENGTH);
        if (password == null || password.isBlank()) {
            throw new ValidationException("Password must not be blank");
        }

        if (customerDao.findByUsername(validatedUsername).isPresent()) {
            throw new DuplicateDataException("Username is already registered");
        }

        Customer customer = new Customer(
                0,
                validatedFirstName,
                validatedLastName,
                validatedUsername,
                passwordHasher.hash(password));
        return customerDao.create(customer);
    }

    private String requireText(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field + " must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new ValidationException(
                    field + " must not exceed " + maxLength + " characters");
        }
        return trimmed;
    }
}
