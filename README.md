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

## MongoDB Tests

The Mongo DAO tests use mocked driver objects and do not require a running
MongoDB instance. To run the live Atlas connection smoke test, provide valid
MongoDB settings and run
`mvn -Dmongo.integration=true -Dtest=MongoConnectionTest test`.

# Note Tags
## Format Rules
Per `TagNormalizer.java`:
```
static String normalize(String tag) {
    if (tag == null) {
        return null;
    }
    String normalized = tag.trim().toLowerCase()
            .replaceAll("[\s_-]+", "-")
            .replaceAll("^-+|-+$", "");
    return normalized.isEmpty() ? null : normalized;
}
```
All chars converted to lowercase; spaces and underscores converted to hyphens; and hyphens at the beginning or end are eliminated. 

## Suggested Tags
```
[general, wire-transfer, suspicious-activity, customer-contact]
```

# Datatypes in Storage

# Cross-Database References & Consistency

# Configuration Process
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

# Employee Account Creation
From project root, run:
```
mvn compile
jshell --class-path target/classes
new com.p1g8.banking.security.PasswordHasher().hash("<chosen_password>") // Outputs <HASHED_PASSWORD>
new com.p1g8.banking.security.PasswordHasher().verify("<chosen_password>", "<HASHED_PASSWORD>") // Outputs true (if valid) or false
```

Access your PostgreSQL database:
```
psql -U <username> -d <database>
```

Within PSQL, execute the following command:
```
INSERT INTO employees (
    first_name,
    last_name,
    user_name,
    password_hash
)
VALUES
('<First Name>', '<Last Name>', '<Username>', '<HASHED_PASSWORD>');
```

Exit to shell with `\quit`.

# Setup & Run
From project root, run:
```
mvn -q clean compile exec:java;
```

# Testing
From project root, run:
```
mvn -q clean test;
```

# DAO Implementation

# Known Limitations

# Misc.