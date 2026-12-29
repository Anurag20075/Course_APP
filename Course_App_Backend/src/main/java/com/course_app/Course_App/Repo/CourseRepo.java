package com.course_app.Course_App.Repo;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.course_app.Course_App.Entity.CourseEntity;
import com.course_app.Course_App.Entity.CourseStatus;

import com.course_app.Course_App.catalog.CatalogDto.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CourseRepo extends JpaRepository<CourseEntity, Long> {
    String MANAGEMENT_SELECT = """
        select new com.course_app.Course_App.catalog.CatalogDto$ManagedCourse(
            c.id, c.title, c.description, c.videoUrl, c.status, c.instructor.id, c.instructor.username,
            (select count(e) from EnrollmentEntity e where e.course = c and e.status <> CANCELLED),
            (select count(m) from ModuleEntity m where m.course = c),
            (select count(l) from LessonEntity l where l.courseId = c.id))
        """;
    String COURSE_FILTER = """
        from CourseEntity c where (:owner is null or c.instructor.id = :owner)
        and (:status is null or c.status = :status)
        and (:term = '' or locate(lower(:term), lower(c.title)) > 0)
        """;

    @Query(value = MANAGEMENT_SELECT + COURSE_FILTER, countQuery = "select count(c) " + COURSE_FILTER)
    Page<ManagedCourse> managedCourses(Long owner, CourseStatus status, String term, Pageable page);

    @Query(MANAGEMENT_SELECT + " from CourseEntity c where c.id = :id and (:owner is null or c.instructor.id = :owner)")
    Optional<ManagedCourse> managedCourse(Long id, Long owner);

    @Query(value = """
        select count(*),
            count(case when c.status='PUBLISHED' then 1 end),
            count(case when c.status='DRAFT' then 1 end),
            (select count(distinct e.student_id) from enrollments e join courses x on x.id=e.course_id
                where x.instructor_id=:owner and e.status<>'CANCELLED'),
            (select count(*) from enrollments e join courses x on x.id=e.course_id
                where x.instructor_id=:owner and e.status='ACTIVE'),
            (select count(*) from enrollments e join courses x on x.id=e.course_id
                where x.instructor_id=:owner and e.status='COMPLETED'),
            (select count(*) from lessons l join courses x on x.id=l.course_id where x.instructor_id=:owner),
            (select count(*) from quizzes q join courses x on x.id=q.course_id where x.instructor_id=:owner),
            (select count(*) from certificates t join enrollments e on e.id=t.enrollment_id
                join courses x on x.id=e.course_id where x.instructor_id=:owner)
        from courses c where c.instructor_id=:owner
        """, nativeQuery = true)
    Dashboard instructorDashboard(Long owner);

    record OutlineRow(Long moduleId, String moduleTitle, Integer modulePosition,
                      Long lessonId, String lessonTitle, Integer lessonPosition) {}

    @Query("""
        select new com.course_app.Course_App.Repo.CourseRepo$OutlineRow(
            m.id, m.title, m.position, l.id, l.title, l.position)
        from CourseEntity c left join ModuleEntity m on m.course = c
        left join LessonEntity l on l.module = m
        where c.id = :id and c.status = PUBLISHED
        order by m.position, l.position
        """)
    List<OutlineRow> publishedOutline(Long id);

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
