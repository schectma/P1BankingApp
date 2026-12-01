package com.p1g8.banking.dao.postgres;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

import com.p1g8.banking.config.ConnectionProvider;
import com.p1g8.banking.dao.CustomerDao;
import com.p1g8.banking.exception.DataAccessException;
import com.p1g8.banking.exception.DuplicateDataException;
import com.p1g8.banking.model.Customer;

public class JdbcCustomerDao implements CustomerDao {
    private final ConnectionProvider connectionProvider;
    public JdbcCustomerDao(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    @Override
    public Customer create(Customer customer) {

        String sql = """
            INSERT INTO customers
            (first_name, last_name, user_name, password_hash)
            VALUES (?, ?, ?, ?)
            RETURNING id
            """;

        try (
                Connection conn = connectionProvider.getConnection();
                PreparedStatement stmt = conn.prepareStatement(sql)
        ) {
            stmt.setString(1, customer.getFirstName());
            stmt.setString(2, customer.getLastName());
            stmt.setString(3, customer.getUsername());
            stmt.setString(4, customer.getPasswordHash());

            try (ResultSet rs = stmt.executeQuery()) {
                if (!rs.next()) {
                    throw new DataAccessException(
                            "Failed to create customer: no generated ID was returned",
                            null);
                }
                return new Customer(
                        rs.getLong("id"),
                        customer.getFirstName(),
                        customer.getLastName(),
                        customer.getUsername(),
                        customer.getPasswordHash()
                );
            }
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                throw new DuplicateDataException("Username is already registered", e);
            }
            throw new DataAccessException("Failed to create customer", e);
        }
    }

    private Customer mapRow(ResultSet rs) throws SQLException {
        return new Customer(
                rs.getLong("id"),
                rs.getString("first_name"),
                rs.getString("last_name"),
                rs.getString("user_name"),
                rs.getString("password_hash")
        );
    }

    @Override
    public Optional<Customer> findById(
            long customerId) {

        String sql = """
            SELECT *
            FROM customers
            WHERE id = ?
            """;

        try (
                Connection conn =
                        connectionProvider.getConnection();

                PreparedStatement stmt =
                        conn.prepareStatement(sql)
        ) {

            stmt.setLong(
                    1,
                    customerId);

            ResultSet rs =
                    stmt.executeQuery();

            if (!rs.next()) {
                return Optional.empty();
            }

            return Optional.of(mapRow(rs));

        } catch (SQLException e) {

            throw new DataAccessException(
                    "Failed finding customer",
                    e);
        }
    }

    @Override
    public Optional<Customer> findByUsername(String username) {

        String sql = """
            SELECT *
            FROM customers
            WHERE user_name = ?
            """;

        try (
            Connection conn = connectionProvider.getConnection();

            PreparedStatement stmt = conn.prepareStatement(sql)
        ) {

            stmt.setString(1, username);

            try (ResultSet rs = stmt.executeQuery()) {

                if (!rs.next()) {
                    return Optional.empty();
                }

                return Optional.of(mapRow(rs));
            }

        } catch (SQLException e) {

            throw new DataAccessException(
                "Failed finding customer with username: "
                    + username, e
            );
        }
    }

    @Override
    public boolean updateUsername(long customerId, String username) {
        
        String sql = """
            UPDATE customers
            SET user_name = ?
            WHERE id = ?
            """;

        try (
            Connection conn = connectionProvider.getConnection();
            PreparedStatement stmt = conn.prepareStatement(sql)
        ) {

            stmt.setString(1, username);
            stmt.setLong(2, customerId);

            return stmt.executeUpdate() == 1;

        } catch (SQLException e) {
            throw new DataAccessException(
                "Failed updating username for customer "
                        + customerId, e
            );
        }
    }

    @Override
    public boolean updatePassword(
            long customerId,
            String passwordHash) {

        String sql = """
            UPDATE customers
            SET password_hash = ?
            WHERE id = ?
            """;

        try (
            Connection conn = connectionProvider.getConnection();

            PreparedStatement stmt = conn.prepareStatement(sql)
        ) {

            stmt.setString(1, passwordHash);
            stmt.setLong(2, customerId);

            return stmt.executeUpdate() == 1;

        } catch (SQLException e) {

            throw new DataAccessException(
                "Failed updating password for customer "
                        + customerId, e
            );
        }
    }
}