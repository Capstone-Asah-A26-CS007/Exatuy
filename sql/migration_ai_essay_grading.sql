-- ============================================================
-- Penilaian Esai Otomatis Berbasis AI (Desember 2026 - #1)
-- ------------------------------------------------------------
-- Menambahkan kolom:
--   submissions.ai_graded    : penanda submission punya esai dinilai AI
--   submissions.needs_review : penanda submission perlu review manual
--   answers.ai_score         : skor AI (0-100) untuk jawaban esai
--   answers.ai_reason        : alasan penilaian AI
--   answers.needs_review     : flag jawaban esai perlu review manual
--   questions.question_type  : tipe soal ('multiple_choice' / 'essay')
-- Serta memperluas selected_answer & correct_answer dari CHAR(1) ke TEXT
-- agar jawaban & kunci esai tidak terpotong.
--
-- Idempotent: aman dijalankan berulang.
-- ============================================================

DELIMITER //

DROP PROCEDURE IF EXISTS migrate_ai_essay_grading //
CREATE PROCEDURE migrate_ai_essay_grading()
BEGIN
    -- 1. Kolom flagging pada submissions
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE() AND table_name = 'submissions'
                     AND column_name = 'ai_graded') THEN
        ALTER TABLE submissions ADD COLUMN ai_graded TINYINT(1) NOT NULL DEFAULT 0
            COMMENT 'Menandai submission memiliki soal esai yang dinilai AI';
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE() AND table_name = 'submissions'
                     AND column_name = 'needs_review') THEN
        ALTER TABLE submissions ADD COLUMN needs_review TINYINT(1) NOT NULL DEFAULT 0
            COMMENT 'Menandai submission perlu review manual pengajar';
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.statistics
                   WHERE table_schema = DATABASE() AND table_name = 'submissions'
                     AND index_name = 'idx_submissions_needs_review') THEN
        ALTER TABLE submissions ADD INDEX idx_submissions_needs_review (quiz_id, needs_review);
    END IF;

    -- 2. Kolom metadata penilaian AI pada answers + perluas selected_answer untuk esai
    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = DATABASE() AND table_name = 'answers'
                 AND column_name = 'selected_answer'
                 AND data_type = 'char') THEN
        ALTER TABLE answers MODIFY COLUMN selected_answer TEXT DEFAULT NULL
            COMMENT 'Pilihan A/B/C/D atau teks jawaban esai';
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE() AND table_name = 'answers'
                     AND column_name = 'ai_score') THEN
        ALTER TABLE answers ADD COLUMN ai_score DECIMAL(5,2) DEFAULT NULL
            COMMENT 'Skor AI (0-100) untuk jawaban esai';
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE() AND table_name = 'answers'
                     AND column_name = 'ai_reason') THEN
        ALTER TABLE answers ADD COLUMN ai_reason TEXT DEFAULT NULL
            COMMENT 'Alasan penilaian AI untuk jawaban esai';
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE() AND table_name = 'answers'
                     AND column_name = 'needs_review') THEN
        ALTER TABLE answers ADD COLUMN needs_review TINYINT(1) NOT NULL DEFAULT 0
            COMMENT 'Flag jawaban esai perlu review manual pengajar';
    END IF;

    -- 3. Kolom question_type pada questions + perluas correct_answer & nullable options
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE() AND table_name = 'questions'
                     AND column_name = 'question_type') THEN
        ALTER TABLE questions ADD COLUMN question_type VARCHAR(30) NOT NULL DEFAULT 'multiple_choice'
            COMMENT 'Tipe soal: multiple_choice atau essay';
    END IF;

    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = DATABASE() AND table_name = 'questions'
                 AND column_name = 'correct_answer'
                 AND data_type = 'char') THEN
        ALTER TABLE questions MODIFY COLUMN correct_answer TEXT NOT NULL
            COMMENT 'Kunci jawaban: A/B/C/D atau teks kunci esai';
    END IF;

    IF EXISTS (SELECT 1 FROM information_schema.columns
               WHERE table_schema = DATABASE() AND table_name = 'questions'
                 AND column_name = 'option_a'
                 AND is_nullable = 'NO') THEN
        ALTER TABLE questions
            MODIFY COLUMN option_a TEXT DEFAULT NULL,
            MODIFY COLUMN option_b TEXT DEFAULT NULL,
            MODIFY COLUMN option_c TEXT DEFAULT NULL,
            MODIFY COLUMN option_d TEXT DEFAULT NULL;
    END IF;
END //

DELIMITER ;

CALL migrate_ai_essay_grading();
DROP PROCEDURE IF EXISTS migrate_ai_essay_grading;
