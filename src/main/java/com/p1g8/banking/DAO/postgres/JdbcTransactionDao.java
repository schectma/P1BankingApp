package com.p1g8.banking.dao.postgres;

import com.p1g8.banking.config.ConnectionProvider;
import com.p1g8.banking.dao.TransactionDao;
import com.p1g8.banking.exception.DataAccessException;
import com.p1g8.banking.exception.ValidationException;
import com.p1g8.banking.model.Transaction;
import com.p1g8.banking.model.TransactionFilter;
import com.p1g8.banking.model.TransactionType;

import java.math.BigDecimal;
import java.sql.*;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class JdbcTransactionDao implements TransactionDao {

    private final ConnectionProvider connectionProvider;


    public JdbcTransactionDao(ConnectionProvider connectionProvider) {
        this.connectionProvider = connectionProvider;
    }

    // Create a new Transaction
    @Override
    public Transaction create(Transaction transaction) {
        String sql = """
                INSERT INTO transactions  (
                account_id,
                transaction_type,
                amount,
                resulting_balance,
                counterparty_account_id,
                initiated_by_employee_id
                )
                VALUES (?, ?, ?, ?, ?, ?)
                RETURNING *
                """;
        try (Connection conn = connectionProvider.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, transaction.getAccountId());
            ps.setString(2, transaction.getType().name());
            ps.setBigDecimal(3, transaction.getAmount());
            ps.setBigDecimal(4, transaction.getResultingBalance());
            ps.setObject(5, transaction.getCounterpartyAccountId(), Types.BIGINT);
            ps.setObject(6, transaction.getInitiatedByEmployeeId(), Types.BIGINT);

        try(ResultSet rs = ps.executeQuery()){
            if(rs.next()){
                return mapRow(rs);
            }
        }
        throw new DataAccessException("Failed to create transaction", null);
        } catch(SQLException e){
            throw new DataAccessException("Error Creating transaction", e);
        }
    }

    //Let's find transaction by ID
    @Override
    public Optional<Transaction> findById(long transactionId) {

       String sql = """
               SELECT * FROM transactions WHERE id = ?
               """;
       try(Connection conn = connectionProvider.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql)){

           ps.setLong(1, transactionId);

           try(ResultSet rs = ps.executeQuery()){
               if(rs.next()){
                   return Optional.of(mapRow(rs));
               }
               return Optional.empty();
           }
       } catch(SQLException e){
           throw new DataAccessException("Error finding transaction by Id", e);
       }
    }

    //Find all transactions by account ID
    @Override
    public List<Transaction> findByAccountId(long accountId) {
        String sql = """
                SELECT * FROM transactions WHERE account_id = ?
                ORDER BY created_at DESC, id DESC
                """;
        List<Transaction> transactions = new ArrayList<>();
        try(Connection conn = connectionProvider.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql)){

            ps.setLong(1, accountId);

            try(ResultSet rs = ps.executeQuery()){
                while(rs.next()){
                    transactions.add(mapRow(rs));
                }
            }
            return transactions;
        } catch (SQLException e){
            throw new DataAccessException("Error finding transactions by account ID", e);
        }
    }
    // find transactions by account Id and data range.
    @Override
    public List<Transaction> findByAccountIdAndDateRange(long accountId, Instant start, Instant end) {
        if(start == null || end == null || start.isAfter(end)){
            throw new IllegalArgumentException("Invalid data range");
        }
        String sql = """
                SELECT * FROM transactions WHERE account_id =?
                AND created_at >= ?
                AND created_at <= ?
                ORDER BY created_at DESC, id DESC
                """;
        List<Transaction> transactions = new ArrayList<>();
        try(Connection conn = connectionProvider.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql)){

            ps.setLong(1, accountId);
            ps.setObject(2, start.atOffset(ZoneOffset.UTC));
            ps.setObject(3, end.atOffset(ZoneOffset.UTC));

            try(ResultSet rs = ps.executeQuery()){
                while(rs.next()){
                    transactions.add(mapRow(rs));
                }
            }
            return transactions;
        } catch (SQLException e){
            throw new DataAccessException("Error finding transactions by date range ", e);
        }
    }
