package com.course_app.Course_App.quiz;

import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface QuizAttemptRepository extends JpaRepository<QuizAttempt, Long> {
    int countByQuizIdAndEnrollmentId(Long quizId, Long enrollmentId);
    List<QuizAttempt> findByQuizIdAndEnrollmentIdOrderByAttemptNumberAsc(Long quizId, Long enrollmentId);

    @EntityGraph(attributePaths = "enrollment.student")
    List<QuizAttempt> findByQuizIdOrderByIdDesc(Long quizId);
}
