# Repetitio

A learning materials backend being implemented as a modular Spring Boot application.

Current foundation: Java 21, Spring Boot 4.2.0, Maven Wrapper 3.10.2, PostgreSQL, Redis, JPA, Liquibase and Spring Security. Business functionality is under development.

## Development

Install JDK 21 and Docker with the Compose plugin. On Windows run `mvnw.cmd -B test-compile`; on Unix run `./mvnw -B test-compile`. Integration tests require Docker. Runtime setup and API instructions will be added alongside verified implementation.

Agent handoff documents are local and intentionally ignored. README.md is tracked. Never store credentials or private keys in source control.

## Infrastructure configuration

Copy `.env.example` to `.env` and replace placeholder credentials. Compose binds only the backend to loopback; PostgreSQL and Redis have no host ports. PostgreSQL uses a persistent volume; Redis uses AOF with fsync on every write and no eviction to preserve revocations. Do not remove these volumes to restart services.

`docker compose --env-file .env.example config --quiet` validates the template without starting services. The backend requires mounted signing keys and the database migrations delivered in subsequent implementation steps. Use `SPRING_PROFILES_ACTIVE=local` for local Swagger support; production defaults disable Swagger. Forwarding headers are ignored; trusted proxy support requires a deliberate deployment configuration.

The runtime container skips test execution during image assembly; run the full Maven verification before building an image. Integration tests use PostgreSQL 17.7 and Redis 7.4.7, matching Compose.

## Database migrations and verification

Liquibase applies versioned SQL changesets from `src/main/resources/db/changelog/db.changelog-master.yaml` on startup. Hibernate validates mappings; Open Session in View is disabled. Never edit a deployed changeset. Add a new changeset for subsequent schema changes.

Run `mvnw.cmd -B verify` (Unix: `./mvnw -B verify`) with Docker running. Surefire runs tests and Failsafe runs `*IT` integration tests. PostgreSQL and Redis are actual temporary containers. The Boot-managed Jupiter version is used; no H2 substitution or Docker-based test skipping is configured.

Argon2id uses Spring Security's encoder with Bouncy Castle 1.87 (the provider is not managed by the Boot BOM). Initial cost: 64 MiB, 3 iterations, parallelism 1, 16-byte salt, 32-byte output. Two hashes may run concurrently per instance; saturation returns 503. These are configurable using APP_PASSWORD_MEMORY, APP_PASSWORD_ITERATIONS, APP_PASSWORD_PARALLELISM, APP_PASSWORD_SALT_LENGTH, APP_PASSWORD_HASH_LENGTH and APP_PASSWORD_CONCURRENCY within validated bounds. A local integration measurement took about 1.34 seconds for registration plus verification; benchmark the actual deployment before tuning.

## Development signing keys and authentication

Generate a P-256 key pair with PowerShell 7: `./scripts/New-DevelopmentKeys.ps1`. The script refuses to overwrite existing keys. Alternatively use OpenSSL:

```sh
mkdir -p secrets
openssl genpkey -algorithm EC -pkeyopt ec_paramgen_curve:P-256 -out secrets/jwt-private.pem
openssl pkey -in secrets/jwt-private.pem -pubout -out secrets/jwt-public.pem
chmod 600 secrets/jwt-private.pem
```

Set JWT_PRIVATE_KEY_PATH, JWT_PUBLIC_KEY_PATH and JWT_KEY_ID. JWT_ISSUER defaults to repetitio, JWT_AUDIENCE to repetitio-api, JWT_ACCESS_TOKEN_TTL to 15m and JWT_REFRESH_TOKEN_TTL to 7d. Missing keys or mismatched/non-P-256 key pairs fail startup. Never reuse development keys in production. Restrict key file permissions to the runtime user.

GET `/api/v1/auth/csrf` first, preserving cookies. Send its `token` as `X-XSRF-TOKEN` on every authentication POST. Register/login with JSON `{"email":"you@example.com","password":"a sufficiently long passphrase"}`. Use the returned accessToken as `Authorization: Bearer ...` for GET `/api/v1/users/me` and resource endpoints. Production refresh/CSRF cookies require HTTPS; local profile permits HTTP for development. CORS_ALLOWED_ORIGINS is a comma-separated list of explicit origins; empty disables cross-origin access. No forwarding headers are trusted.
