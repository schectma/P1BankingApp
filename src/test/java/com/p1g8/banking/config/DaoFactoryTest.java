package com.p1g8.banking.config;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import java.util.Properties;

import org.junit.jupiter.api.Test;

import com.p1g8.banking.dao.mongo.MongoAccountNoteDao;
import com.p1g8.banking.dao.mongo.MongoLogDao;
import com.p1g8.banking.dao.postgres.JdbcAccountDao;
import com.p1g8.banking.dao.postgres.JdbcCustomerDao;
import com.p1g8.banking.dao.postgres.JdbcEmployeeDao;
import com.p1g8.banking.dao.postgres.JdbcTransactionDao;
import com.p1g8.banking.dao.postgres.JdbcTransferDao;

class DaoFactoryTest {

    @Test
    void createsAllDatabaseDaosFromConfiguration() {
        try (DaoFactory factory = new DaoFactory(validProperties())) {
            assertInstanceOf(JdbcAccountDao.class, factory.getAccountDao());
            assertInstanceOf(JdbcCustomerDao.class, factory.getCustomerDao());
            assertInstanceOf(JdbcEmployeeDao.class, factory.getEmployeeDao());
            assertInstanceOf(JdbcTransactionDao.class, factory.getTransactionDao());
            assertInstanceOf(JdbcTransferDao.class, factory.getTransferDao());
            assertInstanceOf(MongoAccountNoteDao.class, factory.getAccountNoteDao());
            assertInstanceOf(MongoLogDao.class, factory.getLogDao());
        }
    }

    private Properties validProperties() {
        Properties properties = new Properties();
        properties.setProperty("db.url", "jdbc:postgresql://localhost:5432/banking_app");
        properties.setProperty("db.username", "test-user");
        properties.setProperty("db.password", "test-password");
        properties.setProperty("mongo.connection.uri", "mongodb://localhost:27017");
        properties.setProperty("mongo.database.name", "banking_app_test");
        return properties;
    }
}
