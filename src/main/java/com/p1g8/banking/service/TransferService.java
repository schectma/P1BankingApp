package com.p1g8.banking.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.dao.TransferDao;
import com.p1g8.banking.exception.AccountNotFoundException;
import com.p1g8.banking.exception.UnauthorizedAccessException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.BankAccount;

public class TransferService {
    private final AccountDao accountDao;
    private final TransferDao transferDao;

    public TransferService(AccountDao accountDao, TransferDao transferDao) {
        this.accountDao = accountDao;
        this.transferDao = transferDao;
    }

    public void transfer(
            long customerId,
            long sourceAccountId,
            long destinationAccountId,
            BigDecimal amount) {
        BigDecimal validatedAmount =
                validateTransfer(customerId, sourceAccountId, destinationAccountId, amount);
        BankAccount sourceAccount = accountDao.findById(sourceAccountId)
                .orElseThrow(() -> new AccountNotFoundException(
                        "Source account not found: " + sourceAccountId));

        if (sourceAccount.customerId() != customerId) {
            throw new UnauthorizedAccessException(
                    "Customer does not own source account " + sourceAccountId);
        }

        transferDao.transfer(sourceAccountId, destinationAccountId, validatedAmount);
    }

    private BigDecimal validateTransfer(
            long customerId,
            long sourceAccountId,
            long destinationAccountId,
            BigDecimal amount) {
        if (customerId <= 0 || sourceAccountId <= 0 || destinationAccountId <= 0) {
            throw new ValidationException("Customer and account IDs must be positive");
        }
        if (sourceAccountId == destinationAccountId) {
            throw new ValidationException("Source and destination accounts must differ");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new ValidationException("Transfer amount must be positive");
        }
        try {
            return amount.setScale(2, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException e) {
            throw new ValidationException("Transfer amount cannot have fractions of a cent");
        }
    }
}
