CREATE TABLE certificates (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    enrollment_id BIGINT NOT NULL,
    verification_code VARCHAR(36) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
    recipient VARCHAR(255) NOT NULL,
    course_title VARCHAR(255) NOT NULL,
    completed_at DATETIME(6) NOT NULL,
    issued_at DATETIME(6) NOT NULL,
    revoked_at DATETIME(6) NULL,
    revoked_by BIGINT NULL,
    CONSTRAINT uk_certificate_enrollment UNIQUE (enrollment_id),
    CONSTRAINT uk_certificate_code UNIQUE (verification_code),
    CONSTRAINT fk_certificate_enrollment FOREIGN KEY (enrollment_id) REFERENCES enrollments(id) ON DELETE RESTRICT,
    CONSTRAINT fk_certificate_revoker FOREIGN KEY (revoked_by) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT chk_certificate_revocation CHECK (
        (revoked_at IS NULL AND revoked_by IS NULL)
        OR (revoked_at IS NOT NULL AND revoked_by IS NOT NULL)
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
