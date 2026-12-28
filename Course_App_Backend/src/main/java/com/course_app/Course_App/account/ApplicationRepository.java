package com.course_app.Course_App.account;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;

public interface ApplicationRepository extends JpaRepository<InstructorApplication, Long> {
    boolean existsByApplicantIdAndStatus(Long id, InstructorApplication.Status status);
    Page<InstructorApplication> findByApplicantId(Long applicantId, Pageable page);

    @EntityGraph(attributePaths = "applicant")
    Page<InstructorApplication> findByStatus(InstructorApplication.Status status, Pageable page);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<InstructorApplication> findForUpdateById(Long id);
}
