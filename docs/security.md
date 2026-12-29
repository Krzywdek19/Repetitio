# Security model

[SecurityConfiguration](../backend/src/main/java/pl/exceptionhandled/repetitio/configuration/SecurityConfiguration.java) defines the HTTP boundary. Use the [authentication specification](specifications/authentication.md) for request and response examples.

## Access and browser behavior

- The security chain is stateless. Form login, HTTP Basic, request caching and Spring's default logout are disabled. The public routes are health, CSRF bootstrap, registration, login and refresh. The rest of `/api/v1/**` requires an authenticated principal. Other routes are denied except for development documentation.
- A bearer JWT identifies the user through `sub`. Subject accesses use the owner ID. Note and card lookups join to the owning subject. Cross-account IDs and foreign source IDs produce the same resource error as absent IDs. See [ADR 0002](adr/0002-source-integrity.md).
- Every authentication POST, including register and login, requires the CSRF cookie and matching `X-XSRF-TOKEN` header. Read the token from the bootstrap response. The CSRF cookie is HttpOnly. Resource writes use the bearer header and do not authenticate by cookie.
- Both cookies use `SameSite=Strict` and HttpOnly. The refresh cookie is scoped to `/api/v1/auth`. The base configuration enables Secure. Local and test profiles permit HTTP. With `prod` active, insecure cookies and HTTP origins fail validation. Deploy behind HTTPS outside local development. Compose itself serves HTTP on loopback.
- Credentialed CORS accepts explicit origins only under `/api/**`. Allowed methods are GET, POST, PUT, DELETE and OPTIONS. Headers include Authorization, Content-Type, X-XSRF-TOKEN and Idempotency-Key. Retry-After is exposed. CORS permission does not override the browser's SameSite rules.
- Only `GET /actuator/health` is exposed for management and details are hidden. The local profile enables Springdoc. The chain allows Swagger and OpenAPI paths for local or test only when prod is absent. The test profile needs explicit Springdoc enablement to serve them.

## Passwords and input

[Argon2PasswordHasher](../backend/src/main/java/pl/exceptionhandled/repetitio/auth/adapter/out/security/Argon2PasswordHasher.java) uses Spring Security and Bouncy Castle for Argon2id with a fresh salt. [PasswordProperties](../backend/src/main/java/pl/exceptionhandled/repetitio/configuration/PasswordProperties.java) validates the following settings. Benchmark on the target hardware before changing them.

| Property under `app.password` | Default | Allowed |
| --- | ---: | --- |
| `memory` (KiB per operation) | 65536 | 65536–262144 |
| `iterations` | 3 | 3–10 |
| `parallelism` | 1 | 1–4 |
| `salt-length` (bytes) | 16 | 16–32 |
| `hash-length` (bytes) | 32 | 32–64 |
| `concurrency` (operations per JVM) | 2 | 1–8 |

Registration and login consume their rate budgets before hashing. A full semaphore returns 503 immediately. Unknown accounts still trigger a dummy hash verification. Invalid login credentials share one error. Duplicate registration returns 409 and can reveal that an email is registered.

[RequestSizeFilter](../backend/src/main/java/pl/exceptionhandled/repetitio/shared/adapter/in/web/RequestSizeFilter.java) checks the declared length and reads at most 262145 bytes to detect oversized streams. Multipart processing is disabled. Managed errors omit SQL, stack traces and submitted bodies. A validated [note document](specifications/notes.md) can contain text resembling markup. Render it as text and never inject it as HTML.

## Request limits

Defaults come from [application.yaml](../backend/src/main/resources/application.yaml). Each bucket starts a fixed window on its first request. Successful requests also consume the budget. Login checks the IP first, then the normalized email. Refresh resolves a known digest to its session before charging that session.

| Scope | Requests | Window | Environment overrides |
| --- | ---: | --- | --- |
| Login per account | 5 | 15 min | `LOGIN_ACCOUNT_LIMIT`, `LOGIN_ACCOUNT_WINDOW` |
| Login per IP | 30 | 5 min | `LOGIN_IP_LIMIT`, `LOGIN_IP_WINDOW` |
| Registration per IP | 5 | 1 hour | `REGISTRATION_IP_LIMIT`, `REGISTRATION_IP_WINDOW` |
| Refresh per session | 20 | 1 min | `REFRESH_SESSION_LIMIT`, `REFRESH_SESSION_WINDOW` |

