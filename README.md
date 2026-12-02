# Banking Application

A console-based banking application built in Java using PostgreSQL and MongoDB. Customers can register, open accounts, move money, and review their transaction history. Bank employees can look up customers, freeze or unfreeze accounts, process wire transfers, maintain tagged notes on accounts, and audit employee activity.

---

## Features

### Customer Features

- Register a new customer profile and log in with hashed credentials
- Update profile details (name, email, phone) and change password
- Open checking and savings accounts
- View active accounts and current balances
- Close an account once its balance is zero
- Deposit and withdraw funds with overdraft prevention
- Transfer money between own accounts or to another active customer account
- View transaction history and filter by transaction type or date range

### Employee Features

- Log in with employee credentials (customers cannot access employee menus or services)
- Search customers by ID, username, full name, or email and view their accounts and balances
- View transaction history for any customer account
- Perform wire transfers between accounts with a required note
- Freeze compromised accounts (blocking customer withdrawals and transfers) and unfreeze accounts with an explanation note
- Add notes to accounts with normalized tags and optional linked transaction IDs
- Flag accounts for suspicious activity and review accounts with open flags (those without a subsequent `resolved` note)
- View and search notes by account, tag (`any` or `all` match), author, or date range
- View and filter employee activity logs by account, employee, action type, or date range

---

## Technologies Used

- **Java** (compiled with Maven targeting Java 21)
- **Apache Maven** (dependency management, build, and execution via `exec-maven-plugin`)
- **PostgreSQL** & **PostgreSQL JDBC Driver**
- **MongoDB** & **MongoDB Java Sync Driver**
- **BCrypt** for password hashing
- **JUnit Jupiter** for unit testing
- **Git & GitHub** for version control

---

## Project Architecture

The application is organized into separate layers so that business logic stays independent of console I/O and database drivers:

```text
src/main/java/com/bryan/
├── App.java                              # Entry point and shutdown hook
└── banking/
    ├── config/                           # Connection management and dependency wiring
    │   ├── AppContext.java
    │   ├── DatabaseConnection.java
    │   └── MongoConnection.java
    ├── ui/                               # Console menus and input handling
    │   └── ConsoleUI.java
    ├── service/                          # Business rules, role checks, validation
    │   ├── AuthService.java
    │   ├── AccountService.java
    │   ├── TransactionService.java
    │   ├── NoteService.java
    │   └── ActivityLogService.java
    ├── dao/
    │   ├── interfaces/                   # Contracts used by services
    │   ├── postgres/                     # JDBC implementations
    │   └── mongo/                        # MongoDB driver implementations
    ├── model/                            # Domain classes and enums
    ├── util/                             # Tag normalization and starter tag definitions
    └── exception/                        # Application exceptions (BankingException, DataAccessException)
```

Services only depend on DAO interfaces (`CustomerDAO`, `EmployeeDAO`, `AccountDAO`, `TransactionDAO`, `TransactionManager`, `NoteDAO`, `LogDAO`) and never import `java.sql.*` or `com.mongodb.*` directly.

---

## Why Two Databases?

- **PostgreSQL** is the system of record for customers, employees, accounts, balances, and financial transactions. These records have fixed schemas, strict foreign-key relationships, numeric precision requirements and require ACID transactions so balances and ledger entries stay consistent during transfers.
- **MongoDB** stores employee-authored account notes and activity logs. Notes contain variable-length text, optional transaction links, and arrays of tags that change over time. Storing them as documents avoids rigid table joins for tag arrays and keeps internal employee commentary separate from core banking data.

---

## PostgreSQL Database Design

The schema is defined in (schema.sql) and contains four tables:

```text
customers (1) ──────< accounts (1) ──────< transactions
                                                │ (nullable FK)
employees (1) ──────────────────────────────────┘
```

### Tables and Constraints

- **`customers`**: `id` (PK), `username` (`UNIQUE NOT NULL`), `password_hash` (`NOT NULL`), `full_name` (`NOT NULL`), `email` (`UNIQUE NOT NULL`), `phone`, `created_at`.
- **`employees`**: `id` (PK), `username` (`UNIQUE NOT NULL`), `password_hash` (`NOT NULL`), `full_name` (`NOT NULL`), `email` (`UNIQUE NOT NULL`), `created_at`.
- **`accounts`**: `id` (PK), `customer_id` (FK -> `customers.id`), `type` (`CHECKING` or `SAVINGS`), `status` (`ACTIVE`, `FROZEN`, or `CLOSED`), `balance` (`NUMERIC(15,2)`, `CHECK (balance >= 0)`), `created_at`.
- **`transactions`**: `id` (PK), `account_id` (FK -> `accounts.id`), `type` (`DEPOSIT`, `WITHDRAWAL`, `TRANSFER_IN`, `TRANSFER_OUT`, `WIRE_TRANSFER`), `amount` (`NUMERIC(15,2)`, `CHECK (amount > 0)`), `balance_after`, `initiated_by_employee_id` (nullable FK -> `employees.id`), `description`, `timestamp`.

