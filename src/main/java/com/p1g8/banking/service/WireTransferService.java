package com.p1g8.banking.service;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.dao.TransferDao;
import com.p1g8.banking.exception.AccountNotFoundException;
import com.p1g8.banking.exception.InvalidAccountStatusException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.AccountStatus;
import com.p1g8.banking.model.BankAccount;

import java.math.BigDecimal;

public class WireTransferService {
    private final AccountDao accountDao;
    private final TransferDao transferDao;

    public WireTransferService(AccountDao accountDao, TransferDao transferDao) {
        this.accountDao = accountDao;
        this.transferDao = transferDao;
    }

    //Employee wire transfer on a customer's behalf, according to US 22
    public void wireTransfer(long employeeId, long sourceAccountId, long destinationAccountId, BigDecimal amount) {
        if (employeeId <= 0 || sourceAccountId <= 0 || destinationAccountId <= 0) {
            throw new ValidationException("Invalid employee or account ID");
        }
        if (sourceAccountId == destinationAccountId) {
            throw new ValidationException("Source and destination accounts must differ");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new ValidationException("Transfer amount must be positive");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new ValidationException("Amount cannot exceed two decimal places");
        }
        BankAccount source = findAccount(sourceAccountId);
        BankAccount destination = findAccount(destinationAccountId);

        if (source.status() != AccountStatus.ACTIVE || destination.status() != AccountStatus.ACTIVE) {
            throw new InvalidAccountStatusException("Both accounts must be active");
        }
        if (source.balance().compareTo(amount) < 0) {
            throw new ValidationException("Insufficient balance");
        }
        transferDao.transfer(sourceAccountId, destinationAccountId, amount);
    }

    private BankAccount findAccount(long accountId) {
        return accountDao.findById(accountId)
                .orElseThrow(() -> new AccountNotFoundException("Account not found: " + accountId));
    }
}
