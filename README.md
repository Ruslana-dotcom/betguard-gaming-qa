# BetGuard QA

API tests for the wallet and responsible gaming rules of a made-up gaming platform.

A self-excluded player getting into a game, or a deposit limit that does not hold, is a regulatory problem. These rules get negative tests, and the ledger has to add up to the balance.

**Stack:** Java 17, TestNG, RestAssured, Allure, PostgreSQL, Postman

## What is tested

| Scenario | Expected result |
|---|---|
| Wallet ledger | Entries add up to the balance |
| Deposit above the limit | 422, balance unchanged |
| Deposit equal to the limit | 201 |
| Eligible player starts a session | 201 `ACTIVE` |
| Self-excluded player starts a session | 403 |

## Run

You need JDK 17+ and Maven 3.9+.

```bash
mvn clean test
```

There is no real product behind this project. The tests start a small in-memory fake of the API (`FakeGamingApi`), so they work right after cloning. A green run shows how the tests are built, not the quality of a real system.

To run the same tests against another environment with the same API and test data:

```bash
mvn clean test -DbaseUrl=https://your-test-env
```

To open the Allure report:

```bash
mvn allure:serve
```

## Project layout

```
src/test/java/portfolio/
  api/    tests and shared request setup
  stub/   fake API
db/       schema and seed data for the local database
sql/      queries for investigating data issues
postman/  manual smoke requests
```

## Database and Postman

The SQL part is a separate sandbox: the fake API does not write to it.

```bash
docker compose up -d
docker compose exec -T postgres psql -U qa_runner -d qa_sandbox < sql/checks.sql
```

For Postman, start the fake API and import `postman/collection.json`:

```bash
java src/test/java/portfolio/stub/FakeGamingApi.java
```

## Not covered yet

- Daily and monthly limits (the fake only limits a single deposit)
- Self-exclusion while a session is already open
- Session timeouts and reality checks
