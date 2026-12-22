# LogSentinel

LogSentinel is a security incident reporting application (EMSI project #27,
*Signalement d'incidents de sécurité*). It imports SSH and web server logs,
runs detection rules on every line, opens incident tickets automatically,
assigns them to analysts, and follows each incident through an audited
investigation workflow up to its resolution.

It is a Jakarta EE web application (Servlet 6, JSP/JSTL) with JPA/Hibernate on
PostgreSQL, packaged as a war and served by Tomcat 10.1.

## Quick start (demo)

Requirements: Docker Desktop or Docker Engine with Docker Compose. Nothing else
is needed: the image builds the application with JDK 17 and Maven.

```powershell
Copy-Item .env.example .env
docker compose --profile app up -d --build --wait
```

Open <http://localhost:8080> and sign in with a demo account:

| Account | Password | Role |
|---|---|---|
| `demo.admin` | `Admin#Demo2026` | Administrator |
| `sara.analyst` | `Analyst#Demo2026` | Analyst |
| `youssef.analyst` | `Analyst#Demo2026` | Analyst |
| `karim.analyst` | `Analyst#Demo2026` | Analyst |
| `nadia.analyst` | `Analyst#Demo2026` | Analyst, disabled (sign-in refused) |

The demo data set (`src/main/resources/db/demo/V2__seed_demo_data.sql`) adds
these accounts, six detection rules, twelve incidents in every status with
their events, notes and history, and two weeks of ordinary log traffic. All
dates are relative to the moment it is loaded, so the dashboard shows recent
activity.

> These passwords are public. The demo data is loaded only when
> `LOGSENTINEL_DEMO_DATA=true` (the Compose default for the `app` profile).
> Set `LOGSENTINEL_DEMO_DATA=false` for any real installation.

### Try the detection engine

1. Sign in as `demo.admin` and open **Import logs**.
2. Import `samples/auth.log` with the format **SSH authentication log**. It
   holds an SSH brute force (seven failed logins in two minutes from
   `198.51.100.23`) and a login attempt from the known malicious address
   `203.0.113.66`.
3. Import `samples/access.log` with the format **Apache / Nginx access log**.
   It holds WordPress login probing, a `.env` probe and a path traversal to
   `/etc/passwd`.
4. Open **Incidents**: each attack opened an incident, assigned to the least
   loaded analyst. Repeated hits from the same source within the rule's time
   window are grouped into the same incident.
5. Sign in as the assigned analyst, move the incident to **IN_PROGRESS**, add an
   investigation note and resolve it. A CRITICAL incident must first be moved
   to **UNDER_REVIEW** by an administrator.

Stop everything with `docker compose --profile app down`. Add `--volumes` to
delete the database as well; the demo data is loaded again on the next start.

## Local development with containerized Tomcat

This profile runs PostgreSQL and the official Tomcat 10.1 image without building
the LogSentinel application image. Build the WAR locally first, using IntelliJ's
Maven tool window (`package`) or:

```powershell
mvn --batch-mode -DskipTests package
```

Then start the development services:

```powershell
docker compose --profile dev up -d --wait
```

Open <http://localhost:8080>. The WAR is mounted as `ROOT.war`, so the app is
deployed at `/`. Port `5005` is bound only to localhost for IntelliJ remote
debugging; create a **Remote JVM Debug** configuration for `localhost:5005`.
The development profile does not compile source code or build an application
image. After code changes, rebuild the WAR and recreate the Tomcat service:

```powershell
mvn --batch-mode -DskipTests package
docker compose --profile dev up -d --force-recreate logsentinel-tomcat
```

Use the `dev` profile instead of the `app` profile; both use host port `8080`.
Stop only Tomcat while leaving PostgreSQL running with
`docker compose --profile dev stop logsentinel-tomcat`.

### Optional Ollama incident triage

The incident detail page has an **AI-assisted triage** action. It sends a
bounded incident summary and up to 20 event descriptions to your configured
Ollama instance, then displays a generated summary and read-only investigation
suggestions. It is on demand, does not change or save incidents, and is not
required for normal detection or incident workflows. Review all suggestions;
model output can be inaccurate. Incident descriptions and event data are sent
to Ollama, so use only a local or otherwise trusted endpoint.

For the development profile, install and start Ollama on the host, then pull
the default model:

```powershell
ollama pull llama3.2:3b
```

The Tomcat container uses `http://host.docker.internal:11434` by default.
Configure `OLLAMA_BASE_URL` and `OLLAMA_MODEL` in `.env` to use another
reachable Ollama endpoint/model. If Ollama is unavailable or the model has not
been pulled, the rest of the application continues to work and triage shows an
error when requested. If the Tomcat container cannot reach Ollama on Windows,
configure Ollama's `OLLAMA_HOST` to listen on a host interface reachable from
Docker Desktop, then restart Ollama. Binding to `0.0.0.0` exposes the service on
all network interfaces; restrict access with Windows Firewall and do not expose
port `11434` to untrusted networks.

## Features

| Requirement | Implementation |
|---|---|
| Authentication and roles | Sign-in with BCrypt password hashes; `ADMIN` and `ANALYST` roles checked by filters and again by every service |
| CRUD on the core entities | Users, detection rules, incidents, investigation notes, security logs (import, search, delete) |
| Business rules | Log parsing, rule engine (threshold count, blocked IP, sensitive URL), automatic incident creation and grouping, assignment to the least loaded analyst, status workflow with an audit history |
| Dashboard | Key figures and charts (incidents per day, by status, by severity, top source IPs, most triggered rules, logs by type), scoped to the analyst's own incidents |
| Search and filters | Incidents by status, severity, analyst, IP, text and dates; logs by type, severity, IP, text and dates |
| Export | Incidents and logs as CSV or PDF, with the filters of the list page |
| Validation and errors | Bean Validation on entities and forms; error pages for 400, 403, 404, 409 and 500 without internal details |
| Demo data | Optional seed migration and sample log files |
| AI-assisted triage | Optional local Ollama summaries and read-only investigation suggestions on incident details |

Incident workflow: `OPEN` → `IN_PROGRESS` → `RESOLVED`. A `CRITICAL` incident
goes `IN_PROGRESS` → `UNDER_REVIEW` (administrator) → `RESOLVED`. An incident
can only be resolved once it has an investigation note; notes become read-only
after resolution.

Security measures: CSRF tokens on every form, session id renewed at sign-in,
`HttpOnly` and `SameSite=Lax` session cookie, strict Content-Security-Policy
(no inline scripts, Chart.js served by the application), escaped output in
every view, identical answers for unknown users and wrong passwords, and
CSV exports protected against formula injection. Set `<secure>true</secure>` in
`src/main/webapp/WEB-INF/web.xml` when the application is served over HTTPS.

## Architecture

```
src/main/java/ma/emsi/logsentinel
├── model        JPA entities and enums (AppUser, Role, DetectionRule, SecurityLog,
│                SecurityEvent, Incident, IncidentHistory, InvestigationNote)
├── dao          DAO interfaces and JPA implementations, dashboard statistics
├── parser       SSH (syslog/ISO) and Apache/Nginx log line parsers
├── detection    Rule evaluators, one per rule type
├── service      Business rules: detection engine, incidents, notes, rules,
│                users, authentication, dashboard; form DTOs
├── export       CSV and PDF exporters
├── persistence  Flyway migrations and the JPA persistence unit
├── util         Validation, permissions, filters, pagination
└── web          Startup listener, filters (security headers, errors,
                 authentication, CSRF, admin area) and servlets
src/main/webapp  JSP/JSTL views, CSS and JavaScript
src/main/resources/db/migration  Schema migrations (Flyway)
src/main/resources/db/demo       Demonstration data (optional)
samples/         Log files for the import demo
```

Layers call downward only: servlets → services → DAOs → JPA. Services check
permissions and business rules, so they stay correct whatever calls them.

Tech stack: Java 17, Jakarta Servlet 6.0, JSP 3.1 and JSTL 3.0, Tomcat 10.1,
Hibernate ORM 6.6, Hibernate Validator 8, PostgreSQL 16, Flyway 10, jBCrypt,
OpenPDF, Chart.js 4, JUnit 5 and Mockito.

## Configuration

The application reads environment variables (Compose takes them from `.env`):

| Variable | Default | Purpose |
|---|---|---|
| `DATABASE_URL` | set by Compose | `postgresql://user:password@host:port/database` |
| `LOGSENTINEL_DEMO_DATA` | `true` with Compose | Load the demo data set once |
| `LOGSENTINEL_ADMIN_USERNAME` | `admin` | First administrator, created at startup only when no active administrator exists |
| `LOGSENTINEL_ADMIN_EMAIL` | `admin@logsentinel.local` | Its email |
| `LOGSENTINEL_ADMIN_PASSWORD` | empty | Its password (at least 8 characters); empty means no account is created |
| `LOGSENTINEL_HTTP_PORT` | `8080` | Port of the web application |
| `POSTGRES_USER`, `POSTGRES_PASSWORD`, `POSTGRES_DB`, `POSTGRES_PORT` | development values | PostgreSQL container |

Flyway applies the schema migrations from `src/main/resources/db/migration` at
startup and Hibernate only validates the schema. The demo data has its own
history table (`flyway_demo_history`), so turning it on or off never affects the
schema history. Migration `V1` is for an empty database: back up and reconcile
an existing database before pointing the application at it.

## Development

Requirements: Java 17, Maven 3.8 or later, Docker.

1. Start PostgreSQL only:

   ```powershell
   Copy-Item .env.example .env
   docker compose up -d --wait
   ```

   If another PostgreSQL already uses port `5432`, change `POSTGRES_PORT` in
   `.env` and the port in `DATABASE_URL` to match.

2. Run the formatting check and the tests, including the PostgreSQL integration
   tests:

   ```powershell
   $env:DATABASE_URL = "postgresql://logsentinel_user:logsentinel_pass@localhost:5432/logsentinel"
   $env:LOGSENTINEL_TEST_DATABASE = "true"
   mvn --batch-mode spotless:check verify
   Remove-Item Env:DATABASE_URL
   Remove-Item Env:LOGSENTINEL_TEST_DATABASE
   ```

   Without `LOGSENTINEL_TEST_DATABASE=true` the database tests are skipped. They
   write test data, including the demo data set, into the database they use.
   Apply the code style with `mvn spotless:apply` (google-java-format, AOSP
   style). The formatter needs JDK 17 to 21; with a newer JDK, run Maven in
   Docker:

   ```powershell
   docker run --rm -v "${PWD}:/workspace" -v "$env:USERPROFILE\.m2:/root/.m2" -w /workspace maven:3.9-eclipse-temurin-17 mvn --batch-mode spotless:apply verify
   ```

3. Rebuild and redeploy the application after a change:

   ```powershell
   docker compose --profile app up -d --build --wait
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
