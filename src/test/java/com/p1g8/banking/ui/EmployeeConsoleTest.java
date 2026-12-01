package com.p1g8.banking.ui;

import com.p1g8.banking.exception.AuthenticationException;
import com.p1g8.banking.exception.CustomerNotFoundException;
import com.p1g8.banking.exception.InvalidAccountStatusException;
import com.p1g8.banking.model.AccountStatus;
import com.p1g8.banking.model.AccountType;
import com.p1g8.banking.model.BankAccount;
import com.p1g8.banking.model.CustomerSummary;
import com.p1g8.banking.model.Employee;
import com.p1g8.banking.model.Transaction;
import com.p1g8.banking.model.TransactionType;
import com.p1g8.banking.service.AccountFreezeService;
import com.p1g8.banking.service.EmployeeAuthenticationService;
import com.p1g8.banking.service.EmployeeCustomerLookupService;
import com.p1g8.banking.service.WireTransferService;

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
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class EmployeeConsoleTest {

    private final EmployeeAuthenticationService authenticationService = mock(EmployeeAuthenticationService.class);
    private final EmployeeCustomerLookupService lookupService = mock(EmployeeCustomerLookupService.class);
    private final WireTransferService wireTransferService = mock(WireTransferService.class);
    private final AccountFreezeService freezeService = mock(AccountFreezeService.class);
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private final Employee employee = new Employee(3, "Jamie", "Lee", "jlee", "hash", Instant.now());

    private EmployeeConsole console(String input) {
        ConsoleIO io = new ConsoleIO(
                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(out));
        return new EmployeeConsole(io, authenticationService, lookupService, wireTransferService, freezeService);
    }

    /** Logs in as the test employee, runs the given menu inputs, then logs out and backs out. */
    private void runLoggedIn(String... menuInputs) {
        when(authenticationService.authenticate("jlee", "secret")).thenReturn(employee);
        StringBuilder input = new StringBuilder("1\njlee\nsecret\n");
        for (String line : menuInputs) {
            input.append(line).append("\n");
        }
        input.append("7\n2\n");
        console(input.toString()).run();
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
        when(lookupService.searchCustomers(employee, "Grace")).thenReturn(List.of(
                new CustomerSummary(5, "Grace", "Hopper")));

        runLoggedIn("1", "Grace");

        verify(lookupService).searchCustomers(employee, "Grace");
        assertTrue(out.toString().contains("Grace Hopper"));
        assertTrue(out.toString().contains("Logged out."));
    }

    @Test
    void viewCustomerAccountsPrintsAccounts() {
        when(lookupService.getCustomerAccounts(employee, 5L)).thenReturn(List.of(
                new BankAccount(20, 5, "1112223334", AccountType.SAVINGS,
                        new BigDecimal("500.00"), AccountStatus.ACTIVE, Instant.now())));

        runLoggedIn("2", "5");

        verify(lookupService).getCustomerAccounts(employee, 5L);
        assertTrue(out.toString().contains("1112223334"));
    }

    @Test
    void viewCustomerTransactionHistoryUnknownCustomerShowsMessage() {
        when(lookupService.getCustomerTransactionHistory(any(), anyLong()))
                .thenThrow(new CustomerNotFoundException("Customer not found."));

        runLoggedIn("3", "999");

        assertTrue(out.toString().contains("Customer not found."));
        assertTrue(out.toString().contains("Logged out."));
    }

    @Test
    void viewCustomerTransactionHistoryPrintsTransactions() {
        when(lookupService.getCustomerTransactionHistory(employee, 5L)).thenReturn(List.of(
                new Transaction(200, 20, null, TransactionType.WITHDRAWAL,
                        new BigDecimal("50.00"), new BigDecimal("450.00"), null, Instant.now())));

        runLoggedIn("3", "5");

        verify(lookupService).getCustomerTransactionHistory(employee, 5L);
        assertTrue(out.toString().contains("WITHDRAWAL"));
    }

    @Test
    void wireTransferPassesNoteAndPrintsConfirmation() {
        runLoggedIn("4", "20", "21", "100.00", "Customer requested by phone");

        verify(wireTransferService).wireTransfer(3L, 20L, 21L, new BigDecimal("100.00"),
                "Customer requested by phone");
        assertTrue(out.toString().contains("Wire transfer of $100.00 completed."));
    }

    @Test
    void wireTransferRepromptsForBlankNote() {
        runLoggedIn("4", "20", "21", "100.00", "", "Verified with customer");

        verify(wireTransferService).wireTransfer(3L, 20L, 21L, new BigDecimal("100.00"),
                "Verified with customer");
        assertTrue(out.toString().contains("cannot be blank"));
    }

    @Test
    void freezeAccountCallsFreezeService() {
        runLoggedIn("5", "20");

        verify(freezeService).freezeAccount(3L, 20L);
        assertTrue(out.toString().contains("Account frozen."));
    }

    @Test
    void freezeFailureShowsMessageAndStaysInMenu() {
        doThrow(new InvalidAccountStatusException("Only active accounts can be frozen"))
                .when(freezeService).freezeAccount(3L, 20L);

        runLoggedIn("5", "20");

        assertTrue(out.toString().contains("Only active accounts can be frozen"));
        assertTrue(out.toString().contains("Logged out."));
    }

    @Test
    void unfreezeAccountPassesNote() {
        runLoggedIn("6", "20", "Fraud review cleared");

        verify(freezeService).unfreezeAccount(3L, 20L, "Fraud review cleared");
        assertTrue(out.toString().contains("Account unfrozen."));
    }
}
