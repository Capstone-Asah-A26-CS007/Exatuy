
CREATE TABLE IF NOT EXISTS testimonials (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    rating TINYINT NOT NULL,
    content TEXT NOT NULL,

    status ENUM('pending', 'published', 'rejected')
        NOT NULL DEFAULT 'pending',

    moderated_by INT DEFAULT NULL,
    moderated_at DATETIME DEFAULT NULL,

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP,

    CONSTRAINT chk_testimonials_rating
        CHECK (rating BETWEEN 1 AND 5),

    CONSTRAINT fk_testimonials_user
        FOREIGN KEY (user_id) REFERENCES users(id)
        ON DELETE CASCADE,

    CONSTRAINT fk_testimonials_moderator
        FOREIGN KEY (moderated_by) REFERENCES users(id)
        ON DELETE SET NULL,

    INDEX idx_testimonials_status (status),
    INDEX idx_testimonials_created_at (created_at)
);
