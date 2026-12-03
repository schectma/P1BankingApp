# Purpose

# Features
## Customer
## Employee

# Architecture
# Architecture

The application follows a layered architecture that separates user interaction, business logic, data access, and database configuration. This design promotes maintainability, modularity, testability, and separation of concerns.

## Application Layers

| Layer | Package | Responsibility |
|---|---|---|
| Presentation | `ui` | Handles console menus, user input, navigation, and output. |
| Service | `service` | Implements banking operations, business rules, validation, and authorization. |
| Data Access | `dao` | Defines interfaces for database operations. |
| PostgreSQL Persistence | `dao.postgres` | Implements relational database operations using JDBC. |
| MongoDB Persistence | `dao.mongo` | Manages account notes and activity logs using the MongoDB Java Driver. |
| Model | `model` | Represents domain entities, enums, and filter objects. |
| Configuration | `config` | Manages application properties, database connections, and DAO creation. |
| Security | `security` | Handles password hashing. |
| Exception | `exception` | Provides custom exceptions for banking, validation, authentication, and database failures. |

## Application Entry Point

`App.java` serves as the application entry point and coordinates the initialization of application components.

## Design Principles

- **Separation of concerns:** Each layer has a distinct responsibility.
- **DAO pattern:** Database operations are separated from business logic through DAO interfaces.
- **Dependency injection:** Service classes receive their required dependencies through constructors.
- **Abstraction:** Service classes depend on DAO interfaces rather than concrete database implementations.
- **Encapsulation:** Domain models represent banking entities and their associated data.
- **Exception handling:** Custom exceptions provide consistent handling of business and persistence failures.
- **Polyglot persistence:** PostgreSQL stores core banking data, while MongoDB stores account notes and employee activity logs.

## Application Flow

```mermaid
flowchart TD
    A[App.java] --> B[Presentation Layer]
    B --> C[Service Layer]
    C --> D[DAO Interfaces]
    D --> E[JDBC DAO Implementations]
    D --> F[MongoDB DAO Implementations]
    E --> G[(PostgreSQL)]
    F --> H[(MongoDB)]
```

A typical banking operation begins in the console interface, passes through the service layer for validation and business logic, and reaches the appropriate DAO implementation for database persistence. The result is returned to the presentation layer and displayed to the user.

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