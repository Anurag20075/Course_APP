# Phase 6B · Course and certificate reads

All six endpoints use GET. Only the curriculum preview is public. Send a bearer token for the other five.

| Route | Access and behavior |
| --- | --- |
| `/instructor/courses?status=DRAFT&q=java` | Instructors see their own courses. The server derives the owner from the authenticated account. |
| `/instructor/courses/7` | The owner or an admin can retrieve a draft or published course. Missing and other instructors' courses return 404 to instructors. |
| `/instructor/dashboard` | Instructors see totals across their own courses. |
| `/admin/courses?instructorId=5&status=PUBLISHED&q=java` | Admins can browse all courses or filter by owner, status and title. |
| `/admin/certificates?courseId=7&status=VALID&q=java` | Admins can filter by course, VALID or REVOKED, and search the verification code, issued recipient or issued course title. |
| `/courses/7/curriculum` | Published courses only. Drafts and missing courses return 404. Modules and lessons are ordered by position and expose only ID, title and position, with lessons nested under each module. |

## List responses

The two course lists and the certificate list accept optional filters and zero-based `page=0&size=20` with sizes from 1 to 100. Results are ordered by descending ID. Search matches literal substrings case-insensitively. Search text is limited to 255 characters and filter IDs must be positive.

Each page contains `items`, `page`, `size`, `total` and `totalPages`. Course list items and managed course details share the fields `id`, `title`, `description`, `videoUrl`, `status`, `instructorId`, `instructorName` (username), `studentCount`, `moduleCount` and `lessonCount`. Certificate items contain `code`, `studentName`, `courseTitle`, `issuedAt` and `status`.

## Counts

Course student counts include active and completed enrollments. The dashboard counts each learner once across those enrollments. Cancelled enrollments do not count. Quiz totals include every status. Issued certificate totals include revoked certificates.

The preview returns `courseId`, `totalModules`, `totalLessons` and `modules`. Empty modules have an empty lessons array. Use the existing authenticated learning endpoint for lesson videos and descriptions.
