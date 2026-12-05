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

## Run the web application

LogSentinel is a Jakarta EE web application (Servlet 6, JSP/JSTL) packaged as a
war and served by Tomcat 10.1. Docker Compose builds it with JDK 17 and starts it
next to PostgreSQL:

1. In `.env`, set `LOGSENTINEL_ADMIN_PASSWORD` (at least 8 characters). On an
   empty database the application creates the first administrator,
   `LOGSENTINEL_ADMIN_USERNAME` (default `admin`), with this password. It never
   changes an existing account.

2. Build and start the application:

   ```powershell
   docker compose --profile app up -d --build --wait
   ```

3. Open <http://localhost:8080> and sign in. Change `LOGSENTINEL_HTTP_PORT` in
   `.env` if port 8080 is taken.

After a code change, run the same command again to rebuild and redeploy. Stop
everything with `docker compose --profile app down`.

Roles:

- **ADMIN** manages accounts (`/admin/users`), detection rules, log imports and
  every incident.
- **ANALYST** sees and works on the incidents assigned to them, and reads logs
  and rules.

Security: passwords are hashed with BCrypt, every form carries a CSRF token,
the session cookie is `HttpOnly` and `SameSite=Lax`, and responses send a
strict Content-Security-Policy. Set `<secure>true</secure>` in
`src/main/webapp/WEB-INF/web.xml` when serving over HTTPS.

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