### Indexes

- `idx_accounts_customer_id` on `accounts(customer_id)`
- `idx_transactions_account_id` on `transactions(account_id)`
- `idx_transactions_timestamp` on `transactions(timestamp)`
- `idx_transactions_type` on `transactions(type)`

Accounts are soft-closed by changing `status` to `CLOSED` instead of deleting rows, which preserves transaction history and foreign-key integrity.

---

## MongoDB Database Design

MongoDB uses two collections inside the configured database (default `banking_notes`).

### `account_notes` Collection

Stores immutable employee notes on accounts.

Sample document:

```json
{
  "_id": "674f1c2a9b1e4d0012a34b56",
  "accountId": 1,
  "employeeId": 1,
  "text": "Customer called to confirm international wire transfer.",
  "tags": ["wire-transfer", "customer-request", "identity-verified"],
  "relatedTransactionId": 12,
  "createdAt": "2026-12-01T14:30:00Z"
}
```

Indexes created on startup in `NoteDAOImpl`:

- Single-field multikey index on `tags` (ascending)
- Compound index on `accountId` (ascending) and `createdAt` (descending)

### `activity_logs` Collection

Records significant employee actions (`VIEW_CUSTOMER_ACCOUNTS`, `WIRE_TRANSFER`, `FREEZE_ACCOUNT`, `UNFREEZE_ACCOUNT`, `CREATE_NOTE`).

Sample document:

```json
{
  "_id": "674f1c2b9b1e4d0012a34b57",
  "employeeId": 1,
  "actionType": "FREEZE_ACCOUNT",
  "accountId": 1,
  "customerId": 2,
  "details": "Froze the account",
  "timestamp": "2026-12-01T14:35:00Z"
}
```

Indexes created on startup in `LogDAOImpl`:

- Compound index on `accountId` (ascending), `timestamp` (descending)
- Compound index on `employeeId` (ascending), `timestamp` (descending)
- Compound index on `actionType` (ascending), `timestamp` (descending)
- Single-field index on `timestamp` (descending)

---

## Note Tag Rules and Suggested Tags

Notes do not use a separate category column; tags serve as categories and are stored as a string array. `TagNormalizer` enforces consistent formatting before any note is saved or queried:

- A note must contain at least one tag.
- Blank or null tags are rejected.
- Each tag is trimmed, converted to lowercase, and internal whitespace is replaced with a single hyphen (for example, `" Customer Request "` becomes `customer-request`).
- Duplicate tags on the same note are removed while preserving order.

### Starter Tags

When creating or flagging a note, `SuggestedTags.STARTER` displays the following suggested tags along with any custom tags already present in the database:

`general`, `suspicious-activity`, `customer-request`, `wire-transfer`, `identity-verified`, `fraud-review`, `account-frozen`, `account-unfrozen`, `large-deposit`, `large-withdrawal`, `customer-contact`, `address-change`, `complaint`, `follow-up-required`, `resolved`

Employees may also enter new custom tags if none of the starter tags fit.

---

## Cross-Database References and Consistency

### Cross-Database References

MongoDB documents reference PostgreSQL records using integer IDs (`accountId`, `employeeId`, `customerId`, and optional `relatedTransactionId`). Before saving notes or viewing account-scoped logs from the UI/service layer, the application verifies that the target account (and any linked transaction) exists in PostgreSQL.

### Consistency Strategy

PostgreSQL is always the source of truth for money movement and account state:

- Transfers and wire transfers execute inside a JDBC transaction via `TransactionManager`. If updating balances or recording the ledger row fails, PostgreSQL rolls back completely.
- After a PostgreSQL operation succeeds (such as a wire transfer, freeze, unfreeze, or customer lookup), `ActivityLogService.record(...)` attempts to write to MongoDB inside a `try/catch` block.
- If MongoDB fails or is unreachable, **the PostgreSQL transaction is never rolled back**. `ActivityLogService` records an internal failure flag (`failureNotReported`), and `ConsoleUI` prints a warning to the employee after the operation completes so they know the log entry was not saved.
- If MongoDB is down when the application starts, `AppContext` logs a startup warning and keeps customer and core PostgreSQL banking features operational while disabling MongoDB note/log menus.

---

## Configuration and Employee Seeding

### Configuration

Credentials and connection settings are externalized from source code. Copy [`application.properties.example`](application.properties.example) to `application.properties` (excluded from Git via `.gitignore`) and fill in your values:

```properties
postgres.url=jdbc:postgresql://localhost:5432/banking
postgres.username=your_postgres_user
postgres.password=your_postgres_password
mongo.uri=mongodb://localhost:27017
mongo.database=banking_notes
admin.password=choose_a_strong_password
```

