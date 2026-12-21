# Local Kong authentication demo

Use Docker Desktop with recent Compose v2, Python 3 and the three Spring projects in sibling directories. This isolated DB-less proxy uses port 8000. Stop the old Kong proxy first and retain its PostgreSQL data. No Manager or Admin API is exposed by this demo.

1. From this directory run `py install.py`. Pass the parent folder of both downstream projects as an argument if needed. Review the two new Java files in their Git working trees. Rebuild both projects before testing. The filters are required even when testing only through Kong.
2. Use a fresh random GATEWAY_KEY (generate locally with `py -c "import secrets; print(secrets.token_hex(32))"`). Set it in both downstream IntelliJ run configurations and the shell running Compose. Set INTERNAL_KEY in that shell to the existing UserAuthService value. Use distinct single-line values without spaces, at least 32 characters each. Keep both out of Git. The JWT key stays in UserAuthService.
3. Start MySQL and Redis. Run UserAuthService from this branch on 9000 with PUBLIC_URL=http://localhost:8000 and COOKIE_SECURE=false only for this loopback HTTP test. Start ProductCatalogService on 9001 and PaymentService on 9002 with test credentials. Restrict backend ports to the development machine and Docker. Direct access to 9000 bypasses Kong rate limits.
4. Run `docker compose up -d` then `docker compose logs kong`. Run `py smoke.py` with an existing non-admin test account. It checks direct catalog rejection, login, CSRF, protected lookup, spoofed roles and replay after logout. No payment is sent. After testing use `docker compose down` and restore the old proxy and secure cookies.
5. Register http://localhost:8000/login/oauth2/code/google as the Google redirect URI. Open http://localhost:8000/auth/signin in a private window. Use a test account. Expect /users/me with the profile. Fetch /auth/csrf again after OAuth because the temporary session is cleared.
6. From PowerShell run `1..11 | ForEach-Object { curl.exe -s -o NUL -w "%{http_code} " -X POST http://localhost:8000/auth/login }`. With a fresh minute expect ten 403 responses for missing CSRF then 429. Login allows 10 per IP per minute, registration 5 and both reset routes combined 5. Local counters reset on restart.

## Access rules

Kong forwards browser endpoints directly to Spring Security. Product and category GETs are public. POST /products/by-ids requires a session. Catalog mutations and POST /payment require ROLE_ADMIN. Keep payment restricted until a trusted order lookup checks ownership and totals. Existing direct batch clients must migrate to Kong or use separately authenticated service calls.

For protected requests Kong strips caller identity, validates the JWT through the internal session endpoint and sends a separate gateway key with verified ID and roles. Writes use POST with AUTH_FLOW and X-CSRF-TOKEN so Spring checks CSRF. The internal endpoint and /auth/validate have no public route. Redis and MySQL stay behind UserAuthService.

For the report record actual test responses without cookies, credentials or tokens. This is local only. For AWS use TLS, private service security groups allowing ingress only from trusted callers, managed secrets and shared rate counters across gateway instances.
