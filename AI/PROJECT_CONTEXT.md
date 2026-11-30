# P1BankingApp Project Context

## Backlog and project board

- Repository: `schectma/P1BankingApp`; project board: [P1BankingApp](https://github.com/users/schectma/projects/9/views/2).
- The Group 8 issue inventory was used to create backlog issues #437–#491. Issues #437–#492 (56 total) were included in the later milestone assignment and verification.
- The work covers atomic transfers, note reporting, log and transaction filtering, seed-data consistency and authentication, customer search/profile updates, MongoDB note robustness, customer DAO error handling, account audit support, schema cleanup, and DAO naming consistency.
- Issue types were set to Task, Bug, or Feature as appropriate. Requested board metadata included Priority, Size, Estimate, Start date, Target date, Layer, and applicable User Story labels. No assignees or development/branch links were set; no unrequested labels or project fields were created.
- The requested start and target dates were 11/28/26. User-story labels mentioned in the issue inventory included `US-15` for atomic-transfer work and `US-20` for employee customer-search/profile work.

## Branch alignment findings

The six local `feature/*` branches were compared with issue themes and their changed files. All were unmerged from `main` at the time of review:

- `feature/transaction-scoped-jdbc-transfers` — JDBC transaction-manager and transaction-work infrastructure; aligned with atomic transfers.
- `feature/account-note-query-methods` — distinct note tags, single-note lookup, and open suspicious-activity account queries; aligned with note reporting.
- `feature/combined-log-filters` — `LogFilter` and combined MongoDB filtering; aligned with log filtering.
- `feature/transaction-filters` — `TransactionFilter` and combined filtering; aligned with transaction filtering.
- `feature/customer-search-and-name-updates` — customer name search and PostgreSQL profile-name updates; aligned with customer search/profile work.
- `feature/atomic-account-balance-and-close` — atomic account balance adjustments and removal of account deletion; partially aligned with account-balance/close work.

These are theme-level alignments, not a claim that every branch completes every related issue.

## Milestones

The repository's existing milestones #1–#12 match the twelve project instructions in [`P1_BankingApp.md`](https://github.com/TRNG-2499/projects/blob/main/project_1/P1_BankingApp.md):

1. Set Up the Project
2. Create Application Models
3. Design the PostgreSQL Database
4. Design the MongoDB Database
5. Define the DAO Interfaces
6. Implement Data Access for PSQL and MDB
7. Implement Configuration
8. Implement the Banking and Employee Services
9. Create the Console Interface
10. Add Validation and Exception Handling
11. Test the Application
12. Document the Project

The existing milestone property was assigned to all 56 issues #437–#492 according to each issue's best-fit instruction, and the assignments were verified. No milestone field was created. Issue #492, related to `charter.md`, was mapped to milestone 12.

## Board values observed

- Status: Backlog, Ready, In progress, Done
- Priority: High, Med, Low
- Size: XS, S, M, L, XL
- Layer: Presentation, Service, Data Access, Model, Configuration
- Milestone is the repository issue milestone, not a custom project field.

## Source and operational notes

- The original issue inventory was `P1G8-issues.txt` in the user's Downloads folder; it was used as the source for issue themes, hierarchy, priority, and User Story references.
- Board automation used operational PowerShell scripts stored outside the repository. These were not project source files.
- Some automated sub-issue relationship operations were rejected due to GitHub restrictions; relationships were not used as a basis for the milestone assignments.
- No follow-up board changes were pending after milestone verification. The branch/issue review and initial milestone mapping were read-only; the milestone update was explicitly authorized.

## Deposit DAO implementation

- The deposit DAO work was created on branch `feature/deposit-dao`.
- Added `DepositDao` and `JdbcDepositDao` under `src/main/java/com/p1g8/banking/dao/`. The JDBC implementation validates positive, cent-accurate amounts and active accounts, then updates the balance and records a `DEPOSIT` transaction in one PostgreSQL transaction.
- Added `JdbcDepositDaoTest` under `src/test/java/com/p1g8/banking/dao/postgres/` for successful deposits, balance-overflow rollback, invalid amounts, and inactive accounts.
- Verification: `mvn -q -Dtest=JdbcDepositDaoTest test` passed all 4 tests. The unrelated untracked `P1_BankingApp.md` was left unchanged.

## Central DAO wiring PR stack

The step 7 configuration/DAO wiring work was split into three stacked PRs:

1. **PR 1 — configuration example and setup docs:** Added `src/main/resources/application.properties.example` and configuration setup instructions to `README.md`. The real `application.properties` remains ignored by Git.
2. **PR 2 — required settings and MongoDB lifecycle:** `PropertiesLoader.requireProperty` rejects missing or blank settings; `PostgresConnectionProvider` and `MongoConfig` apply it to their connection properties. MongoConfig's `AutoCloseable`/`close()` lifecycle change was kept in PR 2 rather than split out.
3. **PR 3 — central DAO factory:** On branch `dao/wiring/mongo`, based on `dao/wiring/validation`, add `DaoFactory` to provide all PostgreSQL and MongoDB DAO interfaces from the configured properties and close the MongoDB client. `DaoFactoryTest` checks the exposed implementations.

- PRs 1 and 2 were opened by the user. PR 3 was prepared locally; no commit or push was made.
- PR 3 files: `src/main/java/com/p1g8/banking/config/DaoFactory.java` and `src/test/java/com/p1g8/banking/config/DaoFactoryTest.java`. Do not include the unrelated untracked `P1_BankingApp.md`.
- Verification on the PR 3 branch: `mvn -q '-Dtest=DaoFactoryTest,ConfigurationValidationTest' test` passed all 3 selected tests. The full database integration suite was not run.
- The application entry point/services were not wired to the factory as part of this step; the factory exposes the DAO interfaces for service construction.

## Atomic transfer decision and follow-up

- For issue #438 and parent issue #437, the chosen transaction boundary is a transfer-specific `TransferDao` interface with a `JdbcTransferDao` implementation. The JDBC DAO owns one connection and transaction, locks both accounts in ID order, checks account status and funds, updates both balances, and writes the paired `TRANSFER_OUT`/`TRANSFER_IN` ledger rows. Failures roll back the operation. Do not pass JDBC `Connection` objects through service APIs; services should depend on DAO interfaces.
- PR #504 (`feature/atomic-jdbc-transfers`) was opened by the user against `main` for the DAO implementation and its tests. It was still open at the last check. Do not duplicate its DAO files in the service follow-up; base dependent work on that PR until it merges.
- The customer-service follow-up should contain only `src/main/java/com/p1g8/banking/service/TransferService.java` and `src/test/java/com/p1g8/banking/service/TransferServiceTest.java`. The service depends on `AccountDao` and `TransferDao`, validates the request and source-account ownership, then delegates the atomic operation.
- The focused `TransferServiceTest` run passed. A full `mvn clean test` in a new worktree initially failed because the ignored `application.properties` was absent from the classpath root; database-backed tests reported `application.properties not found`. Rerunning with a temporary copy from the primary worktree passed all 52 tests, and the temporary copy was removed. Full integration tests require the local configuration at `src/main/resources/application.properties`.
- The existing pushed `feature/customer-transfer-service` commit `baa80d4` contains five files (the three transfer-DAO files plus the two service files). The user requested a local-only correction and did not authorize rewriting or force-pushing it. A temporary minimal branch was based on PR #504, but its uncommitted changes were lost when its worktree was removed; do not assume that branch contains the two service files.
- Workflow constraint: use feature branches in the primary worktree only. Do not create auxiliary worktrees. Keep each branch/PR narrowly scoped, handle one branch/PR at a time, and wait for the user's confirmation before proceeding. Do not commit or push unless explicitly authorized.

## Mongo DAO test isolation

- The three Mongo DAO test errors during `mvn clean test` came from tests querying shared Atlas collections that contained legacy or unrelated documents without the numeric `id` expected by the DAOs.
- The focused fix is on `feature/mongo-test-isolation`, branched directly from `main` at `c14b9b5`, separate from the transaction-filter work. Mongo DAO tests use unique temporary collection names and drop only those collections after each test; production collection defaults remain `account_notes` and `activity_logs`.
- Do not purge shared Atlas collections to make tests pass: they may contain real account notes or activity logs, and a purge would not prevent future test pollution. Production mapping and unrelated transaction-filter code were left unchanged.
- Verification on the branch: `mvn clean test` passed all 44 tests (0 failures, 0 errors). The four Mongo DAO/test files remain uncommitted. The untracked `P1_BankingApp.md` was left untouched.

## Reassessment of current `main` - 2026-11-30 11:55 EST

- Scope: reassessed the checked-out `doc/AI` worktree, where `main` and `origin/main` point to commit `18ea98d`, plus the current `main` source tree and test reports.
- Foundation status: steps 1-7 are substantially complete, and no new code or files were changed during this reassessment.
- Build/test status: `mvn -q clean test` on current `main` passed 63 tests with 0 failures and 0 errors. PostgreSQL and MongoDB integration coverage is present; the run used the ignored local `src/main/resources/application.properties`.
- PostgreSQL/DAO status: customer, employee, account, transaction, and atomic transfer DAOs are implemented on `main`. The transfer implementation and its 4 tests pass, including the atomic transaction cases.
- Configuration/status: `DaoFactory`, configuration validation, required properties, the setup example, and MongoDB lifecycle management are present on `main`. The real credentials file remains correctly ignored.
- MongoDB status: note and log DAOs support the implemented filters, including combined log/transaction filters and note `$in`/`$all` behavior, but application-level MongoDB index creation and MongoDAOs' translation of driver failures to `DataAccessException` still need verification or implementation.
- Tag status: note data/filter models exist, but `AccountNote` does not yet normalize tags, and `AccountNoteDao` lacks the explicit distinct-tag and open-suspicious-activity operations required for US-34 through US-37.
- Service/console status: no `service` or console implementation exists on `main`; `App.java` is still the generated hello-world entry point. Deposit and withdrawal implementations are not merged into `main`; the deposit work exists only on `feature/deposit-dao`.
- Security/status: credential storage and employee/customer authentication only store or move `password_hash`; no password hashing or password-verification implementation is present on `main`. This must be addressed before authentication is considered complete.
- Remaining step 8-12 work: add service interfaces and implementations with role/ownership validation, add deposit/withdrawal/wire workflows, normalize tags, enforce Mongo/PostgreSQL consistency, add a role-aware console, complete live-database-free business-rule tests, and finish README/setup/documentation work.
- Assessment of deposit/withdrawal evidence: account DAO, transaction DAO, account status checks, and the merged atomic transfer pattern provide the best available foundation for a small, reusable money-movement epic. Deposit and withdrawal work should reuse or establish a common atomic transaction service/DAO pattern rather than composing standalone balance updates.

## Recommended next epic

- Start with **US-10 through US-12: Deposits and Withdrawals**.
- Reason: it is the smallest high-value vertical slice that uses the current PostgreSQL account/transaction foundation, explicitly introduces atomic balance-and-ledger updates, and establishes amount/status/overdraft validation that later wire and transfer workflows reuse.
- Include service-level tests and an atomic withdrawal/deposit implementation; do not expose JDBC or MongoDB types in the service layer.
- Next epics: complete customer/employee authentication and account management (US-01 through US-09), then wire/employee operations (US-19 through US-26), followed by note/log and console epics.

## GitHub issue maintenance - 2026-11-30 12:01 EST

- Cleaned the open backlog: removed redundant issues and 75 schectma-created open issues with no Type value, closed six issues whose goals were complete, and cleared assignees from 131 remaining open issues. Preserved issues protected by Type, Layer, User Story, or creator criteria.
- Merged duplicate issue #243 into Santosh-Subedi93's #218, carrying over its relationship and enhancement label. Removed three schectma-created open duplicates of closed issues and reparented #1, #5, #6, and #7 to #22.
- Created Step 9 console-interface issues #537–#549 for the console shell and customer/employee workflows.
- Created Step 10 issues #550 (query-filter validation) and #551 (Mongo activity-log exception translation).
- Created Step 11 issues #553–#556 for service rules/authorization tests, note/tag/search/filter tests, database failure semantics, and database-independent tests in CI. They are open Type Feature sub-issues of #78 in the existing milestone and project.
- Step 12 was discussed but not changed; no Step 12 issues were created.

## DAO feature-branch status — 2026-11-30 12:04 EST

- All six requested Step 1–6 DAO topics had implementation work on their own feature branches: `feature/transaction-scoped-jdbc-transfers`, `feature/account-note-query-methods`, `feature/combined-log-filters`, `feature/transaction-filters`, `feature/customer-search-and-name-updates`, and `feature/atomic-account-balance-and-close`. No topic from that six-branch set was left unimplemented.
- `feature/combined-log-filters` was merged via its PR. Account-note changes were reconciled with idless Mongo notes and `mvn clean test` passed 47 tests; latest edits were not committed. The other branches' current merge status was not established here.
- The six topics align with assignment steps 1–6; this confirms scope, not that every related requirement is complete on `main`.