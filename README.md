# LogSentinel

LogSentinel is a Java 17 and Maven project for monitoring and managing logs. It
uses PostgreSQL with Hibernate/JPA and applies schema migrations with Flyway.

## Requirements

- Java 17
- Maven 3.8 or later
- Docker Desktop or Docker Engine with Docker Compose

## Local setup

1. Copy the example environment file:

   ```powershell
   Copy-Item .env.example .env
   ```

2. Start PostgreSQL and wait for its health check:

   ```powershell
   docker compose up -d --wait
   docker compose ps
   ```

   Compose creates a persistent volume named `logsentinel_pgdata`. The
   development defaults are `logsentinel_user` / `logsentinel_pass` and the
   `logsentinel` database on port `5432`. Change the values in `.env` if needed.
   Do not use these development credentials for a shared or production
   database.

   If you already have PostgreSQL running on host port `5432`, do not start a
   second container on that port. Stop the other container yourself, or change
   `POSTGRES_PORT` in `.env` and update the port in `DATABASE_URL` to match.

3. Set the database URL in the current PowerShell session and run the test
   suite, including the opt-in PostgreSQL migration and JPA integration test:

   ```powershell
   $env:DATABASE_URL = "postgresql://logsentinel_user:logsentinel_pass@localhost:5432/logsentinel"
   $env:LOGSENTINEL_TEST_DATABASE = "true"
   mvn --batch-mode spotless:check verify
   Remove-Item Env:DATABASE_URL
   Remove-Item Env:LOGSENTINEL_TEST_DATABASE
   ```

   The Java process reads environment variables; it does not automatically
   load `.env`. Set `DATABASE_URL` in your shell as shown, using the values
   configured in `.env`. Percent-encode reserved characters in URL credentials.
   Flyway applies versioned migrations from `src/main/resources/db/migration`;
   Hibernate validates the resulting schema and does not create or update it.
   The application should create one `JpaPersistence` with
   `JpaPersistence.fromEnvironment()`, share it with its JPA DAOs, and close it
   when shutting down. This call runs Flyway before creating the Hibernate
   `EntityManagerFactory`.

   Migration `V1` is for an empty database. If a database already contains
   application tables or data, back it up and reconcile or baseline its schema
   before starting the application; do not apply `V1` blindly.

4. Stop the Compose service when finished:

   ```powershell
   docker compose down
   ```

   To remove the database and all its data as well:

   ```powershell
   docker compose down --volumes
   ```

## Trunk-based development

- `main` is the shared, protected branch. Do not commit work directly to it.
- Create a short-lived branch from the latest `main` for one focused change:

  ```powershell
  git switch main
  git pull --ff-only origin main
  git switch -c feat/short-description
  ```

  Use `fix/short-description` for a bug fix.
- Make small commits, run the formatting check and tests, then push the branch:

  ```powershell
  mvn --batch-mode spotless:check verify
  git push -u origin feat/short-description
  ```

- Open a pull request targeting `main`, complete the PR template, and request a
  review. Keep the branch current with `main` before merging.
- Merge only after required reviews and the CI workflow pass. Delete the
  short-lived branch after the merge.

Repository administrators should protect `main` in GitHub settings and require
pull requests, reviews, and the CI status check before merging. The CI workflow
runs formatting checks and tests against PostgreSQL for pushes and pull
requests targeting `main`.
