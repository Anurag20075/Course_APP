package com.course_app.Course_App.Repo;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.course_app.Course_App.Entity.CourseEntity;
import com.course_app.Course_App.Entity.CourseStatus;

public interface CourseRepo extends JpaRepository<CourseEntity, Long> {
    @org.springframework.data.jpa.repository.Lock(jakarta.persistence.LockModeType.PESSIMISTIC_WRITE)
    Optional<CourseEntity> findForUpdateById(Long id);

    boolean existsByTitle(String title);
    boolean existsByTitleAndIdNot(String title, Long id);

    @EntityGraph(attributePaths = "instructor")
    List<CourseEntity> findByStatus(CourseStatus status);

    @EntityGraph(attributePaths = "instructor")
    Optional<CourseEntity> findByIdAndStatus(Long id, CourseStatus status);

    @Query("""
        select c from CourseEntity c join fetch c.instructor
        where c.status = :status and
        (lower(c.title) like lower(concat('%', :keyword, '%'))
         or lower(c.instructor.username) like lower(concat('%', :keyword, '%')))
        """)
    List<CourseEntity> search(@Param("status") CourseStatus status, @Param("keyword") String keyword);
}
