package com.p1g8.banking.dao.postgres;

import com.p1g8.banking.config.ConnectionProvider;
import com.p1g8.banking.exception.DataAccessException;
import com.p1g8.banking.exception.DuplicateDataException;
import com.p1g8.banking.model.Customer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.anyString;

class JdbcCustomerDaoExceptionTest {

    private ConnectionProvider connectionProvider;
    private Connection connection;
    private PreparedStatement statement;
    private JdbcCustomerDao dao;
    private Customer customer;

    @BeforeEach
    void setUp() throws SQLException {
        connectionProvider = mock(ConnectionProvider.class);
        connection = mock(Connection.class);
        statement = mock(PreparedStatement.class);

        when(connectionProvider.getConnection())
                .thenReturn(connection);

        when(connection.prepareStatement(anyString()))
                .thenReturn(statement);

        dao = new JdbcCustomerDao(connectionProvider);

        customer = new Customer(
                0,
                "John",
                "Smith",
                "johnsmith",
                "passwordHash"
        );
    }

    @Test
    void createPreservesSQLExceptionCause() throws SQLException {
        SQLException sqlException =
                new SQLException("Database failure", "08006");

        when(statement.executeQuery())
                .thenThrow(sqlException);

        DataAccessException thrown = assertThrows(
                DataAccessException.class,
                () -> dao.create(customer)
        );

        assertSame(sqlException, thrown.getCause());
        assertEquals("Failed to create customer",
                thrown.getMessage());
    }

    @Test
    void createPreservesDuplicateSQLExceptionCause()
            throws SQLException {

        SQLException sqlException =
                new SQLException("Unique constraint violation", "23505");

        when(statement.executeQuery())
                .thenThrow(sqlException);

        DuplicateDataException thrown = assertThrows(
                DuplicateDataException.class,
                () -> dao.create(customer)
        );

        assertSame(sqlException, thrown.getCause());
        assertEquals("Username is already registered",
                thrown.getMessage());
    }

    @Test
    void findByIdPreservesSQLExceptionCause()
            throws SQLException {

        SQLException sqlException =
                new SQLException("Query failed");

        when(statement.executeQuery())
                .thenThrow(sqlException);

        DataAccessException thrown = assertThrows(
                DataAccessException.class,
                () -> dao.findById(1L)
        );

        assertSame(sqlException, thrown.getCause());
    }

    @Test
    void findByUsernamePreservesSQLExceptionCause()
            throws SQLException {

        SQLException sqlException =
                new SQLException("Query failed");

        when(statement.executeQuery())
                .thenThrow(sqlException);

        DataAccessException thrown = assertThrows(
                DataAccessException.class,
                () -> dao.findByUsername("johnsmith")
        );

        assertSame(sqlException, thrown.getCause());
    }

    @Test
    void searchByNamePreservesSQLExceptionCause()
            throws SQLException {

        SQLException sqlException =
                new SQLException("Search failed");

        when(statement.executeQuery())
                .thenThrow(sqlException);

        DataAccessException thrown = assertThrows(
                DataAccessException.class,
                () -> dao.searchByName("John")
        );

        assertSame(sqlException, thrown.getCause());
    }

    @Test
    void updateUsernamePreservesSQLExceptionCause()
            throws SQLException {

        SQLException sqlException =
                new SQLException("Update failed");

        when(statement.executeUpdate())
                .thenThrow(sqlException);

        DataAccessException thrown = assertThrows(
                DataAccessException.class,
                () -> dao.updateUsername(1L, "newusername")
        );

        assertSame(sqlException, thrown.getCause());
    }

    @Test
    void updatePasswordPreservesSQLExceptionCause()
            throws SQLException {

        SQLException sqlException =
                new SQLException("Update failed");

        when(statement.executeUpdate())
                .thenThrow(sqlException);

        DataAccessException thrown = assertThrows(
                DataAccessException.class,
                () -> dao.updatePassword(1L, "newPasswordHash")
        );

        assertSame(sqlException, thrown.getCause());
    }

    @Test
    void connectionFailurePreservesSQLExceptionCause()
            throws SQLException {

        SQLException sqlException =
                new SQLException("Connection unavailable", "08001");

        when(connectionProvider.getConnection())
                .thenThrow(sqlException);

        DataAccessException thrown = assertThrows(
                DataAccessException.class,
                () -> dao.findById(1L)
        );

        assertSame(sqlException, thrown.getCause());

        verifyNoInteractions(connection, statement);
    }
}