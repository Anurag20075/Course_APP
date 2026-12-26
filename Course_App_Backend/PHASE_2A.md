# Phase 2A fresh installation

Use an empty MySQL 8.0.16+ schema with InnoDB, strict mode and utf8mb4. Set the four variables described in AUTHENTICATION.md. Flyway runs V1 automatically before Hibernate validates the schema. Baseline-on-migrate and Flyway clean are disabled. Never baseline a populated legacy database at this version. V1 is a fresh installation, with no legacy instructor column or ownership review step.

Use a clean Maven build after replacing older unexecuted scripts so no stale migration files remain in target. After V1 runs, use new versioned migrations for subsequent changes. A second startup should report the schema is current. The new schema has no seed users. Public registration creates students only. Provision instructors or administrators through a trusted process.

## Course API

- Existing routes and successful status codes remain. POST /courses/add requires title and description. videoUrl is optional for drafts. An instructor owns their new draft regardless of the legacy instructor text or supplied instructorId. An administrator must send a valid INSTRUCTOR account ID as instructorId. Neither role can publish on creation.
- PUT /courses/update/{id} requires title and description. Omitted or null videoUrl preserves the existing video. A blank string clears it only for a draft. Publishing requires a valid video ID or supported URL, either already saved or supplied in the request. Validation checks format, not remote availability. Optional status accepts DRAFT or PUBLISHED. Omit it to retain visibility. Only the owner or an administrator can edit. Ownership cannot transfer through this endpoint. Deletion remains administrator-only.
- Keep the ID returned on creation. GET /courses, /courses/search and /courses/{id} only expose published courses, including for signed-in users. Draft detail returns 404. There is no dashboard in this phase. Responses retain instructor as a string (the verified username), videoUrl as a video ID and add status. Search uses the verified username.
- An existing 11-character video ID or a supported YouTube URL is accepted. Duplicate titles return 409. Invalid fields return 400. Unauthorized edits return 403. No modules, lessons, enrollment or progress tables are included.
