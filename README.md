# Repetitio

Repetitio combines a Java 21 REST backend and React browser client for private study materials. A learner organizes subjects, writes and searches structured notes, and creates flashcards with optional note sources. Independent decks support SM-2 and FSRS-6, study sessions, retry-safe reviews, observed statistics and [adaptive learning](docs/specifications/planning.md#http-contract). See [product scope](docs/product.md).

## Browser development

Start the local backend using [Compose](#local-startup) at the repository root. Keep the existing environment and volumes on an upgrade. For a fresh developer setup use the local profile and generated secrets below. Run the client independently with Node 24 and npm.

```sh
cd frontend
npm ci
npm run dev
```

Open [localhost:3000](http://localhost:3000). The default API origin is http://localhost:8080. For a custom host port set VITE_API_ORIGIN in frontend/.env.local to the API origin without a trailing slash. Only public values belong in Vite configuration. Match the exact client origin in CORS_ALLOWED_ORIGINS. Keep the same host name for both applications so Strict cookies work. Production requires HTTPS and SPA fallback routing. The Vite development server is for local work.

Run `npm run lint`, `npm test` and `npm run build` in frontend/. For [isolated browser tests](docs/testing-strategy.md#browser-checks) use a separate Compose project. See the [integration guide](docs/specifications/walkthrough.md#browser-integration).

## Upgrading the backend

Back up the database and stop **all older writers** before migrations 013 and 014. Migration 013 requires planned selections in the initial session insert. Migration 014 renames both review tables in place. Old SQL clients must switch to `review_schedules` and `review_logs` before restarting. Allow a maintenance window for validation and exclusive locks. If a lock times out, drain competing transactions and retry Liquibase. Do not edit old changesets or recreate volumes. Verify grants and existing review counts before reopening traffic.

## Study a deck

For adaptive study, configure the deck's planning settings, optionally add a goal and read the plan. Open its revision through the planning sessions endpoint and resume through the normal learning API. The manual path below remains available during pause. [Synthetic results](docs/simulations.md) describe tradeoffs and limits.

1. Authenticate and create a subject using the [walkthrough](docs/specifications/walkthrough.md). Find the default deck with `GET /api/v1/subjects/{id}/decks` or [create another](docs/specifications/flashcards.md#decks).
2. Add cards. Compare algorithms with `GET /api/v1/learning/algorithms`. Read the chosen deck's settings version.
3. [Open a session](docs/specifications/learning.md#queue-and-session-lifecycle), GET its current offer and submit a rating. Reuse the same key and attempt for a network retry. Fetch a fresh offer after success.

Existing installations should schedule a write pause for [migration 004](docs/domain-model.md#transition-from-subject-owned-cards). It backfills all cards in a transaction.

## Documentation

| If you need to… | Read |
| --- | --- |
| Understand what exists and what remains open | [Product](docs/product.md) · [Roadmap](docs/roadmap.md) |
| Track Learning Foundation implementation | [Learning plan](docs/iteration-2.md) · [Study sessions](docs/specifications/learning.md) · [Planning and analytics](docs/specifications/planning.md) · [SM-2 and FSRS examples](docs/specifications/scheduling.md) |
| Trace a request or find the responsible module | [Architecture](docs/architecture.md) · [Decision records](docs/adr/README.md) |
| Check ownership, relationships or deletion rules | [Domain model](docs/domain-model.md) |
| Integrate with the API | [Feature specifications](docs/specifications/README.md) · [curl walkthrough](docs/specifications/walkthrough.md) |
| Review authentication and operational risks | [Security](docs/security.md) |
| Make and verify a change | [Coding standards](docs/coding-standards.md) · [Testing strategy](docs/testing-strategy.md) |

The [POM](backend/pom.xml) selects Spring Boot 4.2.0, MVC, Spring Security, Spring Data JPA, Liquibase and Redis. The [Maven Wrapper](backend/.mvn/wrapper/maven-wrapper.properties) supplies Maven 3.10.2.

### Check your checkout

The [Compose configuration](compose.yaml) and [test fixtures](backend/src/test/java/pl/exceptionhandled/repetitio/TestcontainersConfiguration.java) use PostgreSQL 17.12 and Redis 7.4.11. The backend pins embedded Tomcat 11.0.29. Compose requires separate administrator, migration and runtime credentials. The initializer runs only on an empty PostgreSQL volume. If upgrading an existing deployment, review [role setup before migration 009](docs/security.md#secrets-and-database-roles).

## Local startup

Use Docker with the Compose plugin and a running Linux container engine. The image build supplies Java. For running Maven on the host, install JDK 21. Run Compose and credential scripts from the repository root.

To validate the Compose template without starting services or creating credentials, run `docker compose --env-file .env.example config --quiet`. Never use the placeholder passwords to start the stack.

### 1. Prepare development credentials once

If you already have `.env` and both files under `secrets/`, keep them. On a fresh checkout with the initialization script, run this in PowerShell 7.2 or newer.

```powershell
.\scripts\Initialize-LocalEnvironment.ps1
```

The script generates separate random passwords and calls [New-DevelopmentKeys.ps1](scripts/New-DevelopmentKeys.ps1) when needed. It refuses to overwrite an existing `.env`.

For manual setup, copy [.env.example](.env.example) to `.env`, choose a database username and replace every password placeholder with an independently generated secret. Give the migration role a distinct username. For the keys, run `.\scripts\New-DevelopmentKeys.ps1` or use OpenSSL in a fresh directory.

```bash
umask 077
mkdir -p secrets
openssl genpkey -algorithm EC -pkeyopt ec_paramgen_curve:P-256 -out secrets/jwt-private.pem
openssl pkey -in secrets/jwt-private.pem -pubout -out secrets/jwt-public.pem
```

Keep the files private and readable by the runtime user. Use different secrets outside development. Neither `.env` nor `secrets/` belongs in Git.

### 2. Start and inspect the services

```sh
docker compose config --quiet
docker compose up --build -d
docker compose ps
curl --fail http://127.0.0.1:8080/actuator/health
```

Wait for the services to become healthy before the HTTP request. Expect `{"status":"UP"}`. Only the backend is published on loopback. PostgreSQL and Redis keep data in named volumes. Use `docker compose down` to stop the stack without deleting those volumes.

### 3. Try the API

Use the [local walkthrough](docs/specifications/walkthrough.md) to register, sign in, create materials, rotate credentials and sign out. Start with `GET /api/v1/auth/csrf` and preserve cookies for authentication POSTs.

With `local` active, the configured URLs are [Swagger UI](http://127.0.0.1:8080/swagger-ui.html) and [OpenAPI JSON](http://127.0.0.1:8080/v3/api-docs). The [feature specifications](docs/specifications/README.md) also document the error contract. Production defaults disable both documentation endpoints.

## Runtime settings

[Application defaults](backend/src/main/resources/application.yaml) and [Compose](compose.yaml) have different responsibilities. Compose reads `.env` for interpolation and passes the variables listed under each service's `environment`. A JVM started directly needs its variables in the process environment or IDE configuration.

| Setting | Meaning |
| --- | --- |
| `SPRING_PROFILES_ACTIVE`, `APP_PORT` | The example selects `local`. Compose otherwise defaults to `prod`. The host HTTP port defaults to 8080. |
| `DB_HOST`, `DB_PORT`, `DB_NAME` | Direct JVM defaults are `localhost`, `5432` and `repetitio`. Compose uses `postgres` internally. |
| `DB_USERNAME`, `DB_PASSWORD` | Application database login. |
| `DB_ADMIN_PASSWORD` | PostgreSQL bootstrap credential used only by the Compose database service. |
| `DB_MIGRATION_USERNAME`, `DB_MIGRATION_PASSWORD` | Separate Liquibase login in the role-based Compose setup. Direct JVM settings fall back to the datasource credentials. |
| `REDIS_HOST`, `REDIS_PORT`, `REDIS_PASSWORD` | Direct JVM defaults to `localhost:6379` and needs a password. Compose uses `redis` internally. |
| `JWT_PRIVATE_KEY_PATH`, `JWT_PUBLIC_KEY_PATH` | Host PEM paths. Compose mounts the key files read-only under `/run/secrets`. |
| `JWT_KEY_ID`, `JWT_ISSUER`, `JWT_AUDIENCE` | Set a key ID. Compose defaults to `local-1`. Issuer and audience default to `repetitio` and `repetitio-api`. |
| `JWT_ACCESS_TOKEN_TTL`, `JWT_REFRESH_TOKEN_TTL` | Defaults are `15m` and `7d`. Accepted ranges are 1 second to 1 day and 1 second to 30 days respectively. |
| `CORS_ALLOWED_ORIGINS` | Comma-separated explicit origins. The example uses `http://localhost:3000`. Compose defaults to `https://localhost:3000` if unset or empty. |

See [security settings](docs/security.md) for rate-limit overrides, Argon2 parameters, cookie policy and revocation. Extra settings must reach the backend process to take effect.

## Development and verification

Run all Maven commands from `backend/`. Keep `.env`, `secrets/`, Compose and provisioning scripts at the repository root. See the [monorepo plan](docs/iteration-4.md). The client has its own `npm ci` and `npm run build` in `frontend/`.

For a host JVM, provide reachable PostgreSQL and Redis instances and set the variables above, including the key paths. The standard Compose stack does not expose database or Redis ports to the host. Run `.\mvnw.cmd spring-boot:run` on Windows or `sh ./mvnw spring-boot:run` on Unix.

Liquibase applies [ordered changesets](backend/src/main/resources/db/changelog/db.changelog-master.yaml) at startup. Hibernate validates the resulting schema. Add new changesets for schema changes. The PostgreSQL role initialization script runs only when creating a fresh data directory.

Run `.\mvnw.cmd -B clean verify` on Windows or `sh ./mvnw -B clean verify` on Unix with Docker running. The Dockerfile skips tests during packaging. See [testing strategy](docs/testing-strategy.md) for targeted tests, Docker requirements and reports.

## Troubleshooting

| Symptom | First check |
| --- | --- |
| Authentication POST returns 403 | Preserve the CSRF cookie and matching header. Use the same host for bootstrap and subsequent calls. |
| Startup rejects JWT keys | Confirm both mounted files are readable, in the expected PEM formats and from the same P-256 pair. |
| Database login fails after editing `.env` | Existing volumes retain their roles and passwords. Reconcile those credentials with the database before retrying. |
| Testcontainers cannot find Docker | Check `docker info` and the selected Linux engine. The context smoke test also needs Docker. |
| Protected requests return 503 | Check Redis health, database contention and password-hashing capacity. See the [failure boundaries](docs/security.md#logout-and-failure-boundaries). |

See [AGENTS.md](AGENTS.md) for the repository workflow. To resume work, read the [project status](PROJECT_STATUS.md) and [backlog](BACKLOG.md). The [changelog](CHANGELOG.md) summarizes completed work.
