package com.course_app.Course_App.Repo;

import com.course_app.Course_App.Entity.LessonEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LessonRepository extends JpaRepository<LessonEntity, Long> {
    List<LessonEntity> findByModuleIdOrderByPositionAsc(Long id);
    List<LessonEntity> findByCourseIdOrderByPositionAsc(Long courseId);
    java.util.Optional<LessonEntity> findByIdAndCourseId(Long id, Long courseId);
    boolean existsByModuleId(Long moduleId);
}
