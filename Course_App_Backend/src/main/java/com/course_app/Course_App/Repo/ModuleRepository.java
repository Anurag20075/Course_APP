package com.course_app.Course_App.Repo;

import com.course_app.Course_App.Entity.ModuleEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ModuleRepository extends JpaRepository<ModuleEntity, Long> {
    List<ModuleEntity> findByCourseIdOrderByPositionAsc(Long id);
    java.util.Optional<ModuleEntity> findByIdAndCourseId(Long id, Long courseId);
    boolean existsByCourseId(Long courseId);

    @org.springframework.data.jpa.repository.Query("""
        select count(m) from ModuleEntity m where m.course.id = :courseId
        and not exists (select l.id from LessonEntity l where l.module = m)
        """)
    long countEmpty(@org.springframework.data.repository.query.Param("courseId") Long courseId);
}
