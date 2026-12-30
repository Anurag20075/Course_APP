# Phase 4 · Completion certificates

Flyway V6 adds certificates. No existing enrollment is modified or automatically published. A student with a COMPLETED enrollment and completion timestamp may request a certificate, including for courses completed before V6. Optional quizzes do not gate issuance. The certificate reflects the account username and course title at issue time. It does not establish legal identity or attest to a quiz score.

## Postman walkthrough

Start the backend and use a student bearer token. Replace 1 with the course ID from GET /my-learning. No request body is needed.

| Method and route | Behavior |
| --- | --- |
| PUT /my-learning/1/certificate | 200 with the issued record, including verificationCode and verificationUrl. Retries return the same record. |
| GET /my-learning/certificates | 200 with the student's issued records, including revoked certificates. |
| GET /my-learning/1/certificate/pdf | Download a one-page PDF using Send and Download in Postman. |
| GET /certificates/verify/{code} | Public JSON. Use No Auth. A valid code returns VALID, recipient, courseTitle, completedAt and issuedAt. A revoked code returns REVOKED with no identifying values. |
| PUT /admin/certificates/{code}/revoke | Admin bearer token only. Returns 204. Permanent, including on retries. |

Protected requests return 401 without authentication and 403 for unauthorized roles. Missing enrollment, missing certificate or malformed/unknown verification code returns 404. Incomplete enrollment returns 409. Revoked certificates cannot be downloaded or issued again (410).

## Links and verification

Set CERTIFICATE_BASE_URL to the publicly reachable HTTPS frontend origin before issuing real PDFs, for example https://learn.example.org. The default http://localhost:5173 opens the local Vite verification page. Serve the frontend at /certificates/verify/{code} and proxy /api to Spring Boot. A phone scanning a QR code needs a reachable public origin instead of localhost. The URL may include a deployment path, but no query, credentials or fragment. The server never builds verification links from client-provided Host headers.

Anyone with the link can see the valid public record, including the username. Avoid personal information in usernames. Compare the record fields with the presented document on the trusted domain. A copied QR code alone does not authenticate a modified PDF. Downloads are generated on demand with PDFBox and ZXing. No PDF files or QR images are stored in MySQL. Revocation affects online verification and future downloads but cannot recall existing files. Keep the verification origin stable for previously distributed links.

## Testing

Use Java 21 and `./mvnw test` or `.\mvnw.cmd test`. Tests check controller security, stable snapshots, revocation, PDF rendering and QR decoding. The application needs platform fonts supporting the languages used for student usernames and course titles. Test those fonts on the deployment host.
