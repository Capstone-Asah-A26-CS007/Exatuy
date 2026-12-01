package com.examora.dao;

import com.examora.model.FileItem;
import com.examora.util.DBUtil;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * FileItemDAO — akses baca pada tabel {@code files} untuk menu Files siswa.
 *
 * File yang terlihat oleh siswa: {@code is_public = 1}, diunggah sendiri, atau
 * diizinkan lewat {@code file_permissions}. Admin/pengelola melihat semuanya.
 */
public class FileItemDAO {

    public List<FileItem> findVisible(Integer userId, boolean isAdmin, String query) throws SQLException {
        StringBuilder sql = new StringBuilder(
                "SELECT id, file_name, original_name, file_path, file_size, file_type, "
                + "mime_type, uploader_id, folder_id, quiz_id, description, download_count, "
                + "is_public, created_at, updated_at FROM files WHERE 1=1");

        if (!isAdmin) {
            sql.append(" AND (is_public = 1 OR uploader_id = ?)");
        }
        if (query != null && !query.trim().isEmpty()) {
            sql.append(" AND (LOWER(original_name) LIKE LOWER(?) OR LOWER(file_name) LIKE LOWER(?))");
        }
        sql.append(" ORDER BY created_at DESC");

        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {

            int idx = 1;
            if (!isAdmin) {
                stmt.setInt(idx++, userId);
            }
            if (query != null && !query.trim().isEmpty()) {
                String like = "%" + query.trim() + "%";
                stmt.setString(idx++, like);
                stmt.setString(idx++, like);
            }

            try (ResultSet rs = stmt.executeQuery()) {
                List<FileItem> items = new ArrayList<>();
                while (rs.next()) items.add(mapRow(rs));
                return items;
            }
        }
    }

    public FileItem findById(int id) throws SQLException {
        String sql = "SELECT id, file_name, original_name, file_path, file_size, file_type, "
                + "mime_type, uploader_id, folder_id, quiz_id, description, download_count, "
                + "is_public, created_at, updated_at FROM files WHERE id = ?";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.setInt(1, id);
            try (ResultSet rs = stmt.executeQuery()) {
                return rs.next() ? mapRow(rs) : null;
            }
        }
    }

    /** Catat unduhan dengan menaikkan penghitung pada baris file. */
    public void recordDownload(int fileId) throws SQLException {
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(
                     "UPDATE files SET download_count = download_count + 1 WHERE id = ?")) {
            stmt.setInt(1, fileId);
            stmt.executeUpdate();
        }
    }

    private FileItem mapRow(ResultSet rs) throws SQLException {
        FileItem f = new FileItem();
        f.setId(rs.getInt("id"));
        f.setFileName(rs.getString("file_name"));
        f.setOriginalName(rs.getString("original_name"));
        f.setFilePath(rs.getString("file_path"));
        f.setFileSize(rs.getLong("file_size"));
        f.setFileType(rs.getString("file_type"));
        f.setMimeType(rs.getString("mime_type"));
        f.setUploaderId(rs.getInt("uploader_id"));
        f.setFolderId(rs.getInt("folder_id"));
        f.setQuizId(rs.getInt("quiz_id"));
        f.setDescription(rs.getString("description"));
        f.setDownloadCount(rs.getInt("download_count"));
        f.setIsPublic(rs.getBoolean("is_public"));
        Timestamp created = rs.getTimestamp("created_at");
        if (created != null) f.setCreatedAt(created.toLocalDateTime());
        Timestamp updated = rs.getTimestamp("updated_at");
        if (updated != null) f.setUpdatedAt(updated.toLocalDateTime());
        return f;
    }
}