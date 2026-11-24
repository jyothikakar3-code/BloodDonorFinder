# MySQL Verification

MySQL verification is opt-in. Normal Maven tests use H2 in MySQL compatibility mode and do **not** establish a real MySQL connection.

## Prerequisites

Start MySQL 8.0+ and create a disposable database and restricted test user. Export credentials without placing a password in source control:

```sh
export DB_URL='jdbc:mysql://localhost:3306/blood_donor_finder_integration?serverTimezone=UTC'
export DB_USERNAME='blood_donor_test'
export DB_PASSWORD='replace-with-your-secret'
export RUN_MYSQL_INTEGRATION=true
```

Run the real-database test with Java 25:

```sh
mvn -Dtest=MySqlIntegrationTests test
```

The test runs Flyway V1–V3, validates Hibernate mappings, persists an account with a BCrypt password, and confirms the migrated account-status field. It targets a disposable database.

## Verification status

**Not verified in this environment.** The Phase 7 inspection found no `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, or `RUN_MYSQL_INTEGRATION` environment variables; no MySQL client; and no listener reachable at `localhost:3306`. Consequently, no MySQL migrations or MySQL integration tests were executed.

To complete verification, provide a reachable disposable MySQL 8.0+ database, set the four environment variables above, then run:

```sh
mvn -Dtest=MySqlIntegrationTests test
```

Record the MySQL server version and the Surefire result. A successful run will verify Flyway V1–V3, Hibernate schema validation, account persistence, BCrypt data, and the V3 account-status mapping. The existing test does not yet cover MySQL-specific rollback or concurrent donation locking; those checks require the same supplied database and should be run only after the base integration test passes.

Do not treat H2 compatibility tests as real MySQL verification.
