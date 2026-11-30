package com.p1g8.banking.config;

import java.util.Objects;
import java.util.Properties;

import com.p1g8.banking.dao.AccountDao;
import com.p1g8.banking.dao.AccountNoteDao;
import com.p1g8.banking.dao.CustomerDao;
import com.p1g8.banking.dao.EmployeeDao;
import com.p1g8.banking.dao.LogDao;
import com.p1g8.banking.dao.TransactionDao;
import com.p1g8.banking.dao.TransferDao;
import com.p1g8.banking.dao.mongo.MongoAccountNoteDao;
import com.p1g8.banking.dao.mongo.MongoLogDao;
import com.p1g8.banking.dao.postgres.JdbcAccountDao;
import com.p1g8.banking.dao.postgres.JdbcCustomerDao;
import com.p1g8.banking.dao.postgres.JdbcEmployeeDao;
import com.p1g8.banking.dao.postgres.JdbcTransactionDao;
import com.p1g8.banking.dao.postgres.JdbcTransferDao;

public class DaoFactory implements AutoCloseable {

    private final MongoConfig mongoConfig;
    private final AccountDao accountDao;
    private final CustomerDao customerDao;
    private final EmployeeDao employeeDao;
    private final TransactionDao transactionDao;
    private final TransferDao transferDao;
    private final AccountNoteDao accountNoteDao;
    private final LogDao logDao;

    public DaoFactory(Properties properties) {
        Objects.requireNonNull(properties, "properties");

        ConnectionProvider connectionProvider =
            new PostgresConnectionProvider(properties);
        mongoConfig = new MongoConfig(properties);

        accountDao = new JdbcAccountDao(connectionProvider);
        customerDao = new JdbcCustomerDao(connectionProvider);
        employeeDao = new JdbcEmployeeDao(connectionProvider);
        transactionDao = new JdbcTransactionDao(connectionProvider);
        transferDao = new JdbcTransferDao(connectionProvider);
        accountNoteDao = new MongoAccountNoteDao(mongoConfig.getDatabase());
        logDao = new MongoLogDao(mongoConfig.getDatabase());
    }

    public AccountDao getAccountDao() {
        return accountDao;
    }

    public CustomerDao getCustomerDao() {
        return customerDao;
    }

    public EmployeeDao getEmployeeDao() {
        return employeeDao;
    }

    public TransactionDao getTransactionDao() {
        return transactionDao;
    }

    public TransferDao getTransferDao() {
        return transferDao;
    }

    public AccountNoteDao getAccountNoteDao() {
        return accountNoteDao;
    }

    public LogDao getLogDao() {
        return logDao;
    }

    @Override
    public void close() {
        mongoConfig.close();
    }
}
