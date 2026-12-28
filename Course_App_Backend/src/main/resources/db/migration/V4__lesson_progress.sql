CREATE TABLE lesson_progress (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    enrollment_id BIGINT NOT NULL,
    lesson_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    completed_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_progress_enrollment_lesson UNIQUE (enrollment_id, lesson_id),
    INDEX ix_progress_enrollment_course (enrollment_id, course_id),
    INDEX ix_progress_lesson_course (lesson_id, course_id),
    CONSTRAINT fk_progress_enrollment_course FOREIGN KEY (enrollment_id, course_id)
        REFERENCES enrollments(id, course_id) ON DELETE RESTRICT ON UPDATE RESTRICT,
    CONSTRAINT fk_progress_lesson_course FOREIGN KEY (lesson_id, course_id)
        REFERENCES lessons(id, course_id) ON DELETE RESTRICT ON UPDATE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
