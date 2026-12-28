-- Existing accounts retain their identity, role and access.
ALTER TABLE users
    ADD COLUMN display_name VARCHAR(120) NULL,
    ADD COLUMN bio VARCHAR(1000) NULL,
    ADD COLUMN suspended BIT NOT NULL DEFAULT b'0',
    ADD COLUMN token_version BIGINT NOT NULL DEFAULT 0,
    ADD COLUMN former_student BIT NOT NULL DEFAULT b'0',
    ADD INDEX ix_user_role_status (role, suspended, id);

CREATE TABLE instructor_applications (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    applicant_id BIGINT NOT NULL,
    motivation VARCHAR(2000) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'PENDING',
    submitted_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    reviewed_at DATETIME(6) NULL,
    reviewer_id BIGINT NULL,
    feedback VARCHAR(500) NULL,
    pending_user BIGINT GENERATED ALWAYS AS (CASE WHEN status = 'PENDING' THEN applicant_id END) STORED,
    CONSTRAINT uk_application_pending UNIQUE (pending_user),
    INDEX ix_application_queue (status, id),
    INDEX ix_application_history (applicant_id, id),
    CONSTRAINT fk_application_applicant FOREIGN KEY (applicant_id) REFERENCES users(id),
    CONSTRAINT fk_application_reviewer FOREIGN KEY (reviewer_id) REFERENCES users(id),
    CONSTRAINT chk_application_review CHECK (
        (CAST(status AS BINARY) = 'PENDING' AND reviewer_id IS NULL AND reviewed_at IS NULL)
        OR (CAST(status AS BINARY) IN ('APPROVED','REJECTED') AND reviewer_id IS NOT NULL
            AND reviewer_id <> applicant_id AND reviewed_at IS NOT NULL)
    )
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE account_status_events (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    admin_id BIGINT NOT NULL,
    suspended BIT NOT NULL,
    reason VARCHAR(500) NOT NULL,
    changed_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX ix_status_history (user_id, id),
    CONSTRAINT fk_event_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_event_admin FOREIGN KEY (admin_id) REFERENCES users(id),
    CONSTRAINT chk_event_target CHECK (user_id <> admin_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
