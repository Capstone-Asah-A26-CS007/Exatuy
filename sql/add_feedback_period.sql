-- Migration: monthly student feedback limit
-- Default feedback window starts on day 25.

ALTER TABLE student_feedbacks
ADD COLUMN period_month CHAR(7) NULL AFTER attempt_id;

-- Preserve existing feedback by deriving its month from created_at.
UPDATE student_feedbacks
SET period_month = DATE_FORMAT(created_at, '%Y-%m')
WHERE period_month IS NULL;

ALTER TABLE student_feedbacks
MODIFY COLUMN period_month CHAR(7) NOT NULL;

-- One feedback per student per calendar month.
ALTER TABLE student_feedbacks
ADD CONSTRAINT uq_student_feedback_student_month
UNIQUE (student_id, period_month);

-- Add default window configuration without overwriting an existing value.
INSERT INTO app_settings (setting_key, setting_value, description)
VALUES (
    'feedback_window_start_day',
    '25',
    'Day of month when student feedback window opens'
)
ON DUPLICATE KEY UPDATE setting_key = setting_key;