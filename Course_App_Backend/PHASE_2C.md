# Phase 2C · Enrollment and My Learning

Flyway V3 adds enrollments without changing users, courses, modules or lessons. No one is enrolled automatically. The unique student/course pair prevents duplicate memberships. Course and student deletion are restricted while enrollment history exists, including cancelled rows.

## Postman walkthrough

Use the JWT from POST /auth/login as a bearer token. Replace 1 with a published course ID. No request body or student ID is required.

| Token | Request | Expected result |
| --- | --- | --- |
| Student | GET /my-learning | 200, initially an empty array |
| Student | POST /courses/1/enroll | 201 with enrollmentId, courseId, title, instructor, status and timestamps |
| Same student | POST /courses/1/enroll | 409, already enrolled |
| Same student | GET /my-learning | 200, newest first by original enrollment time |
| Same student | GET /my-learning/1 | 200 with enrollment summary, description and ordered modules containing lessons and videoId |
| Other student | GET /my-learning/1 | 404 unless independently enrolled |
| Course owner or admin | GET /instructor/courses/1/students | 200 with student ID, username, status and enrollment time |
| Same student | DELETE /courses/1/enroll | 204, membership cancelled |
| Same student | GET /my-learning/1 | 404, access withdrawn |
| Same student | POST /courses/1/enroll | 201, same enrollment ID and original timestamp |

A missing token returns 401. A wrong role or unrelated instructor gets 403. Draft courses cannot be joined (404). Cancelled memberships are excluded from both lists. Completed memberships retain access and cannot be cancelled. Completion tracking is planned for Phase 2D.

Active or completed enrollments prevent reverting to DRAFT (409). Phase 2B still requires draft status for curriculum edits. An existing public course video remains a public preview, including when it was copied to the first lesson by V2. Only use a public-safe preview there. Enrollment gates the student curriculum API, not the external video host.

Run the full test suite with Java 21 and mvnw.cmd test. The Spring tests mock repositories. Verify Flyway and concurrent enrollment against disposable MySQL data separately.
