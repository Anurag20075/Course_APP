# Phase 5 · Accounts and administration

The backend provides 11 REST endpoints for profiles, instructor applications, status history and dashboard counts. Flyway V7 adds nullable display name and bio fields, suspension and token-version fields and a prior-student flag. Existing accounts keep their roles and begin unsuspended. There is no automatic promotion, account deletion or public admin creation.

## Postman workflow

Use No Auth on POST /auth/login, particularly after a role or status change. A stale Authorization header is checked before the credentials. Use the returned bearer token on the following routes.

### Personal profile

- GET /me returns the caller's profile and effective learningAccess. PUT /me accepts a nonblank displayName up to 120 characters and optional bio up to 1,000 characters. Omission clears the bio. This endpoint cannot change the account's role, username, email, credentials or suspension state.
- Example body for PUT /me is `{"displayName":"Aarav Sharma","bio":"Learning Java"}`.
- Profile text is private to the account and admins. It does not change public course attribution or certificates. Render the text as plain text in a frontend.

### Instructor approval

1. As a student, POST /me/instructor-applications with `{"motivation":"I teach Java and would like to publish a course."}`. Supply 1–2,000 nonblank characters. Success returns 201. One pending request per account is enforced in MySQL. A duplicate returns 409.
2. GET /me/instructor-applications returns the caller's own history and review feedback.
3. As an admin, GET /admin/instructor-applications?status=PENDING. Use the application ID from the result, not the user ID. Other filters are APPROVED and REJECTED.
4. PUT /admin/instructor-applications/{id}/review with `{"decision":"APPROVED","feedback":"Teaching experience verified."}` or `{"decision":"REJECTED","feedback":"Please include your experience."}`. Feedback is optional, limited to 500 characters and visible to the applicant. A second decision returns 409. Suspended applicants cannot be approved. Rejected students may submit a new request.
5. Approval changes the account to INSTRUCTOR and invalidates its earlier tokens. Log in again. Approved students keep access to existing learning, quizzes and certificates, and can cancel or reactivate previous enrollments. They cannot join new courses as students. Existing instructor accounts do not gain student privileges. Promotion is one-way through this API. Use a separate test account if you need to retain a student for testing.

### Administration

- GET /admin/dashboard returns counts for accounts by current role (including suspended users), suspended users, pending applications, courses, published courses, active and completed enrollments, published quizzes and valid certificates.
- GET /admin/users?q=java&role=STUDENT&suspended=false filters by username, email or display name, role and suspension status. Filters are optional. GET /admin/users/{id} returns a single account.
- PUT /admin/users/{id}/status with `{"suspended":true,"reason":"Account review"}`. Set suspended to false with a reason to reactivate. Reasons must be nonblank and at most 500 characters. Repeating the same state does not create another event. Admin accounts, including the caller, are protected.
- GET /admin/users/{id}/status-history lists previous changes with actor, time and reason. Status changes are recorded separately from application decisions.
- Lists use zero-based page and size parameters. Defaults are page=0 and size=20. Size must be 1–100. Results include items, page, size, total and totalPages, newest IDs first.

Missing or invalid credentials return 401. Forbidden operations return 403, missing records 404 and invalid requests 400. Suspension blocks login and authenticated access, without deleting courses, grades, enrollments or certificates. It does not withdraw public content or revoke public credentials. Existing JWTs without a version remain valid only for accounts with token version zero, until normal expiration. Reactivation requires a fresh login.
