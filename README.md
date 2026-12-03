<<<<<<< HEAD
# Technologies Used

## Core Technologies
| Technology | Version | Purpose |
|---|---|---|
| Java | 17+ | Application development and business logic |
| PostgreSQL | - | Relational database for banking records and financial transactions |
| MongoDB | - | NoSQL database for account notes and activity logs |
| JDBC | - | Relational database connectivity and SQL operations |
| PostgreSQL JDBC Driver | 42.7.8 | PostgreSQL connectivity |
| MongoDB Sync Driver | 5.6.0 | MongoDB connectivity and document operations |
| Apache Maven | - | Dependency management and build automation |

## Testing Technologies
| Technology | Version | Purpose |
|---|---|---|
| JUnit Jupiter | 5.13.4 | Unit and integration testing |
| Mockito | 4.11.0 | Mocking dependencies for isolated testing |
| Maven Surefire Plugin | 3.3.0 | Automated test execution |

## Development Tools
- Git
- GitHub
- GitHub Projects
- GitHub Actions


## Customer
- Registration and Authentication: Register a new customer account and securely log in using a username and password.
- Account Management: Open checking and savings accounts, view existing accounts, and close eligible accounts.
- Balance Inquiry: View current account balances and account statuses.
- Deposits and Withdrawals: Deposit and withdraw funds with amount, balance, and account status validation.
- Fund Transfers: Transfer funds between eligible accounts using atomic PostgreSQL transactions.
- Transaction History: View and filter account transaction records.
- Profile Management: Update username and password.
- Logout: End the authenticated customer session.

## Employee
- Employee Authentication: Securely log in using employee credentials.
- Customer Search: Search for registered customers by name.
- Account Inquiry: View customer accounts, balances, and account statuses.
- Transaction History: Review customer account transaction records.
- Wire Transfers: Perform wire transfers between eligible accounts with a required note.
- Account Freezing and Unfreezing: Restrict or restore account access, including documentation of review outcomes.
- Account Notes: Create, retrieve, search, and filter account-related notes.
- Suspicious Activity: Flag and review suspicious account activity.
- Activity Logs: View and filter recorded employee activities.
- Logout: End the authenticated employee session.

## Reliability and Security
- Password hashing and secure authentication.
- Account ownership and authorization validation.
- Transaction amount, balance, and account status validation.
- Atomic financial transactions with rollback support.
- Independent persistence of MongoDB notes and activity logs.
- Clear reporting of operation failures and secondary database failures.
- Automated unit and integration tests.
=======
# Purpose
This program is intended to simulate the basic operations of a simple banking system from the perspective of its customers and employees. It serves as an exercise in basic Java (primarily backend) software development for its creators.
>>>>>>> 3ac77ea (brief purpose)

# Features
## Customer
## Employee

# Architecture

## System Layers

Layered architecture with clear separation of concerns:

```mermaid
graph LR

    subgraph Presentation["Presentation Layer"]
        UI["Console UI Layer"]
    end

    subgraph ServiceLayer["Service Layer"]
        Service["Business Services"]
    end

    subgraph ModelLayer["Model Layer"]
        Model["Customer<br/>Employee<br/>BankAccount<br/>Transaction<br/>AccountNote"]
    end

    subgraph DataLayer["Data Access Layer"]
        DAO["DAO Interfaces &<br/>Implementations"]
    end

    subgraph ConfigLayer["Configuration Layer"]
        Config["DaoFactory<br/>ConnectionProvider<br/>MongoConfig<br/>PropertiesLoader"]
    end

    PG[("PostgreSQL")]
    Mongo[("MongoDB")]

    UI --> Service

    Service --> Model
    Service --> DAO

    DAO --> Model

    Service --> Config
    Config --> DAO

    DAO --> PG
    DAO --> Mongo

    style UI fill:#1E3A8A,stroke:#93C5FD,color:#FFFFFF
    style Service fill:#0F766E,stroke:#99F6E4,color:#FFFFFF
    style Model fill:#B45309,stroke:#FBBF24,color:#FFFFFF
    style DAO fill:#6D28D9,stroke:#C4B5FD,color:#FFFFFF
    style Config fill:#374151,stroke:#D1D5DB,color:#FFFFFF
    style PG fill:#9A3412,stroke:#FDBA74,color:#FFFFFF
    style Mongo fill:#166534,stroke:#86EFAC,color:#FFFFFF
```

