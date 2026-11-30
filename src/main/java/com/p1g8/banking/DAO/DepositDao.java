package com.p1g8.banking.dao;

import java.math.BigDecimal;

public interface DepositDao {
    void deposit(long accountId, BigDecimal amount);
}
