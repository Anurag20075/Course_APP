CREATE TABLE course_modules (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    course_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    position INT NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_module_course_position UNIQUE (course_id, position),
    CONSTRAINT uk_module_id_course UNIQUE (id, course_id),
    CONSTRAINT chk_module_position CHECK (position > 0),
    CONSTRAINT chk_module_title CHECK (CHAR_LENGTH(TRIM(title)) > 0),
    CONSTRAINT fk_module_course FOREIGN KEY (course_id) REFERENCES courses(id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE lessons (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    module_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT NULL,
    video_id VARCHAR(64) NOT NULL,
    position INT NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_lesson_module_position UNIQUE (module_id, position),
    CONSTRAINT uk_lesson_id_course UNIQUE (id, course_id),
    INDEX ix_lesson_course (course_id),
    INDEX ix_lesson_module_course (module_id, course_id),
    CONSTRAINT chk_lesson_position CHECK (position > 0),
    CONSTRAINT chk_lesson_title CHECK (CHAR_LENGTH(TRIM(title)) > 0),
    CONSTRAINT chk_lesson_video CHECK (CHAR_LENGTH(video_id) = 11
        AND REGEXP_LIKE(video_id, '^[a-zA-Z0-9_-]{11}$', 'c')),
    CONSTRAINT fk_lesson_module_course FOREIGN KEY (module_id, course_id)
        REFERENCES course_modules(id, course_id) ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO course_modules (course_id, title, position)
SELECT id, 'Course Content', 1 FROM courses WHERE video_url IS NOT NULL;

INSERT INTO lessons (module_id, course_id, title, video_id, position)
SELECT m.id, c.id, c.title, c.video_url, 1
FROM courses c JOIN course_modules m ON m.course_id = c.id
WHERE c.video_url IS NOT NULL;
