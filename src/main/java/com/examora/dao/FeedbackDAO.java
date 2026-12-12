package com.examora.dao;

import com.examora.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class FeedbackDAO {

    /**
     * Menyimpan feedback siswa setelah menyelesaikan ujian.
     * sentiment_label dibiarkan NULL untuk diproses terpisah.
     */
    public boolean createFeedback(
            int attemptId,
            int studentId,
            int starRating,
            String feedbackText,
            String periodMonth) throws SQLException {

        String sql = "INSERT INTO student_feedbacks " +
                "(attempt_id, student_id, period_month, star_rating, feedback_text, sentiment_label) " +
                "VALUES (?, ?, ?, ?, ?, NULL)";

        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, attemptId);
            stmt.setInt(2, studentId);
            stmt.setString(3, periodMonth);
            stmt.setInt(4, starRating);
            stmt.setString(5, feedbackText);

            return stmt.executeUpdate() > 0;
        }
    }

    /**
     * Mengecek apakah siswa sudah mengirim feedback
     * pada periode bulan tertentu.
     */
    public boolean hasFeedbackThisMonth(
            int studentId,
            String periodMonth) throws SQLException {

        String sql = "SELECT 1 FROM student_feedbacks " +
                "WHERE student_id = ? AND period_month = ? LIMIT 1";

        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, studentId);
            stmt.setString(2, periodMonth);

            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }

    /**
     * Mengecek apakah sebuah attempt sudah memiliki feedback.
     */
    public boolean findByAttemptId(int attemptId) throws SQLException {

        String sql = "SELECT 1 FROM student_feedbacks " +
                "WHERE attempt_id = ? LIMIT 1";

        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, attemptId);

            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next();
            }
        }
    }
}