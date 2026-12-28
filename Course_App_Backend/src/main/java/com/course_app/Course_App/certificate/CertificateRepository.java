package com.course_app.Course_App.certificate;

import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface CertificateRepository extends JpaRepository<Certificate, Long> {
    Optional<Certificate> findByEnrollmentId(Long enrollmentId);
    Optional<Certificate> findByVerificationCode(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<Certificate> findForUpdateByVerificationCode(String code);

    @EntityGraph(attributePaths = {"enrollment", "enrollment.course"})
    List<Certificate> findByEnrollmentStudentIdOrderByIssuedAtDesc(Long studentId);
}
