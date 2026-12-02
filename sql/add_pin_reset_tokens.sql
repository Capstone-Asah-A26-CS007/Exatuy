-- Tabel token reset PIN self-service (item A1: "lupa PIN").
-- Aman dijalankan berulang (idempoten).

CREATE TABLE IF NOT EXISTS pin_reset_tokens (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    token_hash VARCHAR(64) NOT NULL COMMENT 'SHA-256 hex dari token mentah (token mentah tidak disimpan)',
    expires_at DATETIME NOT NULL,
    used_at DATETIME DEFAULT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_pin_reset_hash (token_hash),
    INDEX idx_pin_reset_user (user_id),
    CONSTRAINT fk_pin_reset_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB;
