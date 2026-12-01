-- ============================================================
-- Pembayaran manual via transfer bank + bukti TF
-- ------------------------------------------------------------
-- Menambahkan:
--   transactions.payment_proof            : path bukti transfer (siswa)
--   transactions.transfer_confirmed_by    : admin/owner yang menyetujui
--   transactions.transfer_confirmed_at    : waktu konfirmasi
--   payment_settings.bank_account_*       : rekening tujuan transfer
--
-- Idempotent: aman dijalankan berulang.
-- ============================================================

DELIMITER //

DROP PROCEDURE IF EXISTS migrate_transfer_payment //
CREATE PROCEDURE migrate_transfer_payment()
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE() AND table_name = 'transactions'
                     AND column_name = 'payment_proof') THEN
        ALTER TABLE transactions ADD COLUMN payment_proof VARCHAR(500) DEFAULT NULL
            COMMENT 'Path bukti transfer yang diunggah siswa';
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE() AND table_name = 'transactions'
                     AND column_name = 'transfer_confirmed_by') THEN
        ALTER TABLE transactions ADD COLUMN transfer_confirmed_by INT DEFAULT NULL
            COMMENT 'Admin/owner yang menyetujui transfer';
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE() AND table_name = 'transactions'
                     AND column_name = 'transfer_confirmed_at') THEN
        ALTER TABLE transactions ADD COLUMN transfer_confirmed_at DATETIME DEFAULT NULL
            COMMENT 'Waktu konfirmasi transfer';
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE() AND table_name = 'payment_settings'
                     AND column_name = 'bank_account_name') THEN
        ALTER TABLE payment_settings ADD COLUMN bank_account_name VARCHAR(120) DEFAULT NULL
            COMMENT 'Nama bank tujuan transfer';
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE() AND table_name = 'payment_settings'
                     AND column_name = 'bank_account_number') THEN
        ALTER TABLE payment_settings ADD COLUMN bank_account_number VARCHAR(40) DEFAULT NULL
            COMMENT 'Nomor rekening tujuan transfer';
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
                   WHERE table_schema = DATABASE() AND table_name = 'payment_settings'
                     AND column_name = 'bank_account_holder') THEN
        ALTER TABLE payment_settings ADD COLUMN bank_account_holder VARCHAR(120) DEFAULT NULL
            COMMENT 'Nama pemilik rekening tujuan transfer';
    END IF;
END //

DELIMITER ;

CALL migrate_transfer_payment();
DROP PROCEDURE IF EXISTS migrate_transfer_payment;