## Exception Hierarchy
Type-safe error handling for banking operations:
```mermaid
graph TB

    Root["BankingException<br/>(base)"]

    Data["DataAccessException<br/>DAO layer failures<br/>wraps DB/driver exceptions"]

    Post["PostTransactionException<br/>extends DataAccessException<br/>Secondary writes failed<br/>after primary commit"]

    Auth["AuthenticationException<br/>Invalid credentials"]

    Authz["UnauthorizedAccessException<br/>Customer/employee role<br/>mismatch"]

    Validation["ValidationException<br/>Invalid amount, status,<br/>input format"]

    Invalid["InvalidAccountStatusException<br/>extends ValidationException<br/>Account frozen, closed,<br/>not active"]

    Business["InsufficientFundsException<br/>extends ValidationException<br/>Not enough balance"]

    Root --> Data
    Root --> Auth
    Root --> Authz
    Root --> Validation
    Root --> Invalid
    Root --> Business

    Data --> Post

    style Root fill:#374151,stroke:#D1D5DB,color:#FFFFFF

    style Data fill:#991B1B,stroke:#FCA5A5,color:#FFFFFF
    style Post fill:#7F1D1D,stroke:#FECACA,color:#FFFFFF

    style Auth fill:#92400E,stroke:#FCD34D,color:#FFFFFF
    style Authz fill:#92400E,stroke:#FCD34D,color:#FFFFFF

    style Validation fill:#1D4ED8,stroke:#93C5FD,color:#FFFFFF
    style Invalid fill:#1E40AF,stroke:#BFDBFE,color:#FFFFFF
    style Business fill:#1E40AF,stroke:#BFDBFE,color:#FFFFFF
```

# Database Design
PostgreSQL is the system of record for balances and money movement. MongoDB notes and activity logs are not part of the PostgreSQL transaction: write them only after the transfer commits. A MongoDB failure must not undo or misrepresent the completed transfer; report the secondary failure clearly so it can be handled separately.
## PostgreSQL
PostgreSQL serves as the primary system of record for customer information, employee information, bank accounts, balances, and financial transactions. The relational schema is defined in `src/main/resources/db/schema.sql`.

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
Generally, any data that can be considered foundational for banking operations is necessarily stored in an RDBMS. Such data is inherently strictly structured and is critical enough that anything operating on it must be equally structured.
Anything secondary or ancillary to that foundational data can be stored in a more flexible system. Given the potentially higher volume and velocity of notes and tags, a NoSQL system dependent on more fluidly-defined documents was chosen.
| Entity / Data Type | Database | Characteristics | Rationale |
|----------|----------|----------|----------|
| Customers | PostgreSQL | Structured, relational | Customer records have predictable fields and relationships to accounts. |
| Accounts | PostgreSQL | Structured, relational | Foreign-key relationships and account lifecycle management benefit from relational constraints. |
| Transactions | PostgreSQL | Transactional, high-consistency | ACID transactions prevent partial completion of financial operations. |
| Employee Notes | MongoDB | Semi-structured documents | Notes contain flexible content and metadata that may evolve over time. |
| Note Tags | MongoDB | Array-based document data | Tags fit naturally within note documents and support flexible categorization. |

# Cross-Database References & Consistency
Achieved through a PostgreSQL-first pattern that ensures financial operations are atomic and durable before attempting to persist secondary metadata in MongoDB.

## Reference Pattern

MongoDB documents reference PostgreSQL entities using the `accountId` field:

