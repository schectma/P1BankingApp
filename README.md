# Purpose

# Features
## Customer
## Employee

# Architecture

# Database Design
PostgreSQL is the system of record for balances and money movement. MongoDB notes and activity logs are not part of the PostgreSQL transaction: write them only after the transfer commits. A MongoDB failure must not undo or misrepresent the completed transfer; report the secondary failure clearly so it can be handled separately.
## PostgreSQL
PostgreSQL serves as the primary system of record for customer information, employee information, bank accounts, balances, and financial transactions. The relational schema is defined in `src/main/resources/db/schema.sql`.

## Database Tables
| Table | Purpose |
|---|---|
| `customers` | Stores customer profiles and authentication credentials. |
| `employees` | Stores employee profiles and authentication credentials. |
| `bank_accounts` | Stores customer accounts, balances, account types, and account statuses. |
| `transactions` | Records financial movements and resulting account balances. |

### ERD
```mermaid
erDiagram
    CUSTOMERS ||--o{ BANK_ACCOUNTS : owns
    EMPLOYEES o|--o{ BANK_ACCOUNTS : changes_status
    BANK_ACCOUNTS ||--o{ TRANSACTIONS : records
    BANK_ACCOUNTS o|--o{ TRANSACTIONS : counterparty
    EMPLOYEES o|--o{ TRANSACTIONS : initiates

    CUSTOMERS {
        BIGSERIAL id PK
        VARCHAR first_name
        VARCHAR last_name
        VARCHAR user_name UK
        VARCHAR password_hash
        TIMESTAMPTZ created_at
    }

    EMPLOYEES {
        BIGSERIAL id PK
        VARCHAR first_name
        VARCHAR last_name
        VARCHAR user_name UK
        VARCHAR password_hash
        TIMESTAMPTZ created_at
    }

    BANK_ACCOUNTS {
        BIGSERIAL id PK
        BIGINT customer_id FK
        VARCHAR account_number UK
        VARCHAR account_type
        NUMERIC balance
        VARCHAR status
        TIMESTAMPTZ created_at
        BIGINT status_changed_by_employee_id FK
        TIMESTAMPTZ status_changed_at
    }

    TRANSACTIONS {
        BIGSERIAL id PK
        BIGINT account_id FK
        VARCHAR transaction_type
        NUMERIC amount
        NUMERIC resulting_balance
        BIGINT counterparty_account_id FK
        BIGINT initiated_by_employee_id FK
        TIMESTAMPTZ created_at
    }
```
## Table Relationships
- A customer can own multiple bank accounts, but each bank account belongs to exactly one customer.
- A bank account can have multiple transaction records.
- A transaction may reference a counterparty account.
- An employee may be associated with multiple account status changes.
- Wire transfer transaction records must reference the employee who initiated the transfer.

## Data Integrity and Constraints
- All tables use auto-generated `BIGSERIAL` primary keys.
- Foreign keys enforce referential integrity between related tables.
- Customer usernames, employee usernames, and bank account numbers are unique within their respective tables.
- Account types are restricted to `CHECKING` and `SAVINGS`.
- Account statuses are restricted to `ACTIVE`, `FROZEN`, and `CLOSED`.
- New accounts default to an `ACTIVE` status and a zero balance.
- Account balances and resulting transaction balances cannot be negative.
- Transaction amounts must be greater than zero.
- A transaction cannot reference its own account as the counterparty account.
- Employee references are required for wire transfers and prohibited for other transaction types.
- Transaction types are restricted to `DEPOSIT`, `WITHDRAWAL`, `TRANSFER_OUT`, `TRANSFER_IN`, `WIRE_OUT`, and `WIRE_IN`.

## Financial Precision and Timestamps
Financial values use `NUMERIC(19, 2)` to maintain exact decimal precision and avoid floating-point rounding errors.

Creation timestamps use `TIMESTAMPTZ` with `CURRENT_TIMESTAMP` as the default value. Account status changes also support an optional timestamp and employee reference for auditing purposes.

