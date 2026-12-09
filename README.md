# SecureBank — Online Banking System

A Java 17 desktop banking-system academic project built with Swing, JDBC and MySQL 8.0. Customers can register, deposit, withdraw, transfer funds and view statements. Administrators can approve/block accounts, review transactions and apply monthly savings interest.

> **Academic simulation only.** This is not a production banking platform and must never be connected to real customer funds or credentials.

## Review 2 submission checklist

- [x] Layered source folders for UI, service, DAO, models, utilities and database access
- [x] Prepared statements and database transactions for money movements
- [x] PBKDF2-HMAC-SHA256 password hashing with per-user random salts
- [x] Database credentials removed from tracked source defaults
- [x] Portable NetBeans Connector/J path (no developer-specific absolute Windows path)
- [x] Reproducible password-hashing smoke test
- [ ] Attach your final presentation PDF/PPT to the GUVI submission
- [ ] Push the complete project to a public GitHub repository or grant reviewer access
- [ ] Run the application and capture fresh screenshots from your own environment
- [ ] Run database-backed concurrency tests and attach logs/results (instructions below)

## Review 1 feedback — changes made

| Review 1 comment | Change in this revision | Evidence / remaining work |
|---|---|---|
| Improve code quality and reduce Service/DAO coupling | Service classes remain the business-operation layer; DAOs contain SQL and use prepared statements. Constructors can be extended for dependency injection in a future refactor. | **Partially addressed:** several Swing screens still instantiate DAOs directly. Full UI → Service → DAO enforcement is a follow-up, not claimed as complete. |
| Strengthen automated testing and concurrency evidence | Added a dependency-free repeatable password utility smoke test and documented DB-backed concurrency test procedure. | Run the tests and save terminal output. Concurrency evidence requires a configured MySQL database and multiple clients. |
| Remove hardcoded admin/database credentials | Removed DB user/password fallbacks from Java. Use environment variables or an ignored local `src/db.properties`. SQL script no longer creates a fixed DB login. | Admin demo account remains seeded for evaluation; change its password immediately after first login. |
| Replace fast SHA-256 password hashing | New passwords use PBKDF2-HMAC-SHA256 (310,000 iterations, 256-bit output, unique 16-byte salt). Legacy SHA-256 records are verified once and upgraded at successful login. | Existing databases must run the schema migration (`ALTER TABLE users...`) before using the new hash format. |
| Improve database connection security | No root-account fallback; missing credentials fail fast. Connection configuration is externalized. | `sslMode=DISABLED` is only for local MySQL development. Use verified TLS (`sslMode=VERIFY_IDENTITY`) with a trusted server certificate for remote deployments. |
| Document simulated banking limitations | Added explicit limitations and non-production warning below. | No payment gateway, real settlement, KYC verification or regulatory controls are implemented. |

## Technology stack

- Java 17
- Java Swing / AWT
- MySQL 8.0
- JDBC / MySQL Connector/J
- Apache NetBeans + Ant

## Architecture

```text
Swing UI
  ↓ user actions / display
Service layer
  ↓ business rules, validation, transaction boundaries, locks
DAO layer
  ↓ parameterized SQL and row mapping
DBConnection
  ↓ JDBC
MySQL: online_banking
```

The project is organized as follows:

```text
Online-Banking-System/
├── online_banking_schema.sql
├── README.md
├── build.xml
├── lib/                         # place mysql-connector-j.jar here
├── nbproject/
├── screenshots/
└── src/
    ├── db.properties.example    # copy to db.properties; do not commit secrets
    └── online/banking/system/
        ├── Main.java
        ├── account/              # Account, SavingsAccount, CurrentAccount
        ├── dao/                  # UserDAO, AccountDAO, TransactionDAO, ...
        ├── db/                   # DBConnection singleton
        ├── exception/
        ├── model/
        ├── service/              # BankingService, RegistrationService
        ├── ui/                   # Swing screens
        └── util/                 # PasswordUtil, validation, background tasks
└── test/online/banking/system/util/PasswordUtilTest.java
```

## Main features

### Customer
- Register Savings or Current account
- Login and view dashboard / account status
- Deposit, withdraw and transfer funds
- Verify beneficiary name before transfer
- View mini statement and transaction history
- Update profile and change password

### Administrator
- Dashboard statistics
- Approve, block and unblock accounts
- Review all transactions
- Apply monthly interest to eligible savings accounts
- Change administrator password

### Technical features
- OOP: inheritance, abstraction, encapsulation, interfaces, runtime polymorphism
- Collections and Generics: List, Set, Map, Optional, generic DAO and utility methods
- Multithreading: SwingWorker, ExecutorService, synchronization and concurrent collections
- JDBC: PreparedStatement, ResultSet, commit/rollback and `SELECT ... FOR UPDATE`
- Monetary values use `BigDecimal` and SQL `DECIMAL`, not floating-point types

## Requirements

1. JDK 17 or later
2. MySQL Server 8.0 and MySQL Workbench
3. Apache NetBeans (Ant project support)
4. MySQL Connector/J compatible with your MySQL server

## Setup

### 1. Create the database

1. Start the local MySQL service.
2. Open `online_banking_schema.sql` in MySQL Workbench.
3. Execute the script.
4. For an existing installation, ensure the `users.password_hash` column is widened; the script includes this migration.

The schema creates the `online_banking` database, tables and a demo admin. It does **not** create an application database user or a fixed database password.

### 2. Create a least-privilege database user

Run the following in MySQL as an administrator, replacing the placeholder with a strong local password:

