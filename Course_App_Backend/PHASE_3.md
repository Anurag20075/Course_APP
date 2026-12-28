# Phase 3 · Course quizzes

V5 adds quizzes, quiz_questions, quiz_options, quiz_attempts and quiz_answers. No existing course, membership or progress record changes. All quizzes are optional single-answer assessments, independent of lesson completion. Each submission is a complete attempt. There is no separate start or timer.

## Postman walkthrough

Send a bearer token and JSON. Replace course ID 1 and quiz ID 5 with actual IDs.

### 1. Author a quiz

Sign in as the course owner or an admin. POST /instructor/courses/1/quizzes returns 201 with the new draft ID.

```json
{
  "title": "Java basics",
  "passPercentage": 75,
  "maxAttempts": 2,
  "questions": [
    {"prompt": "Which is a primitive type?", "options": ["String", "int", "List"], "correctIndex": 1},
    {"prompt": "Which keyword creates an object?", "options": ["new", "this"], "correctIndex": 0}
  ]
}
```

Both option indexes are zero-based. Pass percentage and attempt limit are integers from 1 to 100. Supply 1–100 questions, each with 2–10 distinct nonblank choices. Titles allow 255 characters, prompts 2,000 and choices 500.

| Method | Instructor or administrator route | Result |
| --- | --- | --- |
| GET | /instructor/courses/1/quizzes | All states, including archived |
| GET | /instructor/courses/1/quizzes/5 | Editable content and answer key |
| PUT | /instructor/courses/1/quizzes/5 | Replace entire draft with the same request format |
| PUT | /instructor/courses/1/quizzes/5/publish | Publish, no body |
| GET | /instructor/courses/1/quizzes/5/results | All submitted scores and student names, newest first |
| PUT | /instructor/courses/1/quizzes/5/archive | Retire permanently, no body |

Publishing locks questions, options, thresholds and attempt limits. Archive and create a new quiz to revise a published assessment. Archiving retains attempts and answers. Foreign keys restrict hard deletion of a course containing quizzes. Draft editing can change question IDs.

### 2. Take a quiz

Use an active or completed student enrollment in a published course. GET /my-learning/1/quizzes lists available quizzes. GET /my-learning/1/quizzes/5 returns questions with IDs, ordered options and attemptsUsed. It omits the answer key.

POST /my-learning/1/quizzes/5/attempts with attemptNumber equal to attemptsUsed + 1. Use actual question IDs from the paper. Submit exactly one option per question in any order. No student ID or score is required.

```json
{
  "attemptNumber": 1,
  "answers": [
    {"questionId": 21, "optionIndex": 1},
    {"questionId": 22, "optionIndex": 0}
  ]
}
```

A 201 response includes attemptId, attemptNumber, correct, total, percentage, passed and submittedAt. Each question has equal weight. The displayed percentage rounds down. Passing uses the exact fraction. A student may retry up to maxAttempts, even after passing. Results do not expose individual correct answers.

GET /my-learning/1/quizzes/5/attempts returns only the current student's history, including for archived quizzes. Cancelled enrollments lose access. Rejoining restores history and does not reset limits.

### 3. Check error cases

- 400 for invalid quiz content, duplicate question IDs, missing answers, unknown questions or invalid option indexes. Invalid submissions do not consume attempts.
- 401 for missing authentication. 403 for the wrong role or another instructor's course.
- 404 for missing enrollment, unavailable quiz or mismatched course.
- 409 for stale attempt numbers, exhausted attempts or invalid state transitions. After a network timeout, read history before choosing to submit another attempt.

The Maven suite uses mocked repositories. Run it with Java 21 and `./mvnw test`. Use a disposable MySQL schema for migration and concurrency verification.