The server uses the socket peer address and ignores forwarding headers. Many clients behind one proxy can share a budget. Limit keys contain a SHA-256 digest of the identity. Treat those identifiers as sensitive because emails and IP addresses can be guessed. [ADR 0005](adr/0005-redis-security.md) covers atomicity and availability.

## Access and refresh credentials

[JwtKeyConfiguration](../backend/src/main/java/pl/exceptionhandled/repetitio/auth/adapter/out/security/JwtKeyConfiguration.java) requires a matching EC P-256 pair in PEM files. The private key is PKCS#8 and the public key is X.509 SubjectPublicKeyInfo. Startup signs and verifies a challenge. The verifier selects ES256 only and checks signature, configured key ID, issuer, audience membership, timestamps and UUID-shaped `sub`, `jti` and `sid`. Expiry must follow issuance. Issuance more than 30 seconds in the future is rejected. Nimbus and Spring use the injected clock. There is one configured verification key, so replacing it can invalidate outstanding JWTs.

The server returns the access JWT in JSON. The refresh secret uses 32 random bytes, encoded as 43 unpadded base64url characters. PostgreSQL stores a SHA-256 digest, the session identifier and consumption time. The session expiry stays fixed through rotations. The [rotation decision](adr/0003-session-lifecycle.md) explains why replay must commit revocation before returning 401. No automatic cleanup job removes expired sessions.

## Logout and failure boundaries

[SessionService](../backend/src/main/java/pl/exceptionhandled/repetitio/auth/application/service/SessionService.java) writes the presented `jti` to Redis until its expiry, then revokes the owned PostgreSQL session identified by the JWT's `sid`. Successful logout clears the refresh cookie. Other access JWTs from the same session remain valid until expiry or individual revocation. A refresh replay also revokes refresh capability without denying every outstanding JWT.

There is no distributed transaction. If the database write fails after Redis succeeds, the presented access token can be denied while refresh remains active. Redis access failures during rate limiting, refresh availability checks or bearer revocation checks return 503. Losing Redis state before expiry can lose revocations. Compose configures persistent AOF, fsync on every write and no eviction.

## Secrets and database roles

[Local setup](../README.md) creates ignored development secrets. Use separate deployment credentials and read-only key mounts. Do not copy real values into documentation, logs, examples, reports or Git.

The [Compose initializer](../docker/postgres/initialize-roles.sh) creates separate migration and application logins on fresh volumes. Neither is a superuser. The migrator owns the public schema. Default grants permit runtime DML on tables. [Migration 009](../backend/src/main/resources/db/changelog/changes/009-runtime-privileges.sql) removes runtime access to Liquibase tables and removes UPDATE and DELETE on accepted reviews. Both logins still reach the backend process. Provisioning roles separately does not isolate a compromised backend process from the migration credentials.

The initializer sets a database-specific migrator setting to identify the runtime role. For pre-existing split-role databases configure it before starting migration 009. With the example role names, run this as an authorized administrator, then reconnect the migrator.

```sql
ALTER ROLE repetitio_migrator IN DATABASE repetitio SET repetitio.runtime_role TO 'repetitio_app';
```

With a combined login or missing setting, migration 009 leaves grants unchanged. For installations already past that migration, review role membership and explicitly revoke the same privileges as the schema owner. Verify effective grants with `has_table_privilege`. The trigger preventing review edits applies regardless of whether the runtime role was configured.

## Study data and retry safety

Every deck, queue, session, receipt and report is authorized through the subject owner. Identifiers are scoped to the deck. A valid UUID or retry key confers no access. Learning writes lock the owned deck row first. The local PostgreSQL lock wait limit is three seconds. Lock or query timeout returns a generic 503. Retry with the original attempt, body and key after an uncertain outcome. See [attempt semantics](specifications/learning.md#submit-a-grade).

The receipt and session items contain identifiers and evidence without card text. Only a current offer reads live content. The client cannot set schedule, ownership or timestamps. Deleting a card removes its active projection. Accepted observations and retry bindings remain for the lifetime of the history and prevent deletion of the corresponding deck and subject. There is no account-erasure workflow. Plan retention and erasure before offering account deletion.

## Planning evidence

Planning endpoints inherit the bearer, request size, owner and error boundaries. Resolve the deck before reading a revision, including retries. Compare the goal ID only within that deck. The revision digest detects stale input and grants no access. Server timestamps constrain client claims but a user can still misreport their own time. Use only plausible measurements for estimates. Keep raw values out of logs. Migration 010 restricts the configured runtime role to SELECT and INSERT on planning_history. Check effective grants on reused volumes as for 009. A trigger also rejects updates and deletes.
