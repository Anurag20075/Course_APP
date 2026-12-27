# Managing a course curriculum

Flyway V2 adds course_modules and lessons. Existing courses with a video get a Course Content module with the original video in the first lesson. Drafts without videos start empty. V1 remains unchanged. The original course video is still a public catalog field on published courses. The migration copies it once. Editing that lesson and changing the catalog video are independent operations.

## Postman workflow

Use a bearer token for the owning instructor or an administrator. Students and anonymous callers cannot use these management routes. Both collection GETs return ordered arrays. GET works in either course state. Writes require DRAFT.

| Collection | Request body example |
| --- | --- |
| /courses/{courseId}/modules | `{"title":"Getting started","position":1}` |
| /courses/{courseId}/modules/{moduleId}/lessons | `{"title":"Installation","description":"Setup","videoUrl":"abcdefghijk","position":1}` |

- GET the collection to list items. POST to create and expect 201 with the generated id.
- Append /{id} to the collection for PUT or DELETE. PUT replaces the editable fields, returning 200. Omitted lesson description clears it. Lesson videoUrl accepts a supported YouTube URL or an 11-character identifier. Responses contain videoId.
- Positions start at 1. Omit position to append on creation or keep the current position on edit. Inserting or moving an item shifts its siblings. Gaps return 400. DELETE returns 204 and closes the gap. Remove lessons before deleting a module, and modules before deleting a course. No cascading deletes.
- To edit a published course, PUT /courses/update/{courseId} with its current title, description and status DRAFT. Omit videoUrl to retain the catalog video. This temporarily removes it from the public catalog.
- Publish through the same course PUT with status PUBLISHED. V1 still requires a valid course video. Every module must have a lesson. With zero modules, publishing creates a single module and lesson from the course video for older clients.
- Missing or mismatched child IDs return 404. Unauthorized roles and non-owners get 403. Published curriculum writes and attempts to delete nonempty modules return 409.

Enrollment and learner access are deferred to Phase 2C. Avoid putting private learning content in the public course video field.
