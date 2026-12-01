package com.p1g8.banking.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.dao.CustomerDao;
import com.p1g8.banking.dao.EmployeeDao;
import com.p1g8.banking.dao.TransactionDao;
import com.p1g8.banking.exception.CustomerNotFoundException;
import com.p1g8.banking.exception.UnauthorizedAccessException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.BankAccount;
import com.p1g8.banking.model.Customer;
import com.p1g8.banking.model.CustomerSummary;
import com.p1g8.banking.model.Employee;
import com.p1g8.banking.model.Transaction;

public class EmployeeCustomerLookupService {
    private static final int MAX_SEARCH_LENGTH = 241;

    private final EmployeeDao employeeDao;
    private final CustomerDao customerDao;
    private final AccountDao accountDao;
    private final TransactionDao transactionDao;

    public EmployeeCustomerLookupService(
            EmployeeDao employeeDao,
            CustomerDao customerDao,
            AccountDao accountDao,
            TransactionDao transactionDao) {
        this.employeeDao = Objects.requireNonNull(employeeDao, "employeeDao");
        this.customerDao = Objects.requireNonNull(customerDao, "customerDao");
        this.accountDao = Objects.requireNonNull(accountDao, "accountDao");
        this.transactionDao = Objects.requireNonNull(transactionDao, "transactionDao");
    }

    public List<CustomerSummary> searchCustomers(Employee employee, String name) {
        requireEmployee(employee);
        if (name == null || name.isBlank() || name.strip().length() > MAX_SEARCH_LENGTH) {
            throw new ValidationException("Enter a customer name to search.");
        }

        return customerDao.searchByName(name.strip()).stream()
                .map(this::toSummary)
                .toList();
    }

    public List<BankAccount> getCustomerAccounts(Employee employee, long customerId) {
        requireEmployee(employee);
        requireCustomer(customerId);
        return accountDao.findByCustomerId(customerId);
    }

    public List<Transaction> getCustomerTransactionHistory(
            Employee employee, long customerId) {
        requireEmployee(employee);
        requireCustomer(customerId);

        List<Transaction> transactions = new ArrayList<>();
        for (BankAccount account : accountDao.findByCustomerId(customerId)) {
            transactions.addAll(transactionDao.findByAccountId(account.accountId()));
        }
        transactions.sort(Comparator
                .comparing(Transaction::getCreatedAt)
                .reversed()
                .thenComparing(
                        Comparator.comparingLong(Transaction::getTransactionId)
                                .reversed()));
        return List.copyOf(transactions);
    }

    private void requireEmployee(Employee employee) {
        if (employee == null
                || employee.getEmployeeId() <= 0
                || employeeDao.findById(employee.getEmployeeId()).isEmpty()) {
            throw new UnauthorizedAccessException(
                    "Employee authentication is required.");
        }
    }

    private void requireCustomer(long customerId) {
        if (customerId <= 0) {
            throw new ValidationException("Invalid customer ID.");
        }
        customerDao.findById(customerId).orElseThrow(
                () -> new CustomerNotFoundException("Customer not found."));
    }

    private CustomerSummary toSummary(Customer customer) {
        return new CustomerSummary(
                customer.getCustomerId(),
                customer.getFirstName(),
                customer.getLastName());
    }
}