```mermaid
graph LR
    PG["PostgreSQL<br/>(System of Record)"]
    PG_Account["bank_accounts<br/>id: 1001<br/>customer_id: 42<br/>balance: 5000.00"]
    
    Mongo["MongoDB<br/>(Secondary Data)"]
    Note["account_notes<br/>accountId: 1001<br/>employeeId: 7<br/>text: '...'<br/>tags: [...]"]
    Log["activity_logs<br/>accountId: 1001<br/>employeeId: 7<br/>actionType: TRANSFER"]
    
    PG --> PG_Account
    Mongo --> Note
    Mongo --> Log
    
    Note -.->|references| PG_Account
    Log -.->|references| PG_Account
```
The relationship is unidirectional: PostgreSQL is authoritative, MongoDB documents only reference PostgreSQL IDs. This prevents circular dependencies and simplifies consistency management.

## Strict Execution Order
```mermaid
flowchart LR

    A["PostgreSQL Transaction<br/>Lock, Validate, Update"]
    B[Commit PostgreSQL Changes]
    C["Write Notes & Logs<br/>to MongoDB"]

    D[Success]

    E[MongoDB Failure]
    F[Throw PostTransactionException]
    G[Financial Changes Remain Committed]

    A --> B
    B --> C

    C -->|Success| D

    C -->|Failure| E
    E --> F
    F --> G
```
1. **PostgreSQL Transaction**: All banking operations execute within a PostgreSQL transaction with auto-commit disabled. Changes are locked, validated, and committed atomically before any secondary writes occur.

2. **MongoDB Writes**: Once the PostgreSQL transaction successfully commits, the application writes related notes and activity logs to MongoDB.

3. **Secondary Failures Do Not Rollback**: Financial operation commits regardless of MongoDB write attempt outcome (as required by financial integrity rules).

```mermaid
sequenceDiagram

    participant Service
    participant PostgreSQL
    participant MongoDB

    Service->>PostgreSQL: Execute & commit financial transaction
    PostgreSQL-->>Service: Commit successful

    Service->>MongoDB: Write note/activity log

    alt Success
        MongoDB-->>Service: Note saved
    else Failure
        MongoDB-->>Service: Error
        Service-->>Service: PostTransactionException
    end
```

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
## Full Suite
From project root, run:
```
mvn -q clean test;
```
## Mongo
Mongo DAO tests specifically use mocked driver objects by default. This is to mitigate adverse effects of Atlas connection issues on downstream tests. Connection test must be explicitly enabled for inclusion. From project root:

```
// Unix:
mvn -q clean -Dmongo.integration=true test
// PowerShell:
mvn -q clean "-Dmongo.integration=true" test
```

Add `-Dtest=MongoConnectionTest` to isolate the Mongo Connection test.

```
// Unix:
mvn -q clean -Dmongo.integration=true -Dtest=MongoConnectionTest test
// PowerShell:
mvn -q clean "-Dmongo.integration=true" "-Dtest=MongoConnectionTest" test
```

# DAO Implementation
Functionality of all program operations is dependent on a composite layer of class definitions collectively referred to as the data access object (DAO) implementation.
```mermaid
flowchart LR

    User[User]
    Service[Service Layer]

    subgraph DAOLayer["DAO Layer"]
        Factory[DAO Factory]

        DAO[DAO Interfaces]

        Jdbc[PostgreSQL DAO Implementations]
        Mongo[MongoDB DAO Implementations]

        Factory --> DAO
        DAO --> Jdbc
        DAO --> Mongo
    end

    Pg[(PostgreSQL)]
    Mg[(MongoDB)]

    User --> Service
    Service --> Factory

    Jdbc --> Pg
    Mongo --> Mg
```

