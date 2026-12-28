package com.course_app.Course_App.Repo;

import com.course_app.Course_App.Entity.LessonProgressEntity;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LessonProgressRepository extends JpaRepository<LessonProgressEntity, Long> {
    boolean existsByEnrollmentIdAndLessonId(Long enrollmentId, Long lessonId);
    List<LessonProgressEntity> findByEnrollmentId(Long enrollmentId);

    interface Counts {
        Long getEnrollmentId();
        long getTotal();
        long getDone();
    }

    // Include untouched lessons and enrollments with no progress in one dashboard query.
    @Query(value = """
        SELECT e.id AS enrollmentId, COUNT(l.id) AS total, COUNT(p.id) AS done
        FROM enrollments e
        LEFT JOIN lessons l ON l.course_id = e.course_id
        LEFT JOIN lesson_progress p ON p.enrollment_id = e.id AND p.lesson_id = l.id
        WHERE e.id IN (:ids)
        GROUP BY e.id
        """, nativeQuery = true)
    List<Counts> counts(@Param("ids") Collection<Long> ids);
}
