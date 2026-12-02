package com.examora.dao;

import com.examora.util.DBUtil;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDateTime;

/**
 * PinResetDAO — token reset PIN self-service (item A1).
 *
 * <p>Token mentah hanya dikirim ke siswa lewat email; yang disimpan di DB adalah
 * hash SHA-256-nya, sehingga bocornya isi tabel tidak langsung memberi token yang
 * bisa dipakai.</p>
 */
public class PinResetDAO {

    /** Batalkan semua token yang masih terbuka untuk user (saat membuat token baru). */
    public void invalidateOpenTokens(int userId) throws SQLException {
        String sql = "UPDATE pin_reset_tokens SET used_at = NOW() WHERE user_id = ? AND used_at IS NULL";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.executeUpdate();
        }
    }

    public void createToken(int userId, String tokenHash, LocalDateTime expiresAt) throws SQLException {
        String sql = "INSERT INTO pin_reset_tokens (user_id, token_hash, expires_at) VALUES (?, ?, ?)";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, userId);
            stmt.setString(2, tokenHash);
            stmt.setTimestamp(3, Timestamp.valueOf(expiresAt));
            stmt.executeUpdate();
        }
    }

    /** @return user_id bila token valid (belum dipakai & belum kedaluwarsa), selain itu null. */
    public Integer findValidUserId(String tokenHash) throws SQLException {
        String sql = "SELECT user_id FROM pin_reset_tokens "
                + "WHERE token_hash = ? AND used_at IS NULL AND expires_at > NOW() "
                + "ORDER BY id DESC LIMIT 1";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, tokenHash);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    public void markUsed(String tokenHash) throws SQLException {
        String sql = "UPDATE pin_reset_tokens SET used_at = NOW() WHERE token_hash = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setString(1, tokenHash);
            stmt.executeUpdate();
        }
    }

    /** SHA-256 hex — dipakai untuk menyimpan & mencari token. */
    public static String sha256Hex(String value) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(Character.forDigit((b >> 4) & 0xF, 16));
                sb.append(Character.forDigit(b & 0xF, 16));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new IllegalStateException("SHA-256 tidak tersedia", e);
        }
    }
}