## Indexes
| Index | Columns | Purpose |
|---|---|---|
| `idx_accounts_customer` | `customer_id` | Supports customer account retrieval. |
| `idx_customers_name` | `first_name`, `last_name` | Supports customer lookup by name. |
| `idx_transactions_account` | `account_id`, `created_at DESC`, `id DESC` | Supports ordered transaction history retrieval. |

Primary key and unique constraints also create supporting indexes automatically in PostgreSQL.

### Transfers
Transfers are atomic within PostgreSQL. The service calls a transfer-specific DAO operation through its interface; the JDBC implementation owns one connection for the complete operation. It disables auto-commit, locks both accounts in a consistent order, validates the locked account state and available funds, updates both balances, and records the `TRANSFER_OUT` and `TRANSFER_IN` rows before committing. Any failure before commit rolls back the whole operation. Do not implement a transfer by composing the existing standalone account DAO calls, since each obtains its own connection.

## MongoDB
### Config
Atlas cluster with single database and two collections: `account_notes` and `activity_logs`.

#### `account_notes`
```
{
  "_id": ObjectId,

  "accountId": 1001,

  "employeeId": 42,

  "text": "Customer requested same-day transfer.",

  "createdAt": ISODate("2026-11-23T15:20:00Z"),

  "transactionId": 812,

  "tags": [
    "verified",
    "high-value"
  ]
}
```
#### `activity_logs`
```
{
  "_id": ObjectId("..."),

  "employeeId": 42,

  "actionType": "FREEZE_ACCOUNT",

  "accountId": 1001,

  "customerId": 300,

  "timestamp": ISODate("2026-11-23T15:22:14Z"),

  "details": "Account frozen pending fraud investigation."
}
```

### Row Mapping Convention
Each DAO implementation owns its own mapper. E.g.
```java
private Customer mapRow(ResultSet rs) throws SQLException {
  return new Customer(
    rs.getLong("customer_id"),
    rs.getString("username"),
    rs.getString("password_hash")
  );
}
```

### Data Access Conventions
#### Exceptions
MongoDB driver exceptions are caught and wrapped in
DataAccessException.
## Mapping
Java Model ↔ Mongo Document

toDocument()
    converts model objects into BSON Documents

fromDocument()
    converts BSON Documents into model objects

Instant is stored as java.util.Date
when persisted to MongoDB.

## Object ID
{
    "_id": ObjectId(...)
}
Automatically generated server-side by MongoDB. Not strictly needed for any program operations.

### Indexes
account_notes
- accountId
- accountId + createdAt
- tags (multikey index)
![alt text](image-1.png)
activity_logs
- employeeId
- createdAt
![alt text](image.png)

# Configuration
## Environment
- Java 17+
- Maven 4.0.0+
- PostgreSQL
- MongoDB Atlas (account)
- `src/main/resources/application.properties` (**ensure this is untracked via** `.gitignore`)

## Databases
### PostgreSQL
- Install PSQL and create a named local database.
- Populate `application.properties` with that database's credentials as shown in `src/main/resources/application.properties.example`:
```
db.url=jdbc:postgresql://localhost:5432/banking_app
db.username=YOUR_POSTGRES_USERNAME
db.password=YOUR_POSTGRES_PASSWORD
```

### MongoDB
- Register for a MongoDB Atlas account, create a cluster, then create a named database within that cluster.
- Populate `application.properties` with the database information as shown in `src/main/resources/application.properties.example`:
```
mongo.connection.uri=mongodb://localhost:27017
mongo.database.name=banking_app
```

## MongoDB Tests

The Mongo DAO tests use mocked driver objects and do not require a running
MongoDB instance. To run the live Atlas connection smoke test, provide valid
MongoDB settings and run
`mvn -Dmongo.integration=true -Dtest=MongoConnectionTest test`.

# Note Tags
## Format Rules
## Suggested Tags

# Datatypes in Storage

# Cross-Database References & Consistency

# Configuration Process

# Employee Account Creation

# Setup & Run

# Testing

# DAO Implementation

# Known Limitations

# Misc.