Environment variables override values in `application.properties` when set:
`PG_URL`, `PG_USER`, `PG_PASSWORD`, `MONGO_URI`, `MONGO_DATABASE`, `ADMIN_PASSWORD`.

### Employee Account Seeding

When `AppContext` initializes on startup, it calls `authService.ensureDefaultEmployee(...)`. If no employee with username `admin` exists in the `employees` table, it creates one (`Bank Admin`, `admin@bankapp.local`) using the password configured in `admin.password` (or `ADMIN_PASSWORD`), hashed with BCrypt before saving. Additional employees can be inserted directly into the `employees` table with a BCrypt password hash.

---

## Setup and Run Instructions

### Prerequisites

- Java 21+ (JDK)
- Apache Maven 3.8+
- PostgreSQL (running on port `5432`, or configured via `PG_URL`)
- MongoDB (running on port `27017`, or configured via `MONGO_URI`)

### 1. Start Databases and Initialize PostgreSQL Schema

Ensure PostgreSQL and MongoDB services are running, then create the PostgreSQL database and apply `schema.sql`:

```bash
psql -U postgres -c "CREATE DATABASE banking;"
psql -U postgres -d banking -f schema.sql
```

MongoDB creates the `banking_notes` database, collections, and indexes automatically on first run.

### 2. Configure the Application

Copy the sample properties file and update your credentials:

```bash
cp application.properties.example application.properties
```

### 3. Build and Run

```bash
mvn compile exec:java
```

---

## Test Instructions

All unit tests run completely offline without requiring a live PostgreSQL or MongoDB instance by using in-memory DAO implementations in `src/test/java/com/bryan/banking/dao/`.

Run the test suite with:

```bash
mvn test
```

Test coverage includes:

- `AuthServiceTest`: customer registration, BCrypt password hashing, duplicate username/email checks, customer/employee login, profile and password updates, employee role enforcement on customer lookup
- `AccountServiceTest`: opening/closing accounts, zero-balance rule, deposits, withdrawals, overdraft rejection, ownership checks, frozen/closed account blocks, atomic transfers and rollback simulation, wire transfers
- `TransactionServiceTest`: customer transaction history ownership enforcement, filtering by type and date range, employee history access
- `NoteServiceTest`, `TagNormalizerTest`, `SuspiciousFlagTest`: note creation, blank-text rejection, tag normalization and deduplication, tag search (`any` and `all`), employee/date filters, suspicious-activity open flag detection (`resolved` handling)
- `ActivityLogServiceTest`, `EmployeeActionLoggingTest`, `NoteAndLogRoleTest`, `MongoGuardTest`: activity log filtering, automatic logging of employee actions, blocking non-employees from note/log operations, MongoDB failure handling after PostgreSQL writes, and `MongoException` translation

---

## DAO Implementation Details

- **PostgreSQL (`dao/postgres/`)**: Uses `PreparedStatement`, `try-with-resources`, and PostgreSQL `RETURNING` clauses for generated IDs and timestamps. `JdbcTransactionManager` manages `setAutoCommit(false)`, `commit()`, and `rollback()` behind the `TransactionManager` interface. `SQLException` errors are wrapped into `DataAccessException`.
- **MongoDB (`dao/mongo/`)**: Uses the MongoDB Java Sync Driver (`MongoCollection<Document>`). `NoteDAOImpl` implements tag searches using `Filters.in("tags", tags)` (match any) and `Filters.all("tags", tags)` (match all), and retrieves existing tags with `notes.distinct("tags", String.class)`. `MongoGuard` translates `MongoException` into `DataAccessException`.

---

## Known Limitations

- The application uses a single shared JDBC `Connection` instance per run, which is intended for single-user console usage rather than concurrent multi-user sessions.
- Only one default employee account (`admin`) is seeded automatically at startup; there is no console UI option to register additional employees.
- `wireTransfer` and `unfreezeAccount` require a note string that is stored in the PostgreSQL transaction description and MongoDB `activity_logs` details, rather than automatically inserting a separate document in `account_notes` (employees can add tagged notes separately via menu option 6).
- Customer console date-range queries parse end dates using `23:59` of the chosen day rather than `23:59:59`.

---

## Optional Enhancements Completed

- Decoupled transaction management (`TransactionManager` / `JdbcTransactionManager`) so the service layer has zero `java.sql.*` imports and can test transfer rollbacks in memory.
- Graceful startup fallback when MongoDB is unavailable so core PostgreSQL banking remains usable while clearly informing the user that notes and logs are disabled.
- Case-insensitive customer search (`ILIKE`) across username, full name, and email for employee lookup.
- Distinct non-starter tags (`getOtherTagsInUse`) displayed alongside starter tag suggestions to encourage reuse across employees.
- Open suspicious-activity tracking (`getOpenSuspiciousFlags`) that automatically excludes accounts whose latest `suspicious-activity` flag is followed by a `resolved` note.
