-- Fresh MySQL 8.0.16+ databases only. Never baseline a populated legacy schema at V1.
CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    email VARCHAR(255) NOT NULL,
    username VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(255) NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_users_email UNIQUE (email),
    CONSTRAINT uk_users_username UNIQUE (username),
    CONSTRAINT chk_username CHECK (CHAR_LENGTH(TRIM(username)) > 0),
    CONSTRAINT chk_user_role CHECK (CAST(role AS BINARY) IN ('STUDENT','INSTRUCTOR','ADMIN'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE courses (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    title VARCHAR(255) NOT NULL,
    description TEXT NOT NULL,
    instructor_id BIGINT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    video_url VARCHAR(255) NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_courses_title UNIQUE (title),
    CONSTRAINT chk_course_title CHECK (CHAR_LENGTH(TRIM(title)) > 0),
    CONSTRAINT chk_course_status CHECK (CAST(status AS BINARY) IN ('DRAFT','PUBLISHED')),
    CONSTRAINT chk_course_video CHECK (
        (status = 'DRAFT' AND video_url IS NULL)
        OR (video_url IS NOT NULL AND CHAR_LENGTH(video_url) = 11
            AND REGEXP_LIKE(video_url, '^[a-zA-Z0-9_-]{11}$', 'c'))
    ),
    INDEX ix_courses_owner_status (instructor_id, status),
    INDEX ix_courses_catalog (status, created_at, id),
    CONSTRAINT fk_courses_owner FOREIGN KEY (instructor_id)
        REFERENCES users(id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