```sql
CREATE USER 'bankuser'@'localhost' IDENTIFIED BY 'CHANGE_THIS_PASSWORD';
GRANT SELECT, INSERT, UPDATE, DELETE ON online_banking.* TO 'bankuser'@'localhost';
FLUSH PRIVILEGES;
```

Do not connect the application as MySQL `root`.

### 3. Configure credentials

Preferred for local development: copy `src/db.properties.example` to `src/db.properties`, then set your local values:

```properties
db.url=jdbc:mysql://localhost:3306/online_banking?sslMode=DISABLED&allowPublicKeyRetrieval=true
db.user=bankuser
db.password=YOUR_LOCAL_PASSWORD
```

`src/db.properties` is ignored by Git. Alternatively set environment variables `DB_URL`, `DB_USER` and `DB_PASSWORD`. Java system properties `db.url`, `db.user`, `db.password` are also supported. Never paste production credentials into source code or commit them.

For remote databases, configure TLS and use `sslMode=VERIFY_IDENTITY` with a valid trusted certificate. The local `DISABLED` setting is not appropriate for network deployments.

### 4. Add MySQL Connector/J

Download the official MySQL Connector/J JAR and place it at:

```text
lib/mysql-connector-j.jar
```

The NetBeans project classpath points to this relative path. If you choose a different location, update `file.reference.mysql-connector-j.jar` in `nbproject/project.properties`.

### 5. Open and run

1. NetBeans → File → Open Project → select this project folder.
2. Confirm JDK 17 is selected.
3. Confirm Connector/J is present under `lib/`.
4. Clean and Build.
5. Run the project; `online.banking.system.Main` is the entry point.

## Demo login

| Role | Username | Password |
|---|---|---|
| Admin | `admin` | `admin123` |

This is a public academic demo credential seeded by the schema. Change it immediately after first login and do not reuse it elsewhere. Customer users register through **Open New Account**.

## Usage flow

1. Register a customer and select Savings or Current.
2. Admin logs in and approves the pending account.
3. Customer logs in and performs deposit/withdrawal/transfer.
4. Review mini statement and transaction history.
5. Admin can review all transactions and apply monthly interest.

## Account rules

| Rule | Savings | Current |
|---|---:|---:|
| Minimum opening deposit | ₹1,000 | ₹5,000 |
| Minimum balance | ₹1,000 | None |
| Overdraft | None | Up to ₹10,000 |
| Interest | 4% p.a., credited monthly | None |
| Maximum transaction | ₹10,00,000 | ₹10,00,000 |

These are application-level academic rules, not actual bank product terms.

## Database tables

- `users`: login identity, password hash, salt and role
- `customers`: customer profile and contact details
- `accounts`: account type, balance and approval status
- `transactions`: append-oriented transaction history

Money amounts are represented with `DECIMAL(15,2)` in MySQL and `BigDecimal` in Java.

## Testing and reproducible evidence

### Password hashing smoke test (no database required)

From the project root, compile and run:

```bash
mkdir -p build/test-classes
javac -d build/test-classes src/online/banking/system/util/PasswordUtil.java test/online/banking/system/util/PasswordUtilTest.java
java -cp build/test-classes online.banking.system.util.PasswordUtilTest
```

Expected output:

```text
PASS: PasswordUtilTest (6 checks)
```

The test checks unique salts, PBKDF2 format, correct-password acceptance, incorrect-password rejection, salt mismatch rejection and legacy-hash upgrade detection.

### Database-backed concurrency evidence

Run only against a disposable test database with test accounts and known balances:

1. Create and approve two test accounts with sufficient balances.
2. Record both balances and the combined total.
3. Launch multiple independent application sessions / test clients that concurrently withdraw from the same account and transfer in opposite directions.
4. Record every request result, final balances and transaction rows.
5. Verify no account violates its configured balance/overdraft rule, each successful operation has matching ledger entries, and the total across accounts is conserved for transfers.
6. Repeat the same test several times and attach the logs, database snapshot and test setup to the review submission.

Do not claim a concurrency test passed until you have run it and retained its output. The source includes synchronized account locks and database row locking, but evidence must come from an actual run.

## Troubleshooting

| Problem | What to check |
|---|---|
| Access denied | Confirm `DB_USER` / `DB_PASSWORD` or local `db.properties`; verify MySQL grants |
| Communications link failure | Start MySQL and check `DB_URL` |
| No suitable driver | Put Connector/J at `lib/mysql-connector-j.jar` and rebuild |
| Unknown database | Execute `online_banking_schema.sql` |
| Password column too short / data truncation | Run the schema migration to change `password_hash` to `VARCHAR(255)` |
| Account is PENDING | Admin must approve it |

## Known limitations and security scope

- Desktop, single-machine academic application; it is not deployed as a secure online banking service.
- Deposits and withdrawals are simulated cash operations. There is no payment gateway, card network, cash settlement or real-money transfer.
- No verified identity/KYC provider, AML monitoring, fraud detection, regulatory audit process, OTP/MFA or production-grade session management.
- The seeded admin credential is intended only for initial demonstration and must be changed.
- Local MySQL configuration disables TLS; remote deployment must use verified TLS and managed secrets.
- Some Swing screens still call DAO classes directly. A complete dependency-inversion refactor should route every screen through service interfaces and inject DAO implementations.
- Concurrency and integration claims must be backed by repeatable test runs in the target environment.

## Academic use

For educational and demonstration purposes only. Do not use this application to store real banking credentials, personal financial data or real funds.
