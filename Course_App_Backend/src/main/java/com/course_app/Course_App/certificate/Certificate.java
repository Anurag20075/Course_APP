package com.course_app.Course_App.certificate;

import com.course_app.Course_App.Entity.EnrollmentEntity;
import com.course_app.Course_App.Entity.UserEntity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "certificates")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Certificate {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "enrollment_id", unique = true, updatable = false)
    private EnrollmentEntity enrollment;

    @Column(nullable = false, unique = true, length = 36, updatable = false)
    private String verificationCode;

    // Keep the issued record stable when the course or account is renamed.
    @Column(nullable = false, updatable = false)
    private String recipient;

    @Column(nullable = false, updatable = false)
    private String courseTitle;

    @Column(nullable = false, updatable = false)
    private LocalDateTime completedAt;

    @Column(nullable = false, updatable = false)
    private LocalDateTime issuedAt;

    private LocalDateTime revokedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "revoked_by")
    private UserEntity revokedBy;

    Certificate(EnrollmentEntity enrollment) {
        this.enrollment = enrollment;
        verificationCode = UUID.randomUUID().toString();
        recipient = enrollment.getStudent().getUsername();
        courseTitle = enrollment.getCourse().getTitle();
        completedAt = enrollment.getCompletedAt();
        issuedAt = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
    }

    void revoke(UserEntity admin) {
        if (revokedAt == null) {
            revokedAt = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
            revokedBy = admin;
        }
    }
}
