CREATE TABLE IF NOT EXISTS student_feedbacks (
    id INT AUTO_INCREMENT PRIMARY KEY,
    attempt_id INT NOT NULL,
    student_id INT NOT NULL,

    star_rating TINYINT NOT NULL,
    feedback_text TEXT NOT NULL,
    sentiment_label VARCHAR(20) DEFAULT NULL,

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT chk_student_feedback_rating
        CHECK (star_rating BETWEEN 1 AND 5),

    CONSTRAINT uq_student_feedback_attempt
        UNIQUE (attempt_id),

    CONSTRAINT fk_student_feedback_student
        FOREIGN KEY (student_id) REFERENCES users(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_student_feedback_attempt
        FOREIGN KEY (attempt_id) REFERENCES submissions(id)
        ON DELETE CASCADE,

    INDEX idx_student_feedback_student (student_id),
    INDEX idx_student_feedback_created (created_at)
) ENGINE=InnoDB;