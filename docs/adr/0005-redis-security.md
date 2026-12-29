# ADR 0005 — Share temporary security state through Redis

**Status** · Implemented

## Context

Authentication requests and bearer tokens can reach any instance. A local counter would give each instance a separate budget. A local denylist would let a revoked token reach another instance.

## Decision and rationale

Use Redis for expiring request counters and individual access-token revocations. Execute increment, first-use expiry and limit checks in a single Lua script per bucket. Use a separate in-process semaphore to bound the memory spent on password hashing on each JVM.

A database-backed counter could share state but would add writes and cleanup to the durable business store for each authentication attempt. Redis supports atomic counters with expiry directly.

## Consequences

Protected reads depend on Redis availability. Fixed windows allow bursts across window boundaries. Account limits can temporarily affect a legitimate user. Redis persistence and eviction settings matter because losing denylist entries early can restore access until JWT expiry. See the [adapter](../../backend/src/main/java/pl/exceptionhandled/repetitio/auth/adapter/out/redis/RedisSecurityStore.java), [limits](../security.md#request-limits) and [outage test](../../backend/src/test/java/pl/exceptionhandled/repetitio/RedisOutageIT.java).
