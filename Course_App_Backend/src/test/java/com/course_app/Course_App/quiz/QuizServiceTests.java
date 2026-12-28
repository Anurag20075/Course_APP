package com.course_app.Course_App.quiz;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.course_app.Course_App.Entity.*;
import com.course_app.Course_App.Repo.*;
import com.course_app.Course_App.quiz.QuizDto.*;
import java.security.Principal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

class QuizServiceTests {
    private final QuizRepository quizzes = mock(QuizRepository.class);
    private final QuizAttemptRepository attempts = mock(QuizAttemptRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final CourseRepo courses = mock(CourseRepo.class);
    private final EnrollmentRepository enrollments = mock(EnrollmentRepository.class);
    private final QuizService service = new QuizService(quizzes, attempts, courses, enrollments, users);
    private final Principal principal = () -> "student@example.org";
    private final List<String> options = List.of("Yes", "No");
    private final Draft draft = new Draft("Basics", 50, 2, List.of(
            new QuestionInput("Question A", options, 0), new QuestionInput("Question B", options, 1)));
    private Quiz quiz;
    private EnrollmentEntity row;

    @BeforeEach
    void setup() {
        var student = new UserEntity();
        student.setId(3L);
        student.setRole(Role.STUDENT);
        var course = new CourseEntity();
        course.setId(7L);
        course.setStatus(CourseStatus.PUBLISHED);
        row = new EnrollmentEntity(student, course);
        ReflectionTestUtils.setField(row, "id", 4L);
        quiz = new Quiz(course, draft);
        ReflectionTestUtils.setField(quiz, "id", 9L);
        ReflectionTestUtils.setField(quiz.getQuestions().get(0), "id", 11L);
        ReflectionTestUtils.setField(quiz.getQuestions().get(1), "id", 12L);
        when(users.findByEmail(principal.getName())).thenReturn(Optional.of(student));
        when(enrollments.findForUpdateByStudentIdAndCourseId(3L, 7L)).thenReturn(Optional.of(row));
        when(quizzes.findForSubmissionByIdAndCourseId(9L, 7L)).thenReturn(Optional.of(quiz));
        when(attempts.saveAndFlush(any())).thenAnswer(call -> call.getArgument(0));
    }

    private Result submit(int number, Choice... answers) {
        return service.submit(7L, 9L, new Submission(number, List.of(answers)), principal);
    }

    @Test
    void gradesByQuestionIdAtExactPassBoundary() {
        quiz.publish();
        var result = submit(1, new Choice(12L, 0), new Choice(11L, 0));
        assertEquals(50, result.percentage());
        assertTrue(result.passed());
        assertEquals(EnrollmentStatus.ACTIVE, row.getStatus());
    }

    @Test
    void incompleteDuplicateForeignAndOutOfRangeChoicesDoNotConsumeAttempts() {
        quiz.publish();
        var first = new Choice(11L, 1);
        for (var answers : List.of(List.of(first), List.of(first, first), List.of(first, new Choice(22L, 0)),
                List.of(first, new Choice(12L, 2)))) {
            var ex = assertThrows(ResponseStatusException.class,
                    () -> submit(1, answers.toArray(Choice[]::new)));
            assertEquals(400, ex.getStatusCode().value());
        }
        verify(attempts, never()).saveAndFlush(any());
    }

    @Test
    void rejectsStaleNumbersAndExhaustedAttempts() {
        quiz.publish();
        when(attempts.countByQuizIdAndEnrollmentId(9L, 4L)).thenReturn(1, 2);
        for (int number : List.of(1, 3)) {
            var ex = assertThrows(ResponseStatusException.class, () -> submit(number));
            assertEquals(409, ex.getStatusCode().value());
        }
        verify(attempts, never()).saveAndFlush(any());
    }

    @Test
    void hidesDraftAndArchivedQuiz() {
        assertEquals(404, assertThrows(ResponseStatusException.class, () -> submit(1)).getStatusCode().value());
        quiz.archive();
        assertEquals(404, assertThrows(ResponseStatusException.class, () -> submit(1)).getStatusCode().value());
    }

    @Test
    void completedEnrollmentRetainsAccessAndFailedQuizDoesNotUndoCompletion() {
        row.complete(java.time.LocalDateTime.now());
        quiz.publish();
        assertFalse(submit(1, new Choice(11L, 1), new Choice(12L, 0)).passed());
        assertEquals(EnrollmentStatus.COMPLETED, row.getStatus());
    }
}
