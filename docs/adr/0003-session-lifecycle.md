# ADR 0003 — Rotate refresh credentials under a session lock

**Status** · Implemented

## Context

A signed access token has a short lifetime. A browser needs a longer login without resending the password. Concurrent refresh requests can reach different backend instances.

## Decision and rationale

Issue an ES256 access JWT and a separate opaque refresh cookie. Persist one stable session row per login and one digest row per issued refresh credential. Lock the session row before checking whether a presented credential was consumed. Rotation consumes the previous digest and inserts its successor in one transaction. The original session expiry stays fixed.

A replay against an active session records revocation and returns an empty result from the transactional adapter. The application raises the authentication error **after the transaction commits**. Throwing the failure inside the transaction could roll back revocation. Deleting the previous digest on success would lose the evidence needed to detect reuse.

## Consequences

Refresh attempts must be serialized by the client. A duplicate request can invalidate the replacement issued to the first caller. Consumed digests require retention until expiry. Other access JWTs survive a refresh-family revocation until expiry unless individually revoked. See the [session store](../../backend/src/main/java/pl/exceptionhandled/repetitio/auth/adapter/out/persistence/JpaRefreshSessionStore.java), [race test](../../backend/src/test/java/pl/exceptionhandled/repetitio/RefreshSessionIT.java) and [logout policy](../security.md#logout-and-failure-boundaries).
