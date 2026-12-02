# Purpose

# Features
## Customer
## Employee

# Architecture

# Database Design
PostgreSQL is the system of record for balances and money movement. MongoDB notes and activity logs are not part of the PostgreSQL transaction: write them only after the transfer commits. A MongoDB failure must not undo or misrepresent the completed transfer; report the secondary failure clearly so it can be handled separately.
## PostgreSQL
### ERD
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

# Configuration and DAO Wiring

Copy `src/main/resources/application.properties.example` to
`src/main/resources/application.properties` and set the PostgreSQL URL,
username, and password, plus the MongoDB connection URI and database name.
The real `application.properties` file is excluded from Git.

Load the settings with `PropertiesLoader.load()` and pass them to
`DaoFactory`. The factory provides the PostgreSQL and MongoDB DAO interfaces
for application services. Close the factory when the application exits; it
closes the MongoDB client. PostgreSQL connections are opened and closed by
individual DAO operations.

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