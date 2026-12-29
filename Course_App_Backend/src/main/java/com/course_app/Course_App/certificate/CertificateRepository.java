package com.course_app.Course_App.certificate;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {
    @Query("""
        select c from Certificate c where (:courseId is null or c.enrollment.course.id = :courseId)
        and (:revoked is null or (:revoked = true and c.revokedAt is not null)
             or (:revoked = false and c.revokedAt is null))
        and (:term = '' or locate(lower(:term), lower(c.recipient)) > 0
             or locate(lower(:term), lower(c.courseTitle)) > 0
             or locate(lower(:term), lower(c.verificationCode)) > 0)
        """)
    Page<Certificate> search(Long courseId, Boolean revoked, String term, Pageable page);

    Optional<Certificate> findByEnrollmentId(Long enrollmentId);
    Optional<Certificate> findByVerificationCode(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Certificate> findForUpdateByVerificationCode(String code);

    @EntityGraph(attributePaths = {"enrollment", "enrollment.course"})
    List<Certificate> findByEnrollmentStudentIdOrderByIssuedAtDesc(Long studentId);
}
