# Phase 6 · Backend stabilization

No migrations, dependency changes or new endpoints. Existing JWT versions, roles,
course visibility rules and successful response formats remain unchanged.

## Postman checks

| Request | Expected result |
| --- | --- |
| POST /auth/login with a password longer than 72 UTF-8 bytes | 400 before account lookup, matching registration |
| GET /courses with two Authorization headers, in either order | 401 even if a proxy combines the values |
| GET /courses/search without query | 400 |
| GET /courses/search?query= | 200 with the published catalog |
| POST /auth/login with Content-Type text/plain | 415 |
| GET /courses/{id} | 200 with instructor username for a published course, 404 for drafts |

Use a single bearer token on authenticated routes. Accounts created outside the
current registration flow with passwords exceeding the BCrypt limit may need
a password reset. Authentication service failures and database connection
failures handled by the controller advice return 503 with a generic message.

## Verification

Run `./mvnw.cmd test` on Windows with Java 21. The MVC suite mocks repositories
and disables Flyway. To check the course detail optimization separately, use
a disposable MySQL database with SQL logging enabled locally. Request a
published course anonymously and check that the instructor is fetched with
the course, without a second user lookup.
