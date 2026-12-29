# Accounts and sessions

**Implemented** · An anonymous client can create an account or start a session. Registration does not sign the user in. An authenticated client can inspect its own account and sign out.

[Shared HTTP conventions and errors](README.md) apply. These operations have no path or query parameters.

| Method | Path | Authorization and input | Success |
| --- | --- | --- | --- |
| GET | `/api/v1/auth/csrf` | Public, no body | 200, CSRF response and cookie |
| POST | `/api/v1/auth/register` | CSRF and credentials | 201, account |
| POST | `/api/v1/auth/login` | CSRF and credentials | 200, access response and refresh cookie |
| GET | `/api/v1/users/me` | Bearer, no body | 200, current account |
| POST | `/api/v1/auth/refresh` | CSRF and `refresh_token` cookie, no body | 200, replacement access response and refresh cookie |
| POST | `/api/v1/auth/logout` | CSRF and bearer, no body | 204, expires the refresh cookie |

## Bootstrap and credentials

Bootstrap takes no query parameters. For browser requests use credentials mode `include` on bootstrap and authentication POSTs. Let the browser manage both HttpOnly cookies. Serialize refresh calls per session and replace the access token after rotation. Never replay a refresh with the previous cookie. A failed or ambiguous rotation can require a new login.

Preserve the `XSRF-TOKEN` cookie from the bootstrap request. For each authentication POST, send the header named by `headerName` with the returned `token` and include that cookie. A missing or mismatched pair produces 403. The token can be read from JSON even though the cookie is HttpOnly.

```json
{"headerName":"X-XSRF-TOKEN","token":"<csrf-token>"}
```

Registration and login use the same request shape.

```json
{"email":"learner@example.test","password":"<private passphrase>"}
```

Email is required, at most 254 characters, and subject to Bean Validation and the domain's email check. Submit it without surrounding whitespace. The domain strips whitespace and lowercases with `Locale.ROOT`. Password length is 15–128 Java string units. Spaces and punctuation are preserved.

## Responses and acceptance cases

Registration and `users/me` return only account identity and creation time.

```json
{"id":"11111111-1111-4111-8111-111111111111","email":"learner@example.test","createdAt":"2026-01-01T10:00:00Z"}
```

Login and refresh return access credentials. Save the new cookie from each response. The refresh secret never appears in this JSON.

```json
{"accessToken":"<signed-jwt>","tokenType":"Bearer","expiresAt":"2026-01-01T10:15:00Z"}
```

- A duplicate normalized address returns 409. A wrong password and an unknown account both return 401 for a well-formed login.
- Refresh requires no valid access JWT. Omit an expired Authorization header because the security filter can reject it before the endpoint runs.
- Serialize refresh calls. Replay of a consumed token from an active session returns 401 and revokes that refresh family, including its newest credential. Sign in again after reuse. See [ADR 0003](../adr/0003-session-lifecycle.md).
- Logout identifies the session from the bearer JWT. Its refresh cookie need not be presented to select it. See [revocation scope](../security.md#logout-and-failure-boundaries).
- Registration, login and refresh can return 429. Inspect [rate limits](../security.md#request-limits) before retrying.

[AccountController](../../backend/src/main/java/pl/exceptionhandled/repetitio/auth/adapter/in/web/AccountController.java) and [SessionController](../../backend/src/main/java/pl/exceptionhandled/repetitio/auth/adapter/in/web/SessionController.java) define the HTTP contract. [SecurityIT](../../backend/src/test/java/pl/exceptionhandled/repetitio/SecurityIT.java) exercises HTTP authentication. [RefreshSessionIT](../../backend/src/test/java/pl/exceptionhandled/repetitio/RefreshSessionIT.java) exercises rotation, concurrency and logout through services.

## Browser session

The [client](../../frontend/src/features/auth/session.ts) keeps access credentials in memory. An HttpOnly refresh cookie and CSRF bootstrap support protected reloads. Authentication POSTs share an origin-wide Web Lock. Concurrent 401 responses share one renewal promise per tab. Other tabs serialize against the latest cookie. A non-secret rotation marker prevents replay after an ambiguous response. Sign in again to recover. A random login generation fences requests and invalidates account caches on tab changes. Logout clears local state even if the server response is lost. Tokens and passwords never enter browser storage.

Use a secure context with Web Locks and local storage available. Localhost is supported. A 429 with Retry-After blocks repeats of that method and resource until the indicated time. The client does not retry transport failures automatically.
