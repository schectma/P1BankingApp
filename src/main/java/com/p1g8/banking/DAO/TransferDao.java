package com.p1g8.banking.dao;

import java.math.BigDecimal;

public interface TransferDao {
    void transfer(long sourceAccountId, long destinationAccountId, BigDecimal amount);
}
