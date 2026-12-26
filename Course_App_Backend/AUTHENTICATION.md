# Authentication setup

Use Java 21. Set these variables in the application process through your IDE's private run configuration or deployment secret store. Do not put values in tracked files or command history.

| Variable | Value |
| --- | --- |
| DB_URL | Full MySQL JDBC URL including the database name and required connection options |
| DB_USERNAME | Application database account |
| DB_PASSWORD | Rotated password for that account |
| JWT_SECRET | Strong random secret with at least 32 bytes of entropy, supplied as text |

The signing key uses the UTF-8 bytes of JWT_SECRET directly. The configured token lifetime remains one hour. Rotate the previously committed password and signing secret before deployment. Update all instances together. Key rotation invalidates previously issued tokens.

Before running `./mvnw spring-boot:run`, verify the target database. Flyway migrates an empty database automatically before Hibernate validates the schema. See [the installation notes](PHASE_2A.md). Do not point this fresh installation at a legacy database. Check that users.role contains only STUDENT, INSTRUCTOR or ADMIN in uppercase. The enum uses the existing text column. Review unexpected values and existing privileged accounts manually. No accounts are migrated by this change.

## Client changes

- POST /auth/register still returns 201. Send email, username and password. Omit role or send STUDENT. Blank roles still default to STUDENT. Other roles return 400. New passwords require at least eight characters and at most 72 UTF-8 bytes for BCrypt. Email and username must be nonblank and at most 255 characters. Email must pass email validation.
- POST /auth/login still returns 200 with data.token, data.email and data.role. Send a valid email and a nonblank password. The new signup minimum does not apply to login.
- Expect 400 for malformed or invalid requests, 401 for bad credentials or missing required authentication, 403 for insufficient privileges and 409 for detected registration duplicates. Errors use timestamp, status and message. Clients should branch on status. Omit stale bearer tokens even on public requests.
- Public catalog reads cover /courses, /courses/search and numeric course detail paths. Enrollment paths require STUDENT. Instructor course ownership remains a separate task.

Run `./mvnw test` (Windows `.\mvnw.cmd test`). Tests use a temporary signing key and mock repositories with datasource auto-configuration excluded. They do not verify MySQL mappings or live data.
