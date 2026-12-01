package com.p1g8.banking.service;

import com.p1g8.banking.dao.TransactionDao;
import com.p1g8.banking.exception.UnauthorizedAccessException;
import com.p1g8.banking.model.Transaction;
import com.p1g8.banking.model.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class TransactionHistoryServiceTest {

    private AccountService accountService;
    private TransactionDao transactionDao;
    private TransactionHistoryService transactionHistoryService;

    @BeforeEach
    void setUp() {
        accountService = mock(AccountService.class);
        transactionDao = mock(TransactionDao.class);
        transactionHistoryService = new TransactionHistoryService(
                accountService, transactionDao);
    }

    @Test
    void returnsTransactionsForAnOwnedAccount() {
        List<Transaction> transactions = List.of(new Transaction(
                1L,
                20L,
                null,
                TransactionType.DEPOSIT,
                new BigDecimal("25.00"),
                new BigDecimal("125.00"),
                null,
                Instant.parse("2026-01-01T00:00:00Z")
        ));
        when(transactionDao.findByAccountId(20L)).thenReturn(transactions);

        List<Transaction> result =
                transactionHistoryService.getTransactionHistory(10L, 20L);

        assertEquals(transactions, result);
        verify(accountService).getCustomerAccount(10L, 20L);
        verify(transactionDao).findByAccountId(20L);
    }

    @Test
    void rejectsHistoryAccessWhenTheAccountIsNotOwned() {
        doThrow(new UnauthorizedAccessException("You don't have access to this account."))
                .when(accountService).getCustomerAccount(11L, 20L);

        assertThrows(UnauthorizedAccessException.class,
                () -> transactionHistoryService.getTransactionHistory(11L, 20L));

        verifyNoInteractions(transactionDao);
    }

    @Test
    void filtersTransactionsByTypeWithoutDateBounds() {
        transactionHistoryService.filterTransactionHistory(
                10L, 20L, TransactionType.DEPOSIT, null, null);

        verify(accountService).getCustomerAccount(10L, 20L);
        verify(transactionDao).findByFilter(argThat(filter ->
                filter.getAccountId() == 20L
                        && filter.getType() == TransactionType.DEPOSIT
                        && filter.getFrom() == null
                        && filter.getToExclusive() == null));
    }

    @Test
    void filtersTransactionsByDateWithoutType() {
        Instant from = Instant.parse("2026-01-01T00:00:00Z");
        Instant toExclusive = Instant.parse("2026-02-01T00:00:00Z");

        transactionHistoryService.filterTransactionHistory(
                10L, 20L, null, from, toExclusive);

        verify(transactionDao).findByFilter(argThat(filter ->
                filter.getType() == null
                        && filter.getFrom().equals(from)
                        && filter.getToExclusive().equals(toExclusive)));
    }

    @Test
    void rejectsIncompleteDateBounds() {
        assertThrows(IllegalArgumentException.class,
                () -> transactionHistoryService.filterTransactionHistory(
                        10L, 20L, null,
                        Instant.parse("2026-01-01T00:00:00Z"), null));

        verifyNoInteractions(transactionDao);
    }
}
