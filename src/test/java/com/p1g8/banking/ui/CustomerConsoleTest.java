package com.p1g8.banking.ui;

import com.p1g8.banking.exception.AuthenticationException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.AccountStatus;
import com.p1g8.banking.model.AccountType;
import com.p1g8.banking.model.BankAccount;
import com.p1g8.banking.model.Customer;
import com.p1g8.banking.service.AccountService;
import com.p1g8.banking.service.CustomerAuthenticationService;
import com.p1g8.banking.service.CustomerRegistrationService;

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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CustomerConsoleTest {

    private final CustomerRegistrationService registrationService = mock(CustomerRegistrationService.class);
    private final CustomerAuthenticationService authenticationService = mock(CustomerAuthenticationService.class);
    private final AccountService accountService = mock(AccountService.class);
    private final ByteArrayOutputStream out = new ByteArrayOutputStream();

    private CustomerConsole console(String input) {
        ConsoleIO io = new ConsoleIO(
                new ByteArrayInputStream(input.getBytes(StandardCharsets.UTF_8)),
                new PrintStream(out));
        return new CustomerConsole(io, registrationService, authenticationService, accountService);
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

        console(String.join("\n", "2", "alexd", "secret", "1", "6", "3") + "\n").run();

        verify(accountService).getCustomerAccounts(7L);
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

        console(String.join("\n", "2", "alexd", "secret", "3", "6", "3") + "\n").run();

        verify(accountService).openCheckingAccount(7L);
        assertTrue(out.toString().contains("9876543210"));
    }

    @Test
    void closeAccountFailureShowsMessageAndStaysInMenu() {
        Customer customer = new Customer(7, "Alex", "Doe", "alexd", "hash");
        when(authenticationService.authenticate("alexd", "secret")).thenReturn(customer);
        org.mockito.Mockito.doThrow(new ValidationException("Account balance must be zero before closing."))
                .when(accountService).closeAccount(7L, 10L);

        console(String.join("\n", "2", "alexd", "secret", "5", "10", "6", "3") + "\n").run();

        verify(accountService).closeAccount(7L, 10L);
        assertTrue(out.toString().contains("Account balance must be zero before closing."));
        assertTrue(out.toString().contains("Logged out."));
    }
}
