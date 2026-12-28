package com.course_app.Course_App.certificate;

import com.course_app.Course_App.Entity.*;
import com.course_app.Course_App.Repo.EnrollmentRepository;
import com.course_app.Course_App.Repo.UserRepository;
import com.course_app.Course_App.certificate.CertificateDto.*;
import java.net.URI;
import java.security.Principal;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(readOnly = true)
public class CertificateService {
    private final CertificateRepository certificates;
    private final EnrollmentRepository enrollments;
    private final UserRepository users;
    private final String verificationBase;

    public CertificateService(CertificateRepository certificates, EnrollmentRepository enrollments,
                              UserRepository users, @Value("${certificates.base-url}") String baseUrl) {
        this.certificates = certificates;
        this.enrollments = enrollments;
        this.users = users;
        URI base = URI.create(baseUrl);
        if (base.getHost() == null || !List.of("http", "https").contains(base.getScheme())
                || base.getUserInfo() != null || base.getQuery() != null || base.getFragment() != null
                || base.toASCIIString().length() > 180) {
            throw new IllegalArgumentException("Invalid certificate base URL");
        }
        verificationBase = base.toASCIIString().replaceAll("/+$", "") + "/certificates/verify/";
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Issued issue(Long courseId, Principal principal) {
        var student = account(principal, Role.STUDENT);
        var enrollment = enrollments.findForUpdateByStudentIdAndCourseId(student.getId(), courseId)
                .orElseThrow(CertificateService::missing);
        requireCompletion(enrollment);
        // The enrollment lock serializes concurrent requests, even when no certificate exists yet.
        var certificate = certificates.findByEnrollmentId(enrollment.getId())
                .orElseGet(() -> certificates.saveAndFlush(new Certificate(enrollment)));
        requireValid(certificate);
        return view(certificate);
    }

    public List<Issued> list(Principal principal) {
        var student = account(principal, Role.STUDENT);
        return certificates.findByEnrollmentStudentIdOrderByIssuedAtDesc(student.getId())
                .stream().map(this::view).toList();
    }

    public Issued forDownload(Long courseId, Principal principal) {
        var student = account(principal, Role.STUDENT);
        var enrollment = enrollments.findByStudentIdAndCourseId(student.getId(), courseId)
                .orElseThrow(CertificateService::missing);
        requireCompletion(enrollment);
        var certificate = certificates.findByEnrollmentId(enrollment.getId()).orElseThrow(CertificateService::missing);
        requireValid(certificate);
        return view(certificate);
    }

    public Verification verify(String code) {
        var certificate = certificates.findByVerificationCode(canonical(code)).orElseThrow(CertificateService::missing);
        if (certificate.getRevokedAt() != null) {
            return new Verification(Status.REVOKED, null, null, null, null);
        }
        return new Verification(Status.VALID, certificate.getRecipient(), certificate.getCourseTitle(),
                certificate.getCompletedAt(), certificate.getIssuedAt());
    }

    @Transactional
    public void revoke(String code, Principal principal) {
        var admin = account(principal, Role.ADMIN);
        certificates.findForUpdateByVerificationCode(canonical(code))
                .orElseThrow(CertificateService::missing).revoke(admin);
    }

    private String canonical(String code) {
        try {
            var id = UUID.fromString(code).toString();
            if (id.equalsIgnoreCase(code)) return id;
        } catch (IllegalArgumentException ignored) {
            // Malformed and unknown IDs return the same response.
        }
        throw missing();
    }

    private Issued view(Certificate c) {
        return new Issued(c.getEnrollment().getCourse().getId(), c.getVerificationCode(),
                verificationBase + c.getVerificationCode(), c.getRevokedAt() == null ? Status.VALID : Status.REVOKED,
                c.getRecipient(), c.getCourseTitle(), c.getCompletedAt(), c.getIssuedAt());
    }

    private UserEntity account(Principal principal, Role role) {
        if (principal == null) throw new AccessDeniedException("Authentication required");
        return users.findByEmail(principal.getName()).filter(u -> role == Role.STUDENT ? u.canAccessLearning() : u.getRole() == role)
                .orElseThrow(() -> new AccessDeniedException("Access denied"));
    }

    private void requireCompletion(EnrollmentEntity row) {
        if (row.getStatus() != EnrollmentStatus.COMPLETED || row.getCompletedAt() == null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Complete the course first");
        }
    }

    private void requireValid(Certificate certificate) {
        if (certificate.getRevokedAt() != null) {
            throw new ResponseStatusException(HttpStatus.GONE, "Certificate revoked");
        }
    }

    private static ResponseStatusException missing() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Certificate not found");
    }
}
