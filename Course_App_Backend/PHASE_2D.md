# Phase 2D · Lesson progress

Flyway V4 creates lesson_progress. Each row records a completed lesson. No history is inferred for existing enrollments. Two composite foreign keys require both the enrollment and lesson to belong to the same course. A unique enrollment/lesson pair prevents double counting.

## Postman walkthrough

Use a student bearer token and the course ID, not the enrollment ID. No body is needed.

1. Join a published course with POST /courses/{courseId}/enroll if needed.
2. GET /my-learning/{courseId} returns ordered modules and lessons. Each lesson has completed and completedAt. nextLessonId is the first unfinished lesson in curriculum order, or null when none remain.
3. PUT /my-learning/{courseId}/lessons/{lessonId}/complete marks one lesson complete. A retry returns 200 without changing its completion time. Lessons may be completed in any order.
4. GET /my-learning/{courseId}/progress returns the updated enrollment summary. Its progress object includes completedLessons, totalLessons and percentage (whole percent rounded down). Zero lessons means zero percent. GET /my-learning and the authorized instructor roster also include progress.
5. Completing every lesson changes the enrollment to COMPLETED and records completedAt in the same transaction. Completed students retain learning access. Cancellation then returns 409.

Missing authentication returns 401. Non-students receive 403 on student routes. Missing or cancelled enrollment, unpublished course or a lesson outside the course returns 404. Cancelling an active enrollment preserves existing lesson history. Rejoining restores it. A lesson with recorded history cannot be hard-deleted, even during cancellation.

Completion is student-reported. Resume follows unfinished lessons, with no video playback tracking or watch-time verification. Completion cannot be undone through this API.
