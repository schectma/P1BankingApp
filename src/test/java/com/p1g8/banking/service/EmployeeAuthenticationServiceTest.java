package com.p1g8.banking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.p1g8.banking.dao.EmployeeDao;
import com.p1g8.banking.exception.AuthenticationException;
import com.p1g8.banking.model.Employee;
import com.p1g8.banking.security.PasswordHasher;

class EmployeeAuthenticationServiceTest {
    @Test
    void authenticateReturnsEmployeeAfterVerifyingPassword() {
        InMemoryEmployeeDao employeeDao = new InMemoryEmployeeDao();
        String passwordHash = new PasswordHasher().hash("employee-password");
        Employee employee = new Employee(
                7, "Ada", "Lovelace", "ada", passwordHash, Instant.now());
        employeeDao.add(employee);
        EmployeeAuthenticationService service =
                new EmployeeAuthenticationService(employeeDao);

        Employee authenticated =
                service.authenticate(" ada ", "employee-password");

        assertEquals(employee, authenticated);
        assertEquals(7, authenticated.getEmployeeId());
        assertEquals("ada", authenticated.getUserName());
        assertEquals(passwordHash, authenticated.getPasswordHash());
    }

    @Test
    void authenticateUsesSameFailureForUnknownEmployeeAndWrongPassword() {
        InMemoryEmployeeDao employeeDao = new InMemoryEmployeeDao();
        employeeDao.add(new Employee(
                7,
                "Ada",
                "Lovelace",
                "ada",
                new PasswordHasher().hash("employee-password"),
                Instant.now()));
        EmployeeAuthenticationService service =
                new EmployeeAuthenticationService(employeeDao);

        AuthenticationException wrongPassword = assertThrows(
                AuthenticationException.class,
                () -> service.authenticate("ada", "wrong-password"));
        AuthenticationException unknownEmployee = assertThrows(
                AuthenticationException.class,
                () -> service.authenticate("not-registered", "employee-password"));

        assertEquals(wrongPassword.getMessage(), unknownEmployee.getMessage());
    }

    @Test
    void authenticateRejectsBlankCredentialsAndMalformedStoredHash() {
        InMemoryEmployeeDao employeeDao = new InMemoryEmployeeDao();
        employeeDao.add(new Employee(
                8, "Grace", "Hopper", "grace", "invalid-hash", Instant.now()));
        EmployeeAuthenticationService service =
                new EmployeeAuthenticationService(employeeDao);

        assertThrows(
                AuthenticationException.class,
                () -> service.authenticate(" ", "password"));
        assertThrows(
                AuthenticationException.class,
                () -> service.authenticate("grace", " "));
        assertThrows(
                AuthenticationException.class,
                () -> service.authenticate("grace", "password"));
        assertThrows(
                AuthenticationException.class,
                () -> service.authenticate("a".repeat(121), "password"));
    }

    private static class InMemoryEmployeeDao implements EmployeeDao {
        private final Map<String, Employee> employees = new HashMap<>();

        void add(Employee employee) {
            employees.put(employee.getUserName(), employee);
        }

        @Override
        public Optional<Employee> findById(long employeeId) {
            return employees.values().stream()
                    .filter(employee -> employee.getEmployeeId() == employeeId)
                    .findFirst();
        }

        @Override
        public Optional<Employee> findByUserName(String userName) {
            return Optional.ofNullable(employees.get(userName));
        }
    }
}
