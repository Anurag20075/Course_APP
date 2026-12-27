package com.course_app.Course_App.Repo;

import com.course_app.Course_App.Entity.*;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnrollmentRepository extends JpaRepository<EnrollmentEntity, Long> {
    Optional<EnrollmentEntity> findByStudentIdAndCourseId(Long studentId, Long courseId);

    @EntityGraph(attributePaths = {"course", "course.instructor"})
    List<EnrollmentEntity> findByStudentIdAndStatusNotAndCourseStatusOrderByEnrolledAtDescIdDesc(
            Long studentId, EnrollmentStatus excluded, CourseStatus visibility);

    @EntityGraph(attributePaths = "student")
    List<EnrollmentEntity> findByCourseIdAndStatusNotOrderByIdAsc(Long courseId, EnrollmentStatus excluded);

    boolean existsByCourseIdAndStatusNot(Long courseId, EnrollmentStatus excluded);
}
