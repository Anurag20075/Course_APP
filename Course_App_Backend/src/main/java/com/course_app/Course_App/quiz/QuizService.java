package com.course_app.Course_App.quiz;

import com.course_app.Course_App.Entity.*;
import com.course_app.Course_App.Repo.CourseRepo;
import com.course_app.Course_App.Repo.EnrollmentRepository;
import com.course_app.Course_App.Repo.UserRepository;
import com.course_app.Course_App.quiz.QuizDto.*;
import java.security.Principal;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class QuizService {
    private final QuizRepository quizzes;
    private final QuizAttemptRepository attempts;
    private final CourseRepo courses;
    private final EnrollmentRepository enrollments;
    private final UserRepository users;

    public List<Summary> manage(Long courseId, Principal principal) {
        owned(courseId, principal);
        return quizzes.findByCourseIdOrderByIdAsc(courseId).stream().map(this::summary).toList();
    }

    public Editor inspect(Long courseId, Long id, Principal principal) {
        owned(courseId, principal);
        var quiz = find(courseId, id);
        return new Editor(summary(quiz), quiz.getQuestions().stream()
                .map(q -> new QuestionInput(q.getPrompt(), List.copyOf(q.getOptions()), q.getCorrectIndex()))
                .toList());
    }

    @Transactional
    public Summary save(Long courseId, Long id, Draft draft, Principal principal) {
        var course = owned(courseId, principal);
        for (var question : draft.questions()) {
            var options = question.options();
            if (question.correctIndex() >= options.size() ||
                    options.stream().map(s -> s.strip().toLowerCase(Locale.ROOT)).distinct().count() != options.size()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Check option uniqueness and correctIndex");
            }
        }
        if (id == null) return summary(quizzes.save(new Quiz(course, draft)));
        var quiz = quizzes.findForEditByIdAndCourseId(id, courseId).orElseThrow(QuizService::missing);
        if (quiz.getStatus() != Quiz.Status.DRAFT) throw conflict("Only drafts can be edited");
        quiz.replace(draft);
        return summary(quiz);
    }

    @Transactional
    public Summary changeStatus(Long courseId, Long id, Quiz.Status target, Principal principal) {
        owned(courseId, principal);
        var quiz = quizzes.findForEditByIdAndCourseId(id, courseId).orElseThrow(QuizService::missing);
        if (target == quiz.getStatus()) return summary(quiz);
        if (target == Quiz.Status.ARCHIVED) {
            quiz.archive();
        } else if (target == Quiz.Status.PUBLISHED && quiz.getStatus() == Quiz.Status.DRAFT) {
            quiz.publish();
        } else {
            throw conflict("Archived quizzes cannot be reopened");
        }
        return summary(quiz);
    }

    public List<Summary> available(Long courseId, Principal principal) {
        membership(courseId, principal, false);
        return quizzes.findByCourseIdAndStatusOrderByIdAsc(courseId, Quiz.Status.PUBLISHED)
                .stream().map(this::summary).toList();
    }

    public Paper paper(Long courseId, Long id, Principal principal) {
        var row = membership(courseId, principal, false);
        var quiz = find(courseId, id);
        if (quiz.getStatus() != Quiz.Status.PUBLISHED) throw missing();
        return new Paper(summary(quiz), quiz.getQuestions().stream()
                .map(q -> new QuestionView(q.getId(), q.getPrompt(), List.copyOf(q.getOptions()))).toList(),
                attempts.countByQuizIdAndEnrollmentId(id, row.getId()));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Result submit(Long courseId, Long id, Submission submission, Principal principal) {
        // Lock membership before counting, and hold a shared quiz lock against concurrent archival.
        var row = membership(courseId, principal, true);
        var quiz = quizzes.findForSubmissionByIdAndCourseId(id, courseId).orElseThrow(QuizService::missing);
        if (quiz.getStatus() != Quiz.Status.PUBLISHED) throw missing();
        int used = attempts.countByQuizIdAndEnrollmentId(id, row.getId());
        if (used >= quiz.getMaxAttempts()) throw conflict("Attempt limit reached");
        if (submission.attemptNumber() != used + 1) throw conflict("Refresh the quiz before submitting again");
        int correct = grade(quiz, submission);
        return result(attempts.saveAndFlush(new QuizAttempt(quiz, row, submission, correct)), quiz);
    }

    private int grade(Quiz quiz, Submission submission) {
        Map<Long, Integer> selected = new HashMap<>();
        for (var choice : submission.answers()) {
            if (selected.put(choice.questionId(), choice.optionIndex()) != null) throw invalidAnswers();
        }
        if (selected.size() != quiz.getQuestions().size()) throw invalidAnswers();
        int correct = 0;
        for (var q : quiz.getQuestions()) {
            Integer choice = selected.get(q.getId());
            if (choice == null || choice < 0 || choice >= q.getOptions().size()) throw invalidAnswers();
            if (choice == q.getCorrectIndex()) correct++;
        }
        return correct;
    }

    public List<Result> history(Long courseId, Long id, Principal principal) {
        var row = membership(courseId, principal, false);
        var quiz = find(courseId, id);
        if (quiz.getStatus() == Quiz.Status.DRAFT) throw missing();
        return attempts.findByQuizIdAndEnrollmentIdOrderByAttemptNumberAsc(id, row.getId())
                .stream().map(a -> result(a, quiz)).toList();
    }

    public List<StudentResult> results(Long courseId, Long id, Principal principal) {
        owned(courseId, principal);
        var quiz = find(courseId, id);
        return attempts.findByQuizIdOrderByIdDesc(id).stream().map(a -> {
            var student = a.getEnrollment().getStudent();
            return new StudentResult(student.getId(), student.getUsername(), result(a, quiz));
        }).toList();
    }

    private Result result(QuizAttempt attempt, Quiz quiz) {
        int correct = attempt.getCorrectCount();
        int total = attempt.getTotalQuestions();
        return new Result(attempt.getId(), attempt.getAttemptNumber(), correct, total, correct * 100 / total,
                correct * 100 >= quiz.getPassPercentage() * total, attempt.getSubmittedAt());
    }

    private Summary summary(Quiz quiz) {
        return new Summary(quiz.getId(), quiz.getTitle(), quiz.getStatus(),
                quiz.getPassPercentage(), quiz.getMaxAttempts());
    }

    private Quiz find(Long courseId, Long id) {
        return quizzes.findByIdAndCourseId(id, courseId).orElseThrow(QuizService::missing);
    }

    private UserEntity account(Principal principal) {
        if (principal == null) throw new AccessDeniedException("Authentication required");
        return users.findByEmail(principal.getName()).orElseThrow(() -> new AccessDeniedException("Unknown user"));
    }

    private CourseEntity owned(Long courseId, Principal principal) {
        var actor = account(principal);
        var course = courses.findById(courseId).orElseThrow(QuizService::missing);
        if (actor.getRole() != Role.ADMIN && (actor.getRole() != Role.INSTRUCTOR
                || !actor.getId().equals(course.getInstructor().getId()))) {
            throw new AccessDeniedException("Course owner required");
        }
        return course;
    }

    private EnrollmentEntity membership(Long courseId, Principal principal, boolean lock) {
        var student = account(principal);
        if (student.getRole() != Role.STUDENT) throw new AccessDeniedException("Student required");
        var row = lock ? enrollments.findForUpdateByStudentIdAndCourseId(student.getId(), courseId)
                : enrollments.findByStudentIdAndCourseId(student.getId(), courseId);
        return row.filter(e -> e.getStatus() != EnrollmentStatus.CANCELLED
                && e.getCourse().getStatus() == CourseStatus.PUBLISHED).orElseThrow(QuizService::missing);
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Course or quiz unavailable");
    }

    private static ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    private static ResponseStatusException invalidAnswers() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select one valid answer per question");
    }
}
