# Redis for UserAuthService

All replicas must use the same MySQL database, JWT signing key, Redis endpoint, namespace and cookie settings. Use a distinct namespace per environment. Keep Redis private and restrict writes to trusted service instances. Spring Session stores serialized security state there. Use authenticated TLS connections outside local development.

## Local setup

Start Redis on loopback if you do not already have an instance.

```powershell
docker run --name auth-redis --rm -d -p 127.0.0.1:6379:6379 redis:7.2-alpine
```

Keep your existing application settings. The defaults in `.env.example` connect to localhost. Set `REDIS_PASSWORD` if required. With Docker networking set `REDIS_HOST` to the Redis service name. Restart the application and request a fresh CSRF token. Existing in-memory browser sessions do not migrate.

## Two kinds of state

* Spring Session stores OAuth authorization requests, PKCE and CSRF state under `user-auth:http`. The `AUTH_FLOW` cookie defaults to 15 minutes of inactivity via `AUTH_FLOW_TIMEOUT`. If Redis is unavailable, requests that require this state can fail. Retry the browser flow after recovery.
* The `auth_session_id` cookie continues to hold the signed JWT. The service verifies the JWT first. It caches a positive MySQL result under `user-auth:identity:v1:token:<digest>` using JSON with the user ID, active roles, expiry and cache versions. No raw JWT or password is cached. Invalid tokens and inactive sessions are never added.
* One Redis multi-get reads the entry and user and role versions. A missing or mismatched version forces a database read. Redis entries expire automatically. Cache reads never extend the session. The default `AUTH_CACHE_TTL` is 30 seconds, capped by session expiry. The configured range is 1ms to 5m.
* Logout revokes one MySQL session. Password reset revokes all sessions for that account. After commit the user version is evicted, so any other valid device reloads on its next request. A concurrent load using a previous version cannot create a usable cache hit. Hibernate user and membership changes invalidate that user. Role changes invalidate all cached roles. Bulk SQL and external database writes bypass Hibernate. Invalidate explicitly or allow the TTL to expire.
* If an identity cache read fails, validation queries MySQL. Cache writes are best effort. If Redis misses a post-commit invalidation or restores an older snapshot, a previously cached identity could still be accepted until the original cache deadline. Monitor invalidation errors. For recovery from stale Redis data, pause traffic until the TTL has elapsed or rotate the namespace across all instances before resuming. Rotating it also resets browser sessions.

## Integration tests

Use a disposable MySQL schema and a dedicated Redis instance. Tests insert rows and leave them in that schema. Keep the normal test configuration for JWT, internal key, Google and mail. No live Google account or mail delivery is required. Set process environment variables in PowerShell, substituting the credentials of your disposable database.

```powershell
$env:AUTH_REDIS_IT = "true"
$env:AUTH_TEST_DB_URL = "jdbc:mysql://localhost:3306/auth_redis_test"
$env:AUTH_TEST_DB_USER = "test_user"
$env:AUTH_TEST_DB_PASSWORD = "test_password"
$env:DDL_MODE = "update"
$env:EUREKA_ENABLED = "false"
.\mvnw.cmd "-Dtest=RedisAuthIntegrationTest" test
```

The test uses the configured Redis host and port and the `auth-it` namespace. Run the full suite with `DB_URL`, `DB_USERNAME` and `DB_PASSWORD` also pointing to the disposable database. Leave `AUTH_REDIS_IT` unset to skip the integration tests.
