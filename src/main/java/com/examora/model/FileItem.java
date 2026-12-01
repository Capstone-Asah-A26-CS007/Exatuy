package com.examora.model;

import java.time.LocalDateTime;

/**
 * FileItem — metadata satu baris pada tabel {@code files}.
 *
 * Model ini melengkapi {@code /user/files.jsp} (menu Files siswa) yang selama
 * ini mereferensikan kelas ini dan {@code FileManagementServlet} yang belum ada.
 */
public class FileItem {

    private Integer id;
    private String fileName;
    private String originalName;
    private String filePath;
    private Long fileSize;
    private String fileType;
    private String mimeType;
    private Integer uploaderId;
    private Integer folderId;
    private Integer quizId;
    private String description;
    private Integer downloadCount;
    private Boolean isPublic;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // ===== Aksesor yang dipakai JSP =====

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getOriginalName() {
        return originalName;
    }

    public void setOriginalName(String originalName) {
        this.originalName = originalName;
    }

    public Boolean getIsPublic() {
        return Boolean.TRUE.equals(isPublic);
    }

    public void setIsPublic(Boolean isPublic) {
        this.isPublic = isPublic;
    }

    public Integer getDownloadCount() {
        return downloadCount != null ? downloadCount : 0;
    }

    public void setDownloadCount(Integer downloadCount) {
        this.downloadCount = downloadCount;
    }

    /** Kelas ikon Bootstrap untuk tipe file. */
    public String getFileIconClass() {
        String hint = (mimeType != null ? mimeType : "") + " " + (fileType != null ? fileType : "");
        String h = hint.toLowerCase();
        if (h.contains("pdf")) return "bi-file-earmark-pdf";
        if (h.contains("image") || h.contains("png") || h.contains("jpg") || h.contains("jpeg")
                || h.contains("gif") || h.contains("webp")) return "bi-file-earmark-image";
        if (h.contains("word") || h.contains("document") && h.contains("doc")) return "bi-file-earmark-word";
        if (h.contains("sheet") || h.contains("excel")) return "bi-file-earmark-excel";
        if (h.contains("presentation") || h.contains("powerpoint")) return "bi-file-earmark-slides";
        if (h.contains("zip") || h.contains("rar") || h.contains("archive")) return "bi-file-earmark-zip";
        if (h.contains("text") || h.contains("txt")) return "bi-file-earmark-text";
        if (h.contains("audio")) return "bi-file-earmark-music";
        if (h.contains("video")) return "bi-file-earmark-play";
        return "bi-file-earmark";
    }

    // ===== Kolom tabel files =====

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }

    public Long getFileSize() {
        return fileSize;
    }

    public void setFileSize(Long fileSize) {
        this.fileSize = fileSize;
    }

    public String getFileType() {
        return fileType;
    }

    public void setFileType(String fileType) {
        this.fileType = fileType;
    }

    public String getMimeType() {
        return mimeType;
    }

    public void setMimeType(String mimeType) {
        this.mimeType = mimeType;
    }

    public Integer getUploaderId() {
        return uploaderId;
    }

    public void setUploaderId(Integer uploaderId) {
        this.uploaderId = uploaderId;
    }

    public Integer getFolderId() {
        return folderId;
    }

    public void setFolderId(Integer folderId) {
        this.folderId = folderId;
    }

    public Integer getQuizId() {
        return quizId;
    }

    public void setQuizId(Integer quizId) {
        this.quizId = quizId;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}