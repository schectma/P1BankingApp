package com.p1g8.banking.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.dao.TransferDao;
import com.p1g8.banking.exception.AccountNotFoundException;
import com.p1g8.banking.exception.UnauthorizedAccessException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.AccountStatus;
import com.p1g8.banking.model.AccountType;
import com.p1g8.banking.model.BankAccount;

class TransferServiceTest {
    private static final long CUSTOMER_ID = 42;
    private static final long SOURCE_ACCOUNT_ID = 10;
    private static final long DESTINATION_ACCOUNT_ID = 20;

    private StubAccountDao accountDao;
    private RecordingTransferDao transferDao;
    private TransferService service;

    @BeforeEach
    void setUp() {
        accountDao = new StubAccountDao();
        accountDao.accounts.put(
                SOURCE_ACCOUNT_ID,
                new BankAccount(
                        SOURCE_ACCOUNT_ID,
                        CUSTOMER_ID,
                        "10000001",
                        AccountType.CHECKING,
                        new BigDecimal("100.00"),
                        AccountStatus.ACTIVE,
                        Instant.EPOCH));
        transferDao = new RecordingTransferDao();
        service = new TransferService(accountDao, transferDao);
    }

    @Test
    void transferDelegatesAfterVerifyingSourceOwnership() {
        service.transfer(
                CUSTOMER_ID,
                SOURCE_ACCOUNT_ID,
                DESTINATION_ACCOUNT_ID,
                new BigDecimal("12.50"));

        assertEquals(1, transferDao.calls);
        assertEquals(SOURCE_ACCOUNT_ID, transferDao.sourceAccountId);
        assertEquals(DESTINATION_ACCOUNT_ID, transferDao.destinationAccountId);
        assertEquals(new BigDecimal("12.50"), transferDao.amount);
    }

    @Test
    void transferRejectsSourceAccountOwnedByAnotherCustomer() {
        assertThrows(
                UnauthorizedAccessException.class,
                () -> service.transfer(
                        CUSTOMER_ID + 1,
                        SOURCE_ACCOUNT_ID,
                        DESTINATION_ACCOUNT_ID,
                        new BigDecimal("12.50")));

        assertEquals(0, transferDao.calls);
    }

    @Test
    void transferRejectsMissingSourceAccount() {
        assertThrows(
                AccountNotFoundException.class,
                () -> service.transfer(
                        CUSTOMER_ID,
                        SOURCE_ACCOUNT_ID + 1,
                        DESTINATION_ACCOUNT_ID,
                        new BigDecimal("12.50")));

        assertEquals(0, transferDao.calls);
    }

    @Test
    void transferRejectsInvalidInputsBeforeLookingUpAccount() {
        assertThrows(
                ValidationException.class,
                () -> service.transfer(
                        CUSTOMER_ID,
                        SOURCE_ACCOUNT_ID,
                        DESTINATION_ACCOUNT_ID,
                        new BigDecimal("1.001")));

        assertEquals(0, accountDao.findByIdCalls);
        assertEquals(0, transferDao.calls);
    }

    private static final class RecordingTransferDao implements TransferDao {
        private int calls;
        private long sourceAccountId;
        private long destinationAccountId;
        private BigDecimal amount;

        @Override
        public void transfer(
                long sourceAccountId,
                long destinationAccountId,
                BigDecimal amount) {
            calls++;
            this.sourceAccountId = sourceAccountId;
            this.destinationAccountId = destinationAccountId;
            this.amount = amount;
        }
    }

    private static final class StubAccountDao implements AccountDao {
        private final Map<Long, BankAccount> accounts = new HashMap<>();
        private int findByIdCalls;

        @Override
        public BankAccount create(BankAccount account) {
            throw new UnsupportedOperationException();
        }

        @Override
        public Optional<BankAccount> findById(long accountId) {
            findByIdCalls++;
            return Optional.ofNullable(accounts.get(accountId));
        }

        @Override
        public Optional<BankAccount> findByAccountNumber(String accountNumber) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<BankAccount> findByCustomerId(long customerId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean updateStatus(long accountId, AccountStatus status) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean updateBalance(long accountId, BigDecimal balance) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean deleteById(long accountId) {
            throw new UnsupportedOperationException();
        }
    }
}
