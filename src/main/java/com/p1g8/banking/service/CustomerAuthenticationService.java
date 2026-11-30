package com.p1g8.banking.service;

import java.util.Objects;

import com.p1g8.banking.dao.CustomerDao;
import com.p1g8.banking.exception.AuthenticationException;
import com.p1g8.banking.model.Customer;
import com.p1g8.banking.security.PasswordHasher;

public class CustomerAuthenticationService {
    private static final int MAX_USERNAME_LENGTH = 120;
    private static final String INVALID_CREDENTIALS =
            "Invalid username or password";

    private final CustomerDao customerDao;
    private final PasswordHasher passwordHasher;

    public CustomerAuthenticationService(CustomerDao customerDao) {
        this.customerDao = Objects.requireNonNull(customerDao, "customerDao");
        this.passwordHasher = new PasswordHasher();
    }

    public Customer authenticate(String username, String password) {
        if (username == null || username.isBlank()
                || username.trim().length() > MAX_USERNAME_LENGTH
                || password == null || password.isBlank()) {
            throw new AuthenticationException(INVALID_CREDENTIALS);
        }

        Customer customer = customerDao.findByUsername(username.trim())
                .orElseThrow(() -> new AuthenticationException(INVALID_CREDENTIALS));
        if (!passwordHasher.verify(password, customer.getPasswordHash())) {
            throw new AuthenticationException(INVALID_CREDENTIALS);
        }

        return customer;
    }
}
