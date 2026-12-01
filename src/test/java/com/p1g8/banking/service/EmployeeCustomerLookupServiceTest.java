package com.p1g8.banking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.dao.CustomerDao;
import com.p1g8.banking.dao.EmployeeDao;
import com.p1g8.banking.dao.TransactionDao;
import com.p1g8.banking.exception.CustomerNotFoundException;
import com.p1g8.banking.exception.UnauthorizedAccessException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.AccountStatus;
import com.p1g8.banking.model.AccountType;
import com.p1g8.banking.model.BankAccount;
import com.p1g8.banking.model.Customer;
import com.p1g8.banking.model.CustomerSummary;
import com.p1g8.banking.model.Employee;
import com.p1g8.banking.model.Transaction;
import com.p1g8.banking.model.TransactionType;

class EmployeeCustomerLookupServiceTest {
    private final EmployeeDao employeeDao = mock(EmployeeDao.class);
    private final CustomerDao customerDao = mock(CustomerDao.class);
    private final AccountDao accountDao = mock(AccountDao.class);
    private final TransactionDao transactionDao = mock(TransactionDao.class);
    private final EmployeeCustomerLookupService service =
            new EmployeeCustomerLookupService(
                    employeeDao, customerDao, accountDao, transactionDao);

    private final Employee employee = new Employee(
            7, "Ada", "Employee", "ada", "hash", Instant.parse("2026-01-01T00:00:00Z"));
    private final Customer customer =
            new Customer(19, "Grace", "Hopper", "grace", "sensitive-hash");

    @BeforeEach
    void authenticateEmployee() {
        when(employeeDao.findById(employee.getEmployeeId()))
                .thenReturn(Optional.of(employee));
    }

    @Test
    void searchCustomersReturnsSafeSummariesForTrimmedName() {
        when(customerDao.searchByName("Grace"))
                .thenReturn(List.of(customer));

        List<CustomerSummary> results =
                service.searchCustomers(employee, " Grace ");

        assertEquals(List.of(new CustomerSummary(19, "Grace", "Hopper")), results);
        verify(customerDao).searchByName("Grace");
    }

    @Test
    void getCustomerAccountsReturnsAccountsAndBalances() {
        BankAccount account = account(31, new BigDecimal("125.50"));
        when(customerDao.findById(customer.getCustomerId()))
                .thenReturn(Optional.of(customer));
        when(accountDao.findByCustomerId(customer.getCustomerId()))
                .thenReturn(List.of(account));

        List<BankAccount> accounts =
                service.getCustomerAccounts(employee, customer.getCustomerId());

        assertEquals(List.of(account), accounts);
        assertEquals(new BigDecimal("125.50"), accounts.get(0).balance());
    }

    @Test
    void getCustomerTransactionHistoryCombinesAccountsNewestFirst() {
        BankAccount checking = account(31, new BigDecimal("125.50"));
        BankAccount savings = account(32, new BigDecimal("900.00"));
        Transaction earlier = transaction(4, checking.accountId(),
                Instant.parse("2026-01-01T00:00:00Z"));
        Transaction later = transaction(5, savings.accountId(),
                Instant.parse("2026-02-01T00:00:00Z"));
        when(customerDao.findById(customer.getCustomerId()))
                .thenReturn(Optional.of(customer));
        when(accountDao.findByCustomerId(customer.getCustomerId()))
                .thenReturn(List.of(checking, savings));
        when(transactionDao.findByAccountId(checking.accountId()))
                .thenReturn(List.of(earlier));
        when(transactionDao.findByAccountId(savings.accountId()))
                .thenReturn(List.of(later));

        List<Transaction> history =
                service.getCustomerTransactionHistory(employee, customer.getCustomerId());

        assertEquals(List.of(later, earlier), history);
    }

    @Test
    void employeeOnlyOperationsRejectUnknownEmployee() {
        when(employeeDao.findById(employee.getEmployeeId()))
                .thenReturn(Optional.empty());

        assertThrows(
                UnauthorizedAccessException.class,
                () -> service.searchCustomers(employee, "Grace"));
        verifyNoInteractions(customerDao, accountDao, transactionDao);
    }

    @Test
    void searchRejectsBlankOrOversizedNames() {
        assertThrows(
                ValidationException.class,
                () -> service.searchCustomers(employee, "  "));
        assertThrows(
                ValidationException.class,
                () -> service.searchCustomers(employee, "x".repeat(242)));
        verifyNoInteractions(customerDao);
    }

    @Test
    void accountLookupRejectsMissingCustomer() {
        when(customerDao.findById(customer.getCustomerId()))
                .thenReturn(Optional.empty());

        assertThrows(
                CustomerNotFoundException.class,
                () -> service.getCustomerAccounts(employee, customer.getCustomerId()));
        verifyNoInteractions(accountDao);
    }

    private BankAccount account(long accountId, BigDecimal balance) {
        return new BankAccount(
                accountId,
                customer.getCustomerId(),
                "account-" + accountId,
                AccountType.CHECKING,
                balance,
                AccountStatus.ACTIVE,
                Instant.parse("2026-01-01T00:00:00Z"));
    }

    private Transaction transaction(long transactionId, long accountId, Instant createdAt) {
        return new Transaction(
                transactionId,
                accountId,
                null,
                TransactionType.DEPOSIT,
                BigDecimal.ONE,
                BigDecimal.ONE,
                null,
                createdAt);
    }
}