Services depend on a "factory" for access to actual functionality.
```mermaid
flowchart LR

    Service[Service Layer]

    Factory[DAO Factory]

    Service -->|Requests DAO| Factory

    Note["Factory centralizes DAO creation"]
    Factory -.-> Note
```
This factory generates instances of actual DAOs (just `interface`s) upon request.
```mermaid
flowchart LR

    Factory[DAO Factory]

    DAO[DAO Interface]

    Factory -->|Returns implementation as interface type| DAO
```
This formalizes the functional contract (i.e. what a service can actually use) at compile time.
```mermaid
flowchart LR

    Service[AccountService.java]

    Interface["AccountDao Interface
    + findById()
    + create()
    + update()"]

    Service -->|Compiles against| Interface
```
Then, at runtime, when the service is actively calling methods, the actual usable object is created (e.g. `AccountDao dao`).
```mermaid
flowchart LR

    Ref["Variable:
    AccountDao dao"]

    Obj["Actual Object:
    JdbcAccountDao"]

    Ref --> Obj
```
Aforementioned reference is fully "wired" and permits actual calls by the service to act on the DB object. 
```mermaid
sequenceDiagram

    participant Service
    participant Ref as AccountDao Reference
    participant Jdbc as JdbcAccountDao Object

    Service->>Ref: findById(id)

    Ref->>Jdbc: Runtime dispatch

    Jdbc-->>Service: Account
```
Fleshing out the `AccountDao` example:
```mermaid
classDiagram
    direction LR

    class AccountService

    class AccountDao {
        <<interface>>
        +create(BankAccount) BankAccount
        +findById(long) Optional~BankAccount~
        +findByAccountNumber(String) Optional~BankAccount~
        +findByCustomerId(long) List~BankAccount~
        +updateStatus(long, AccountStatus) boolean
        +updateBalance(long, BigDecimal) boolean
        +closeAccount(long, long) boolean
    }

    class JdbcAccountDao {
        -connectionProvider: ConnectionProvider
        +JdbcAccountDao(ConnectionProvider)
        +create(BankAccount) BankAccount
        +findById(long) Optional~BankAccount~
        +findByAccountNumber(String) Optional~BankAccount~
        +findByCustomerId(long) List~BankAccount~
        +updateStatus(long, AccountStatus) boolean
        +updateBalance(long, BigDecimal) boolean
        +closeAccount(long, long) boolean
        -mapRow(ResultSet) BankAccount
    }

    class ConnectionProvider {
        <<interface>>
        +getConnection() Connection
    }

    class BankAccount {
        +customerId: long
        +accountNumber: String
        +type: AccountType
        +balance: BigDecimal
        +status: AccountStatus
    }

    class AccountStatus {
        <<enum>>
        ACTIVE
        FROZEN
        CLOSED
    }

    AccountService --> AccountDao
    AccountDao <|.. JdbcAccountDao
    JdbcAccountDao --> ConnectionProvider
    JdbcAccountDao --> BankAccount
    JdbcAccountDao --> AccountStatus
```
Example below shows the sequence of events for the creation of a specific object (a note).
```mermaid
sequenceDiagram

    actor Employee

    participant Service as NoteService
    participant Factory as DaoFactory
    participant MongoDao as MongoNoteDao
    participant Mongo as MongoDB

    Employee->>Service: createNote(customerId, text, tags)

    Service->>Factory: getNoteDao()

    Factory-->>Service: MongoNoteDao

    Service->>MongoDao: save(note)

    MongoDao->>Mongo: insertOne(document)

    Mongo-->>MongoDao: inserted document

    MongoDao-->>Service: saved Note

    Service-->>Employee: Success
```
Everything depends on the entity's core DAO object to properly map, route, and execute processes as intended.

# Known Limitations
## Data & Consistency
- Enforced only via PostgreSQL-first pattern—no automatic sync if MongoDB writes fail.
- Test MongoDB collections may accumulate pollution from prior runs; manual cleanup of shared Atlas DB required. Partially addressed by test config/opt-in flags.

## Security & Authentication
- Most seeded employee/customer records use placeholder hashes. Auth will fail until/unless real hashes are generated.
- No session/token management; each console session requires login.
- Unhashed password visible when typed in CLI.

## Operations
- Indexes on MongoDB collections (account_notes, activity_logs) must be created manually on Atlas. Application does not auto-create them.

# Misc.