// Let's find transactions by account ID and type
    @Override
    public List<Transaction> findByAccountIdAndType(long accountId, TransactionType type) {
        if(type == null){
            throw new IllegalArgumentException("Transaction type can not be null");
        }
        String sql = """
                SELECT * FROM transactions where account_id = ? AND transaction_type = ?
                ORDER BY created_at DESC, id DESC
                """;

        List<Transaction> transactions = new ArrayList<>();
        try(Connection conn = connectionProvider.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql)){

            ps.setLong(1, accountId);
            ps.setString(2, type.name());

            try(ResultSet rs = ps.executeQuery()){
                while (rs.next()){
                    transactions.add(mapRow(rs));
                }
            }
            return transactions;
        } catch (SQLException e){
            throw new DataAccessException("Error finding transactions by type", e);
        }
    }
    // Deposit money into the account
    @Override
    public void deposit(long customerId, long accountId, BigDecimal amount) {
        //Increase the account balance, Returning -> Retrieves the updated balance
        String updateSql = """
                UPDATE bank_accounts
                SET balance = balance + ?
                WHERE id = ? AND customer_id = ? AND Status = 'ACTIVE'
                Returning balance
                """;
        //Records the deposit in the transactions table
        String insertSql = """
                INSERT INTO transactions(
                account_id,
                transaction_type,
                amount,
                resulting_balance)
                VALUES (?, ?, ?, ?)
                """;
        try(Connection conn = connectionProvider.getConnection()){
            conn.setAutoCommit(false); //Groups both database operations

            try(PreparedStatement updatePs = conn.prepareStatement(updateSql);
                PreparedStatement insertPs = conn.prepareStatement(insertSql)){

                updatePs.setBigDecimal(1, amount);
                updatePs.setLong(2, accountId);
                updatePs.setLong(3, customerId);

                BigDecimal newBalance;
                try(ResultSet rs = updatePs.executeQuery()){
                    if(!rs.next()){
                        throw new ValidationException("Unable to deposit into this account. ");
                    }
                    newBalance = rs.getBigDecimal("balance");
                }
                insertPs.setLong(1, accountId);
                insertPs.setString(2, TransactionType.DEPOSIT.name());
                insertPs.setBigDecimal(3, amount);
                insertPs.setBigDecimal(4, newBalance);
                insertPs.executeUpdate();
                conn.commit();  //saves both operations

                } catch(SQLException | RuntimeException e){
                conn.rollback(); //reverses changes if either operation fails
                throw e;
            }
            } catch(SQLException e){
            throw new DataAccessException("Error while depositing money", e);
        }
    }

    // Withdraw money from the account
    @Override
    public void withdraw(long customerId, long accountId, BigDecimal amount) {
        String updateSql = """
                UPDATE bank_accounts
                SET balance = balance - ?
                WHERE id = ? AND customer_id = ? AND status = 'ACTIVE'
                  AND balance >= ?
                RETURNING balance
                """;
        String insertSql = """
                INSERT INTO transactions(
                account_id,
                transaction_type,
                amount,
                resulting_balance)
                VALUES (?, ?, ?, ?)
                """;
        try (Connection conn = connectionProvider.getConnection()) {
            conn.setAutoCommit(false);

            try (PreparedStatement updatePs = conn.prepareStatement(updateSql);
                 PreparedStatement insertPs = conn.prepareStatement(insertSql)) {

                updatePs.setBigDecimal(1, amount);
                updatePs.setLong(2, accountId);
                updatePs.setLong(3, customerId);
                updatePs.setBigDecimal(4, amount);

                BigDecimal newBalance;
                try (ResultSet rs = updatePs.executeQuery()) {
                    if (!rs.next()) {
                        throw new ValidationException(
                                "Unable to withdraw from this account.");
                    }
                    newBalance = rs.getBigDecimal("balance");
                }

                insertPs.setLong(1, accountId);
                insertPs.setString(2, TransactionType.WITHDRAWAL.name());
                insertPs.setBigDecimal(3, amount);
                insertPs.setBigDecimal(4, newBalance);
                insertPs.executeUpdate();
                conn.commit();
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Error while withdrawing money", e);
        }
    }

    //To transfer money
    @Override
    public void transfer(long customerId, long sourceAccountId, long destinationAccountId, BigDecimal amount) {
    String withdrawSql = """
            UPDATE bank_accounts
            SET balance = balance - ?
            WHERE id = ? AND customer_id = ? AND status = 'ACTIVE' AND balance >= ?
            RETURNING balance
            """;
    // Destination may belong to another customer (US-14), so no customer_id check here
    String depositSql = """
            UPDATE bank_accounts
            SET balance = balance + ?
            WHERE id = ? AND status = 'ACTIVE'
            RETURNING balance
            """;
    String insertSql = """
            INSERT INTO transactions(
            account_id,
            transaction_type,
            amount,
            resulting_balance,
            counterparty_account_id)
            VALUES(?, ?, ?, ?, ?)
            """;
    if(sourceAccountId == destinationAccountId){
        throw new ValidationException("Can not transfer to the same account");
    }
    if(amount == null || amount.compareTo(BigDecimal.ZERO) <= 0){
        throw new ValidationException("Transfer amount must be positive.");
    }

    try(Connection conn = connectionProvider.getConnection()){
        conn.setAutoCommit(false);

        try(PreparedStatement withdrawPs = conn.prepareStatement(withdrawSql);
            PreparedStatement depositPs = conn.prepareStatement(depositSql);
            PreparedStatement insertPs = conn.prepareStatement(insertSql)){

            //First of all withdraw from source account
            withdrawPs.setBigDecimal(1, amount);
            withdrawPs.setLong(2, sourceAccountId);
            withdrawPs.setLong(3, customerId);
            withdrawPs.setBigDecimal(4, amount);

            BigDecimal sourceBalance;

            try(ResultSet rs = withdrawPs.executeQuery()){
                if(!rs.next()){
                    throw new ValidationException("Unable to withdraw from source account");
                }
                sourceBalance =rs.getBigDecimal("balance");
            }

            //Deposit into the destination account
            depositPs.setBigDecimal(1, amount);
            depositPs.setLong(2, destinationAccountId);

            BigDecimal destinationBalance;
            try(ResultSet rs = depositPs.executeQuery()){
                if(!rs.next()){
                    throw new ValidationException("Unable to deposit into destination account");
                }
                destinationBalance = rs.getBigDecimal("balance");
            }

            //Let's record TRANSFER_OUT
            insertPs.setLong(1, sourceAccountId);
            insertPs.setString(2, TransactionType.TRANSFER_OUT.name());
            insertPs.setBigDecimal(3, amount);
            insertPs.setBigDecimal(4, sourceBalance);
            insertPs.setLong(5, destinationAccountId);

            insertPs.executeUpdate();

            //Let's record TRANSFER_IN
            insertPs.setLong(1, destinationAccountId);
            insertPs.setString(2, TransactionType.TRANSFER_IN.name());
            insertPs.setBigDecimal(3, amount);
            insertPs.setBigDecimal(4, destinationBalance);
            insertPs.setLong(5, sourceAccountId);

            insertPs.executeUpdate();

            conn.commit();
        } catch (SQLException | RuntimeException e){
            conn.rollback();
            throw e;
        }
    } catch (SQLException e){
        throw new DataAccessException("Error transferring money. ", e);
    }
    }

    //Helper Method: Map Resultset to transaction object
    private Transaction mapRow(ResultSet rs) throws SQLException{
        return new Transaction(rs.getLong("id"),
                rs.getLong("account_id"),
                rs.getObject("counterparty_account_id", Long.class),
                TransactionType.valueOf(rs.getString("transaction_type")),
                rs.getBigDecimal("amount"),
                rs.getBigDecimal("resulting_balance"),
                rs.getObject("initiated_by_employee_id", Long.class),
                rs.getObject("created_at", OffsetDateTime.class).toInstant()
        );
    }


    public List<Transaction> findByFilter(TransactionFilter filter) {
        if (filter == null) {
            throw new IllegalArgumentException("filter cannot be null");
        }

        StringBuilder sql = new StringBuilder("""
            SELECT *
            FROM transactions
            WHERE account_id = ?
            """);
        if (filter.getType() != null) {
            sql.append("AND transaction_type = ?\n");
        }
        if (filter.getFrom() != null) {
            sql.append("AND created_at >= ? AND created_at < ?\n");
        }
        sql.append("""
            ORDER BY created_at DESC, id DESC
            """);

        List<Transaction> transactions = new ArrayList<>();

        try (Connection conn = connectionProvider.getConnection();
            PreparedStatement ps = conn.prepareStatement(sql.toString())) {

            int parameterIndex = 1;
            ps.setLong(parameterIndex++, filter.getAccountId());
            if (filter.getType() != null) {
                ps.setString(parameterIndex++, filter.getType().name());
            }
            if (filter.getFrom() != null) {
                ps.setObject(parameterIndex++,
                        filter.getFrom().atOffset(ZoneOffset.UTC));
                ps.setObject(parameterIndex++,
                        filter.getToExclusive().atOffset(ZoneOffset.UTC));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    transactions.add(mapRow(rs));
                }
            }

            return transactions;
        } catch (SQLException e) {
            throw new DataAccessException(
                    "Error finding transactions by filter",
                    e);
        }
    }


}
