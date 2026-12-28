package com.course_app.Course_App.quiz;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface QuizRepository extends JpaRepository<Quiz, Long> {
    List<Quiz> findByCourseIdOrderByIdAsc(Long courseId);
    List<Quiz> findByCourseIdAndStatusOrderByIdAsc(Long courseId, Quiz.Status status);
    Optional<Quiz> findByIdAndCourseId(Long id, Long courseId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Quiz> findForEditByIdAndCourseId(Long id, Long courseId);

    @Lock(LockModeType.PESSIMISTIC_READ)
    Optional<Quiz> findForSubmissionByIdAndCourseId(Long id, Long courseId);
}
