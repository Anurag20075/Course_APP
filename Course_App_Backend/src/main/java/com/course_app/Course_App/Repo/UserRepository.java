package com.course_app.Course_App.Repo;

import org.springframework.data.jpa.repository.JpaRepository;

import com.course_app.Course_App.Entity.UserEntity;

import java.util.Optional;
import com.course_app.Course_App.Entity.Role;
import com.course_app.Course_App.account.AccountDto.Dashboard;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<UserEntity, Long> {
    Optional<UserEntity> findByEmail(String email);

    Optional<UserEntity> findByUsername(String username);

    boolean existsByEmail(String email);

    boolean existsByUsername(String username);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<UserEntity> findForUpdateById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<UserEntity> findForUpdateByEmail(String email);

    @Query("""
        select u from UserEntity u where (:role is null or u.role = :role)
        and (:suspended is null or u.suspended = :suspended)
        and (:term = '' or locate(lower(:term), lower(u.username)) > 0
             or locate(lower(:term), lower(u.email)) > 0
             or locate(lower(:term), lower(u.displayName)) > 0)
        """)
    Page<UserEntity> search(@Param("term") String term, @Param("role") Role role,
                            @Param("suspended") Boolean suspended, Pageable page);

    @Query(value = """
        SELECT COUNT(*),
               COUNT(CASE WHEN role='STUDENT' THEN 1 END),
               COUNT(CASE WHEN role='INSTRUCTOR' THEN 1 END),
               COUNT(CASE WHEN role='ADMIN' THEN 1 END),
               COUNT(CASE WHEN suspended=1 THEN 1 END),
               (SELECT COUNT(*) FROM instructor_applications WHERE status='PENDING'),
               (SELECT COUNT(*) FROM courses),
               (SELECT COUNT(*) FROM courses WHERE status='PUBLISHED'),
               (SELECT COUNT(*) FROM enrollments WHERE status='ACTIVE'),
               (SELECT COUNT(*) FROM enrollments WHERE status='COMPLETED'),
               (SELECT COUNT(*) FROM quizzes WHERE status='PUBLISHED'),
               (SELECT COUNT(*) FROM certificates WHERE revoked_at IS NULL)
        FROM users
        """, nativeQuery = true)
    Dashboard dashboard();
}
