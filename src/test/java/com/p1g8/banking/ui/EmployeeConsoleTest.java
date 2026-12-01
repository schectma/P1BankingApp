package com.p1g8.banking.ui;

import com.p1g8.banking.exception.AuthenticationException;
import com.p1g8.banking.exception.CustomerNotFoundException;
import com.p1g8.banking.model.AccountStatus;
import com.p1g8.banking.model.AccountType;
import com.p1g8.banking.model.BankAccount;
import com.p1g8.banking.model.CustomerSummary;
import com.p1g8.banking.model.Employee;
import com.p1g8.banking.model.Transaction;
import com.p1g8.banking.model.TransactionType;
import com.p1g8.banking.service.EmployeeAuthenticationService;
import com.p1g8.banking.service.EmployeeCustomerLookupService;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EmployeeConsoleTest {

    private final EmployeeAuthenticationService authenticationService = mock(EmployeeAuthenticationService.class);
    private final EmployeeCustomerLookupService lookupService = mock(EmployeeCustomerLookupService.class);
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final Employee employee = new Employee(3, "Jamie", "Lee", "jlee", "hash", Instant.now());

    private EmployeeConsole console(String input) {
        ConsoleIO io = new ConsoleIO(
                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(out));
        return new EmployeeConsole(io, authenticationService, lookupService);
    }

    @Test
    void loginWithBadCredentialsShowsMessageAndReturnsToMenu() {
        when(authenticationService.authenticate("jlee", "wrong"))
                .thenThrow(new AuthenticationException("Invalid username or password"));

        console(String.join("\n", "1", "jlee", "wrong", "2") + "\n").run();

        assertTrue(out.toString().contains("Invalid username or password"));
    }

    @Test
    void searchCustomersPrintsMatches() {
        when(authenticationService.authenticate("jlee", "secret")).thenReturn(employee);
        when(lookupService.searchCustomers(eq(employee), eq("Grace"))).thenReturn(List.of(
                new CustomerSummary(5, "Grace", "Hopper")));

        console(String.join("\n", "1", "jlee", "secret", "1", "Grace", "4", "2") + "\n").run();

        verify(lookupService).searchCustomers(employee, "Grace");
        assertTrue(out.toString().contains("Grace Hopper"));
        assertTrue(out.toString().contains("Logged out."));
    }

    @Test
    void viewCustomerAccountsPrintsAccounts() {
        when(authenticationService.authenticate("jlee", "secret")).thenReturn(employee);
        when(lookupService.getCustomerAccounts(employee, 5L)).thenReturn(List.of(
                new BankAccount(20, 5, "1112223334", AccountType.SAVINGS,
                        new BigDecimal("500.00"), AccountStatus.ACTIVE, Instant.now())));

        console(String.join("\n", "1", "jlee", "secret", "2", "5", "4", "2") + "\n").run();

        verify(lookupService).getCustomerAccounts(employee, 5L);
        assertTrue(out.toString().contains("1112223334"));
    }

    @Test
    void viewCustomerTransactionHistoryUnknownCustomerShowsMessage() {
        when(authenticationService.authenticate("jlee", "secret")).thenReturn(employee);
        when(lookupService.getCustomerTransactionHistory(any(), org.mockito.ArgumentMatchers.anyLong()))
                .thenThrow(new CustomerNotFoundException("Customer not found."));

        console(String.join("\n", "1", "jlee", "secret", "3", "999", "4", "2") + "\n").run();

        assertTrue(out.toString().contains("Customer not found."));
        assertTrue(out.toString().contains("Logged out."));
    }

    @Test
    void viewCustomerTransactionHistoryPrintsTransactions() {
        when(authenticationService.authenticate("jlee", "secret")).thenReturn(employee);
        when(lookupService.getCustomerTransactionHistory(employee, 5L)).thenReturn(List.of(
                new Transaction(200, 20, null, TransactionType.WITHDRAWAL,
                        new BigDecimal("50.00"), new BigDecimal("450.00"), null, Instant.now())));

        console(String.join("\n", "1", "jlee", "secret", "3", "5", "4", "2") + "\n").run();

        verify(lookupService).getCustomerTransactionHistory(employee, 5L);
        assertTrue(out.toString().contains("WITHDRAWAL"));
    }
}
