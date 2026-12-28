CREATE TABLE quizzes (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    course_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    pass_percentage INT NOT NULL,
    max_attempts INT NOT NULL,
    CONSTRAINT uk_quiz_course UNIQUE (id, course_id),
    INDEX ix_quiz_catalog (course_id, status, id),
    CONSTRAINT fk_quiz_course FOREIGN KEY (course_id) REFERENCES courses(id),
    CONSTRAINT chk_quiz_status CHECK (CAST(status AS BINARY) IN ('DRAFT','PUBLISHED','ARCHIVED')),
    CONSTRAINT chk_quiz_rules CHECK (pass_percentage BETWEEN 1 AND 100 AND max_attempts BETWEEN 1 AND 100)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE quiz_questions (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    quiz_id BIGINT NOT NULL,
    prompt VARCHAR(2000) NOT NULL,
    correct_index INT NOT NULL,
    CONSTRAINT uk_question_quiz UNIQUE (id, quiz_id),
    CONSTRAINT fk_question_quiz FOREIGN KEY (quiz_id) REFERENCES quizzes(id),
    CONSTRAINT chk_correct_index CHECK (correct_index BETWEEN 0 AND 9)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE quiz_options (
    question_id BIGINT NOT NULL,
    option_index INT NOT NULL,
    option_text VARCHAR(500) NOT NULL,
    PRIMARY KEY (question_id, option_index),
    CONSTRAINT fk_option_question FOREIGN KEY (question_id) REFERENCES quiz_questions(id),
    CONSTRAINT chk_option_index CHECK (option_index BETWEEN 0 AND 9)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE quiz_attempts (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
    quiz_id BIGINT NOT NULL,
    enrollment_id BIGINT NOT NULL,
    course_id BIGINT NOT NULL,
    attempt_number INT NOT NULL,
    correct_count INT NOT NULL,
    total_questions INT NOT NULL,
    submitted_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT uk_quiz_attempt UNIQUE (enrollment_id, quiz_id, attempt_number),
    CONSTRAINT uk_attempt_quiz UNIQUE (id, quiz_id),
    CONSTRAINT fk_attempt_quiz FOREIGN KEY (quiz_id, course_id) REFERENCES quizzes(id, course_id),
    CONSTRAINT fk_attempt_enrollment FOREIGN KEY (enrollment_id, course_id) REFERENCES enrollments(id, course_id),
    CONSTRAINT chk_quiz_attempt CHECK (attempt_number BETWEEN 1 AND 100 AND total_questions BETWEEN 1 AND 100
        AND correct_count BETWEEN 0 AND total_questions)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE quiz_answers (
    attempt_id BIGINT NOT NULL,
    quiz_id BIGINT NOT NULL,
    question_id BIGINT NOT NULL,
    option_index INT NOT NULL,
    PRIMARY KEY (attempt_id, question_id),
    CONSTRAINT fk_answer_attempt FOREIGN KEY (attempt_id, quiz_id) REFERENCES quiz_attempts(id, quiz_id),
    CONSTRAINT fk_answer_question FOREIGN KEY (question_id, quiz_id) REFERENCES quiz_questions(id, quiz_id),
    CONSTRAINT fk_answer_option FOREIGN KEY (question_id, option_index) REFERENCES quiz_options(question_id, option_index)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
