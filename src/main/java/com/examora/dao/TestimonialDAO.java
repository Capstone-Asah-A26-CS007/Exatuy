
package com.examora.dao;

import com.examora.model.Testimonial;
import com.examora.util.DBUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TestimonialDAO {

    // Menyimpan ulasan baru dari siswa
    public Testimonial create(Testimonial testimonial) throws SQLException {
        String sql = "INSERT INTO testimonials " +
                "(user_id, rating, content) VALUES (?, ?, ?)";

        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setInt(1, testimonial.getUserId());
            stmt.setInt(2, testimonial.getRating());
            stmt.setString(3, testimonial.getContent());

            int affectedRows = stmt.executeUpdate();

            if (affectedRows == 0) {
                throw new SQLException("Gagal menyimpan testimonial");
            }

            try (ResultSet rs = stmt.getGeneratedKeys()) {
                if (rs.next()) {
                    testimonial.setId(rs.getInt(1));
                }
            }
        }

        return testimonial;
    }

    // Mengambil seluruh ulasan untuk admin
    public List<Testimonial> findAll() throws SQLException {
        String sql = "SELECT t.*, u.name AS user_name " +
                "FROM testimonials t " +
                "JOIN users u ON t.user_id = u.id " +
                "ORDER BY t.created_at DESC";

        List<Testimonial> testimonials = new ArrayList<>();

        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                testimonials.add(mapResultSet(rs));
            }
        }

        return testimonials;
    }

    /**
     * Hitung ulasan seorang siswa dalam {@code hours} jam terakhir — dipakai
     * sebagai guard anti-spam (batasi satu ulasan per periode).
     */
    public int countRecentByUser(int userId, int hours) throws SQLException {
        String sql = "SELECT COUNT(*) FROM testimonials "
                + "WHERE user_id = ? AND created_at > (NOW() - INTERVAL ? HOUR)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setInt(2, hours);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    // Mengambil ulasan yang sudah dipublikasikan
    public List<Testimonial> findPublished() throws SQLException {
        String sql = "SELECT t.*, u.name AS user_name " +
                "FROM testimonials t " +
                "JOIN users u ON t.user_id = u.id " +
                "WHERE t.status = 'published' " +
                "ORDER BY t.created_at DESC";

        List<Testimonial> testimonials = new ArrayList<>();

        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {

            while (rs.next()) {
                testimonials.add(mapResultSet(rs));
            }
        }

        return testimonials;
    }

    // Mengubah status ulasan melalui moderasi admin
    public boolean moderate(int id, String status, int adminId)
            throws SQLException {

        if (!"published".equals(status) && !"rejected".equals(status)) {
            throw new IllegalArgumentException("Status moderasi tidak valid");
        }

        String sql = "UPDATE testimonials " +
                "SET status = ?, moderated_by = ?, moderated_at = NOW() " +
                "WHERE id = ?";

        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, status);
            stmt.setInt(2, adminId);
            stmt.setInt(3, id);

            return stmt.executeUpdate() > 0;
        }
    }

    // Mengubah data ResultSet menjadi objek Testimonial
    private Testimonial mapResultSet(ResultSet rs) throws SQLException {
        Testimonial testimonial = new Testimonial();

        testimonial.setId(rs.getInt("id"));
        testimonial.setUserId(rs.getInt("user_id"));
        testimonial.setUserName(rs.getString("user_name"));
        testimonial.setRating(rs.getInt("rating"));
        testimonial.setContent(rs.getString("content"));
        testimonial.setStatus(rs.getString("status"));

        int moderatorId = rs.getInt("moderated_by");
        if (!rs.wasNull()) {
            testimonial.setModeratedBy(moderatorId);
        }

        testimonial.setModeratedAt(rs.getTimestamp("moderated_at"));
        testimonial.setCreatedAt(rs.getTimestamp("created_at"));
        testimonial.setUpdatedAt(rs.getTimestamp("updated_at"));

        return testimonial;
    }
}
