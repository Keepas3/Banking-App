# Banking Application: Requirements

A console-based banking application written in Java. Customers register, manage accounts and move
money. Bank employees assist customers, write tagged notes on accounts and review employee activity.

The application uses two databases:

- **PostgreSQL** (through JDBC) is the system of record for customers, employees, accounts,
  transactions and all balances.
- **MongoDB** (through the MongoDB Java Driver) stores employee account notes and activity logs.

## PostgreSQL requirements

### Database design

- Store customers, employees, bank accounts and transactions.
- Use primary keys, foreign keys and constraints (`NOT NULL`, `UNIQUE`, `CHECK` on balances and
  amounts).
- Distinguish customers from employees (separate tables, or a shared user table with a role column).
- Record which employee, if any, started a transaction (nullable `initiated_by_employee_id`).
- Give accounts a status that employees can change: `ACTIVE`, `FROZEN`, `CLOSED`.
- Include the SQL schema script in the repository.

### Customers

- Register, log in securely and update profile information.
- Store passwords or PINs securely (hashed).

### Accounts

- Open checking and savings accounts.
- View all accounts and each balance.
- Close an eligible account.
- Show a clear message when an account is frozen.

### Money movement

- Deposit and withdraw money.
- Prevent overdrafts.
- Transfer money between a customer's own accounts and to other customers' accounts.
- Complete each transfer as one operation: money is not removed unless it is also deposited.
- Reject invalid and unauthorized transactions.

### Transaction history

- View transaction history.
- Filter by type or date.
- Show each transaction's amount, date, type and resulting balance.

### Employee banking operations

- Log in with employee credentials.
- Search for a customer and view their accounts, balances and transaction history.
- Perform a wire transfer for a customer, with a required note.
- Freeze an account so no further withdrawals or transfers can be made from it.
- Unfreeze an account, with a note explaining the outcome.

### Data access

- Define DAO interfaces for customers, employees, accounts and transactions.
- Implement them with JDBC, using prepared statements, JDBC transactions and try-with-resources.

## MongoDB requirements

### Collections

**Account notes.** Each note includes at least:

- The account ID it refers to
- The authoring employee's ID
- The note text
- One or more tags
- A creation timestamp
- Optionally, a related transaction ID

**Activity logs.** Each entry includes at least:

- The employee ID
- The action type
- The affected account or customer ID
- A timestamp
- A details field

### Notes

- Add a text note to an account.
- Attach one or more tags to a note.
- Flag suspicious activity with the `suspicious-activity` tag, optionally linked to a transaction.
- View all notes on an account, newest first, with each note's tags.
- Filter notes by tag, author or date range.
- Preserve notes once written: corrections are new notes or tracked edits, never silent overwrites.
- Hide notes from customers.

### Tags

- Tags are the only way notes are categorized, stored as an array of strings.
- Every note has at least one tag.
- Use one consistent format: lowercase, hyphen-separated, trimmed, with no blanks or duplicates.
  For example, `" Customer Request "` becomes `customer-request`.
- Search by one or more tags, on one account or across all accounts (`$in` for any, `$all` for all).
- Retrieve the distinct tags already in use.
- Show suggested and existing tags when an employee writes a note, and allow new tags.
- Starter tags may include: `general`, `suspicious-activity`, `customer-request`, `wire-transfer`,
  `identity-verified`, `fraud-review`, `account-frozen`, `account-unfrozen`, `large-deposit`,
  `large-withdrawal`, `customer-contact`, `address-change`, `complaint`, `follow-up-required`,
  `resolved`.

### Suspicious activity review

- List accounts with open flags, such as a `suspicious-activity` note with no later `resolved` note.

### Activity logs

- Automatically log significant employee actions: wire transfers, freezing and unfreezing accounts,
  creating notes and viewing customer accounts.
- View the activity log for an account.
- Filter logs by employee, action type or date range.

### Indexes and data access

- Index `tags` (multikey index).
- Index common queries, such as notes by account ID and date.
- Define DAO interfaces for notes and logs, supporting create, retrieve, filter and, where the rules
  allow, update.
- Implement them with the MongoDB Java Driver.

## Requirements covering both databases

### Roles

- Support two roles, customer and employee.
- Block customers from employee-only features and data.
- Show only the menu options the current user may use.

### Consistency

- Decide and document how MongoDB documents reference PostgreSQL records.
- Never roll back or leave a banking transaction incomplete because a MongoDB write failed.
- Report a failed note or log write clearly and handle it in a defined way.

### Architecture

- Layers: presentation (console), service, data access, model and configuration.
- Services depend only on DAO interfaces, never on JDBC or MongoDB driver classes.

### Configuration

- Read connection settings from an external file or environment variables.
- Provide a sample configuration file and keep the real one out of Git.
- Create the DAO implementations in the configuration layer and close connections on exit.

### Validation and errors

- Validate all input and business operations.
- Handle invalid input, missing records, duplicate data, unauthorized actions, insufficient
  balances, frozen or closed accounts and errors from either database without crashing.
- Translate database errors into application-level exceptions.

### Testing

- Write unit tests for banking, role permission, note and logging rules.
- Cover tag normalization, tag search and a failed MongoDB write after a successful PostgreSQL
  operation.
- Run tests without a live database.

### Project and documentation

- Use Java with Maven or Gradle, and Git and GitHub with regular commits.
- The final README explains: purpose, features, technologies, architecture, both database designs,
  tag rules, why each database holds its data, consistency handling, configuration, employee
  account seeding, setup and run steps, tests, DAO implementation, known limitations and optional
  enhancements.
