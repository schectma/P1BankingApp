package com.p1g8.banking.ui;

import com.p1g8.banking.exception.AuthenticationException;
import com.p1g8.banking.exception.InsufficientFundsException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.AccountStatus;
import com.p1g8.banking.model.AccountType;
import com.p1g8.banking.model.BankAccount;
import com.p1g8.banking.model.Customer;
import com.p1g8.banking.model.Transaction;
import com.p1g8.banking.model.TransactionType;
import com.p1g8.banking.service.AccountService;
import com.p1g8.banking.service.CustomerAuthenticationService;
import com.p1g8.banking.service.CustomerProfileService;
import com.p1g8.banking.service.CustomerRegistrationService;
import com.p1g8.banking.service.TransactionHistoryService;
import com.p1g8.banking.service.TransactionService;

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
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CustomerConsoleTest {

    private final CustomerRegistrationService registrationService = mock(CustomerRegistrationService.class);
    private final CustomerAuthenticationService authenticationService = mock(CustomerAuthenticationService.class);
    private final CustomerProfileService profileService = mock(CustomerProfileService.class);
    private final AccountService accountService = mock(AccountService.class);
    private final TransactionService transactionService = mock(TransactionService.class);
    private final TransactionHistoryService transactionHistoryService = mock(TransactionHistoryService.class);
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();

    private CustomerConsole console(String input) {
        ConsoleIO io = new ConsoleIO(
                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(out));
        return new CustomerConsole(io, registrationService, authenticationService, profileService,
                accountService, transactionService, transactionHistoryService);
    }

    @Test
    void registerCallsRegistrationServiceAndShowsWelcome() {
        when(registrationService.register("Alex", "Doe", "alexd", "secret"))
                .thenReturn(new Customer(1, "Alex", "Doe", "alexd", "hash"));

        console(String.join("\n", "1", "Alex", "Doe", "alexd", "secret", "3") + "\n").run();

        verify(registrationService).register("Alex", "Doe", "alexd", "secret");
        assertTrue(out.toString().contains("Welcome, Alex!"));
    }

    @Test
    void registerShowsMessageOnValidationFailure() {
        when(registrationService.register(any(), any(), any(), any()))
                .thenThrow(new ValidationException("Username is already registered"));

        console(String.join("\n", "1", "Alex", "Doe", "alexd", "secret", "3") + "\n").run();

        assertTrue(out.toString().contains("Username is already registered"));
    }

    @Test
    void loginWithBadCredentialsShowsMessageAndReturnsToMenu() {
        when(authenticationService.authenticate("alexd", "wrong"))
                .thenThrow(new AuthenticationException("Invalid username or password"));

        console(String.join("\n", "2", "alexd", "wrong", "3") + "\n").run();

        assertTrue(out.toString().contains("Invalid username or password"));
    }

    @Test
    void loginThenViewAccountsThenLogOut() {
        Customer customer = new Customer(7, "Alex", "Doe", "alexd", "hash");
        when(authenticationService.authenticate("alexd", "secret")).thenReturn(customer);
        when(accountService.getCustomerAccounts(7L)).thenReturn(List.of(
                new BankAccount(10, 7, "1234567890", AccountType.CHECKING,
                        new BigDecimal("100.00"), AccountStatus.ACTIVE, Instant.now())));

        console(String.join("\n", "2", "alexd", "secret", "1", "12", "3") + "\n").run();

        verify(accountService, times(3)).getCustomerAccounts(7L);
        assertTrue(out.toString().contains("1234567890"));
        assertTrue(out.toString().contains("Logged out."));
    }

    @Test
    void openCheckingAccountPrintsNewAccount() {
        Customer customer = new Customer(7, "Alex", "Doe", "alexd", "hash");
        when(authenticationService.authenticate("alexd", "secret")).thenReturn(customer);
        when(accountService.openCheckingAccount(7L)).thenReturn(
                new BankAccount(11, 7, "9876543210", AccountType.CHECKING,
                        BigDecimal.ZERO, AccountStatus.ACTIVE, Instant.now()));

        console(String.join("\n", "2", "alexd", "secret", "3", "12", "3") + "\n").run();

        verify(accountService).openCheckingAccount(7L);
        assertTrue(out.toString().contains("9876543210"));
    }

    @Test
    void closeAccountFailureShowsMessageAndStaysInMenu() {
        Customer customer = new Customer(7, "Alex", "Doe", "alexd", "hash");
        when(authenticationService.authenticate("alexd", "secret")).thenReturn(customer);
        doThrow(new ValidationException("Account balance must be zero before closing."))
                .when(accountService).closeAccount(7L, 10L);

        console(String.join("\n", "2", "alexd", "secret", "5", "10", "12", "3") + "\n").run();

        verify(accountService).closeAccount(7L, 10L);
        assertTrue(out.toString().contains("Account balance must be zero before closing."));
        assertTrue(out.toString().contains("Logged out."));
    }

    @Test
    void depositCallsTransactionServiceAndPrintsConfirmation() {
        Customer customer = new Customer(7, "Alex", "Doe", "alexd", "hash");
        when(authenticationService.authenticate("alexd", "secret")).thenReturn(customer);

        console(String.join("\n", "2", "alexd", "secret", "6", "10", "25.00", "12", "3") + "\n").run();

        verify(transactionService).deposit(7L, 10L, new BigDecimal("25.00"));
        assertTrue(out.toString().contains("Deposited $25.00."));
    }

    @Test
    void withdrawFailureShowsMessageAndStaysInMenu() {
        Customer customer = new Customer(7, "Alex", "Doe", "alexd", "hash");
        when(authenticationService.authenticate("alexd", "secret")).thenReturn(customer);
        doThrow(new InsufficientFundsException("Insufficient balance."))
                .when(transactionService).withdraw(7L, 10L, new BigDecimal("500.00"));

        console(String.join("\n", "2", "alexd", "secret", "7", "10", "500.00", "12", "3") + "\n").run();

        verify(transactionService).withdraw(7L, 10L, new BigDecimal("500.00"));
        assertTrue(out.toString().contains("Insufficient balance."));
        assertTrue(out.toString().contains("Logged out."));
    }

    @Test
    void transferCallsTransactionServiceAndPrintsConfirmation() {
        Customer customer = new Customer(7, "Alex", "Doe", "alexd", "hash");
        when(authenticationService.authenticate("alexd", "secret")).thenReturn(customer);

        console(String.join("\n", "2", "alexd", "secret", "8", "10", "11", "15.00", "12", "3") + "\n").run();

        verify(transactionService).transfer(7L, 10L, 11L, new BigDecimal("15.00"));
        assertTrue(out.toString().contains("Transferred $15.00."));
    }

    @Test
    void viewTransactionHistoryWithoutFilterPrintsTransactions() {
        Customer customer = new Customer(7, "Alex", "Doe", "alexd", "hash");
        when(authenticationService.authenticate("alexd", "secret")).thenReturn(customer);
        when(transactionHistoryService.getTransactionHistory(7L, 10L)).thenReturn(List.of(
                new Transaction(100, 10, null, TransactionType.DEPOSIT,
                        new BigDecimal("25.00"), new BigDecimal("125.00"), null, Instant.now())));

        console(String.join("\n", "2", "alexd", "secret", "9", "10", "n", "12", "3") + "\n").run();

        verify(transactionHistoryService).getTransactionHistory(7L, 10L);
        assertTrue(out.toString().contains("DEPOSIT"));
    }

    @Test
    void viewTransactionHistoryWithTypeAndDateFilter() {
        Customer customer = new Customer(7, "Alex", "Doe", "alexd", "hash");
        when(authenticationService.authenticate("alexd", "secret")).thenReturn(customer);
        Instant from = java.time.LocalDate.parse("2026-01-01").atStartOfDay(java.time.ZoneOffset.UTC).toInstant();
        Instant to = java.time.LocalDate.parse("2026-02-01").atStartOfDay(java.time.ZoneOffset.UTC).toInstant();
        when(transactionHistoryService.filterTransactionHistory(
                7L, 10L, TransactionType.WITHDRAWAL, from, to))
                .thenReturn(List.of());

        console(String.join("\n", "2", "alexd", "secret", "9", "10", "y", "WITHDRAWAL", "y",
                "2026-01-01", "2026-02-01", "12", "3") + "\n").run();

        verify(transactionHistoryService).filterTransactionHistory(7L, 10L, TransactionType.WITHDRAWAL, from, to);
        assertTrue(out.toString().contains("No matching transactions."));
    }

    @Test
    void updateUsernameCallsProfileServiceAndReportsResult() {
        Customer customer = new Customer(7, "Alex", "Doe", "alexd", "hash");
        when(authenticationService.authenticate("alexd", "secret")).thenReturn(customer);
        when(profileService.updateUsername(7L, "newname")).thenReturn(true);

        console(String.join("\n", "2", "alexd", "secret", "10", "newname", "12", "3") + "\n").run();

        verify(profileService).updateUsername(7L, "newname");
        assertTrue(out.toString().contains("Username updated."));
    }

    @Test
    void updatePasswordCallsProfileServiceAndReportsResult() {
        Customer customer = new Customer(7, "Alex", "Doe", "alexd", "hash");
        when(authenticationService.authenticate("alexd", "secret")).thenReturn(customer);
        when(profileService.updatePassword(7L, "newpass")).thenReturn(true);

        console(String.join("\n", "2", "alexd", "secret", "11", "newpass", "12", "3") + "\n").run();

        verify(profileService).updatePassword(7L, "newpass");
        assertTrue(out.toString().contains("Password updated."));
    }
}
