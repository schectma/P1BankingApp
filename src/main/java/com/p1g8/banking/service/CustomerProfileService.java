package com.p1g8.banking.service;

import java.util.Objects;

import com.p1g8.banking.dao.CustomerDao;
import com.p1g8.banking.exception.DuplicateDataException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.Customer;
import com.p1g8.banking.security.PasswordHasher;

public class CustomerProfileService {
    private static final int MAX_USERNAME_LENGTH = 120;

    private final CustomerDao customerDao;
    private final PasswordHasher passwordHasher;

    public CustomerProfileService(CustomerDao customerDao) {
        this.customerDao = Objects.requireNonNull(customerDao, "customerDao");
        this.passwordHasher = new PasswordHasher();
    }

    public boolean updateUsername(long customerId, String username) {
        if (customerId <= 0) {
            throw new ValidationException("Customer ID must be positive");
        }
        String validatedUsername = requireText(username, "Username");

        customerDao.findByUsername(validatedUsername).ifPresent(existing -> {
            if (existing.getCustomerId() != customerId) {
                throw new DuplicateDataException("Username is already registered");
            }
        });

        return customerDao.updateUsername(customerId, validatedUsername);
    }

    public boolean updatePassword(long customerId, String password) {
        if (customerId <= 0) {
            throw new ValidationException("Customer ID must be positive");
        }
        if (password == null || password.isBlank()) {
            throw new ValidationException("Password must not be blank");
        }

        return customerDao.updatePassword(
                customerId,
                passwordHasher.hash(password));
    }

    private String requireText(String value, String field) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(field + " must not be blank");
        }
        String trimmed = value.trim();
        if (trimmed.length() > MAX_USERNAME_LENGTH) {
            throw new ValidationException(
                    field + " must not exceed " + MAX_USERNAME_LENGTH + " characters");
        }
        return trimmed;
    }
}
