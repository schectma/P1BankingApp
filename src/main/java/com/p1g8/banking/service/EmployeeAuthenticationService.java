package com.p1g8.banking.service;

import java.util.Objects;

import com.p1g8.banking.dao.EmployeeDao;
import com.p1g8.banking.exception.AuthenticationException;
import com.p1g8.banking.model.Employee;
import com.p1g8.banking.security.PasswordHasher;

public class EmployeeAuthenticationService {
    private static final int MAX_USERNAME_LENGTH = 120;
    private static final String INVALID_CREDENTIALS =
            "Invalid username or password";

    private final EmployeeDao employeeDao;
    private final PasswordHasher passwordHasher;

    public EmployeeAuthenticationService(EmployeeDao employeeDao) {
        this.employeeDao = Objects.requireNonNull(employeeDao, "employeeDao");
        this.passwordHasher = new PasswordHasher();
    }

    public Employee authenticate(String username, String password) {
        if (username == null || username.isBlank()
                || username.trim().length() > MAX_USERNAME_LENGTH
                || password == null || password.isBlank()) {
            throw new AuthenticationException(INVALID_CREDENTIALS);
        }

        Employee employee = employeeDao.findByUserName(username.trim())
                .orElseThrow(() -> new AuthenticationException(INVALID_CREDENTIALS));
        if (!passwordHasher.verify(password, employee.getPasswordHash())) {
            throw new AuthenticationException(INVALID_CREDENTIALS);
        }

        return employee;
    }
}
