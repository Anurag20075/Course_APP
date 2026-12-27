CREATE TABLE enrollments (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    student_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    enrolled_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    completed_at DATETIME(6) NULL,
    CONSTRAINT uk_enrollment_student_course UNIQUE (student_id, course_id),
    CONSTRAINT uk_enrollment_id_course UNIQUE (id, course_id),
    INDEX ix_enrollment_course_status (course_id, status),
    CONSTRAINT fk_enrollment_student FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE RESTRICT,
    CONSTRAINT fk_enrollment_course FOREIGN KEY (course_id) REFERENCES courses(id) ON DELETE RESTRICT,
    CONSTRAINT chk_enrollment_state CHECK (
        (CAST(status AS BINARY) IN ('ACTIVE', 'CANCELLED') AND completed_at IS NULL)
        OR (CAST(status AS BINARY) = 'COMPLETED' AND completed_at IS NOT NULL AND completed_at >= enrolled_at)
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
