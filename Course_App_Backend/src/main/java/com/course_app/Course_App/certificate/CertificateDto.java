package com.course_app.Course_App.certificate;

import java.time.LocalDateTime;

public final class CertificateDto {
    private CertificateDto() {}

    public enum Status { VALID, REVOKED }

    public record Issued(Long courseId, String verificationCode, String verificationUrl, Status status,
                         String recipient, String courseTitle, LocalDateTime completedAt, LocalDateTime issuedAt) {}

    public record Verification(Status status, String recipient, String courseTitle,
                               LocalDateTime completedAt, LocalDateTime issuedAt) {}
}
