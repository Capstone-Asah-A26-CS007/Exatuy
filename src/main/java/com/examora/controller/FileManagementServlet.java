package com.examora.controller;

import com.examora.dao.FileItemDAO;
import com.examora.model.FileItem;
import com.examora.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.sql.SQLException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * FileManagementServlet — halaman Files siswa + kelola file admin.
 *
 * Dipetakan lewat {@code web.xml} (bukan anotasi) ke {@code /FileManagementServlet}.
 * Aksi GET:
 * <ul>
 *   <li>tanpa parameter / {@code action=list} — daftar file yang terlihat (siswa)</li>
 *   <li>{@code action=search&q=...} — daftar hasil pencarian (siswa)</li>
 *   <li>{@code action=adminList} — panel kelola file (khusus admin/owner/pengajar)</li>
 *   <li>{@code action=download&id=...} — unduh + catat penghitung</li>
 * </ul>
 * Aksi POST (khusus admin/owner/pengajar):
 * <ul>
 *   <li>{@code action=upload} — unggah file baru</li>
 *   <li>{@code action=togglePublic} — ubah visibilitas publik/privat</li>
 *   <li>{@code action=delete} — hapus record dan berkas fisik</li>
 * </ul>
 */
public class FileManagementServlet extends HttpServlet {

    private static final Logger logger = Logger.getLogger(FileManagementServlet.class.getName());
    static final long MAX_UPLOAD_BYTES = 50L * 1024 * 1024; // 50 MB
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx",
            "txt", "csv", "zip", "jpg", "jpeg", "png", "gif", "webp"
    );

    private FileItemDAO fileItemDAO;
    private final Path uploadRootOverride;

    public FileManagementServlet() {
        this(null, null);
    }

    FileManagementServlet(FileItemDAO fileItemDAO, Path uploadRootOverride) {
        this.fileItemDAO = fileItemDAO;
        this.uploadRootOverride = uploadRootOverride;
    }

    @Override
    public void init() {
        if (this.fileItemDAO == null) {
            this.fileItemDAO = new FileItemDAO();
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User user = session != null ? (User) session.getAttribute("user") : null;
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/LoginServlet");
            return;
        }

        String action = request.getParameter("action");
        if ("download".equals(action)) {
            handleDownload(request, response, user);
            return;
        }

        if ("adminList".equals(action)) {
            if (!isAdminUser(user)) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Akses khusus pengelola");
                return;
            }
            handleAdminList(request, response, session, user);
            return;
        }

        boolean isAdmin = isAdminUser(user);
        String query = request.getParameter("q");
        if ("search".equals(action) && query == null) {
            query = "";
        }

        try {
            List<FileItem> files = fileItemDAO.findVisible(user.getId(), isAdmin, query);
            request.setAttribute("files", files);
            request.setAttribute("searchQuery", query);
            request.getRequestDispatcher("/user/files.jsp").forward(request, response);
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Gagal memuat daftar file siswa", e);
            request.setAttribute("error", "Gagal memuat daftar file.");
            request.getRequestDispatcher("/user/files.jsp").forward(request, response);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession(false);
        User user = session != null ? (User) session.getAttribute("user") : null;
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/LoginServlet");
            return;
        }
        if (!isAdminUser(user)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Akses khusus pengelola");
            return;
        }

        String action = request.getParameter("action");
        try {
            if ("upload".equals(action)) {
                handleUpload(request, session, user);
            } else if ("togglePublic".equals(action)) {
                handleTogglePublic(request, session);
            } else if ("delete".equals(action)) {
                handleDelete(request, session);
            } else {
                session.setAttribute("flashError", "Aksi tidak dikenal.");
            }
        } catch (IllegalArgumentException e) {
            session.setAttribute("flashError", e.getMessage());
        } catch (Exception e) {
            logger.log(Level.WARNING, "Gagal memproses aksi file admin: " + action, e);
            session.setAttribute("flashError", "Terjadi kesalahan saat memproses berkas.");
        }
        response.sendRedirect(request.getContextPath() + "/FileManagementServlet?action=adminList");
    }

    private void handleAdminList(HttpServletRequest request, HttpServletResponse response,
                                 HttpSession session, User user)
            throws ServletException, IOException {
        String query = request.getParameter("q");
        Object flashSuccess = session.getAttribute("flashSuccess");
        Object flashError = session.getAttribute("flashError");
        if (flashSuccess != null) {
            request.setAttribute("success", flashSuccess.toString());
            session.removeAttribute("flashSuccess");
        }
        if (flashError != null) {
            request.setAttribute("error", flashError.toString());
            session.removeAttribute("flashError");
        }

        try {
            List<FileItem> files = fileItemDAO.findVisible(user.getId(), true, query);
            int totalFiles = files.size();
            int publicFiles = 0;
            int totalDownloads = 0;
            for (FileItem item : files) {
                if (Boolean.TRUE.equals(item.getIsPublic())) {
                    publicFiles++;
                }
                totalDownloads += item.getDownloadCount();
            }
            request.setAttribute("files", files);
            request.setAttribute("searchQuery", query);
            request.setAttribute("totalFiles", totalFiles);
            request.setAttribute("publicFiles", publicFiles);
            request.setAttribute("totalDownloads", totalDownloads);
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Gagal memuat daftar file admin", e);
            request.setAttribute("files", List.of());
            request.setAttribute("totalFiles", 0);
            request.setAttribute("publicFiles", 0);
            request.setAttribute("totalDownloads", 0);
            request.setAttribute("error", "Gagal memuat daftar file.");
        }
        request.getRequestDispatcher("/admin/files.jsp").forward(request, response);
    }

    private void handleUpload(HttpServletRequest request, HttpSession session, User user)
            throws IOException, ServletException, SQLException {
        Part filePart = request.getPart("file");
        if (filePart == null || filePart.getSize() <= 0) {
            throw new IllegalArgumentException("Pilih file terlebih dahulu.");
        }
        if (filePart.getSize() > MAX_UPLOAD_BYTES) {
            throw new IllegalArgumentException("Ukuran file maksimal 50 MB.");
        }

        String submittedName = extractSubmittedFileName(filePart.getSubmittedFileName());
        String extension = extractExtension(submittedName);
        if (!isAllowedExtension(extension)) {
            throw new IllegalArgumentException(
                    "Format file tidak didukung. Gunakan PDF, Office, TXT, CSV, ZIP, atau gambar (JPG/PNG/GIF/WEBP).");
        }

        String storedName = UUID.randomUUID() + "." + extension;
        Path filesDir = resolveUploadBase().resolve("files").toAbsolutePath().normalize();
        Files.createDirectories(filesDir);
        Path targetPath = filesDir.resolve(storedName).normalize();
        if (!targetPath.startsWith(filesDir)) {
            throw new IllegalArgumentException("Nama file tidak valid.");
        }

        try (InputStream in = filePart.getInputStream()) {
            Files.copy(in, targetPath, StandardCopyOption.REPLACE_EXISTING);
        }

        String description = request.getParameter("description");
        String isPublicParam = request.getParameter("isPublic");
        boolean isPublic = "true".equalsIgnoreCase(isPublicParam) || "on".equalsIgnoreCase(isPublicParam);

        String mimeType = filePart.getContentType();
        if (mimeType == null || mimeType.isBlank()) {
            mimeType = "application/octet-stream";
        }

        FileItem item = new FileItem();
        item.setFileName(storedName);
        item.setOriginalName(submittedName);
        item.setFilePath("files/" + storedName);
        item.setFileSize(filePart.getSize());
        item.setFileType(classifyFileType(extension));
        item.setMimeType(mimeType);
        item.setUploaderId(user.getId() != null ? user.getId() : 1);
        item.setDescription(description != null ? description.trim() : null);
        item.setIsPublic(isPublic);

        try {
            fileItemDAO.create(item);
        } catch (SQLException e) {
            Files.deleteIfExists(targetPath);
            throw e;
        }
        session.setAttribute("flashSuccess", "File \"" + submittedName + "\" berhasil diunggah.");
    }

    private void handleTogglePublic(HttpServletRequest request, HttpSession session)
            throws SQLException {
        int id = parseFileId(request.getParameter("id"));
        FileItem item = fileItemDAO.findById(id);
        if (item == null) {
            throw new IllegalArgumentException("File tidak ditemukan.");
        }
        boolean nextVisibility = !Boolean.TRUE.equals(item.getIsPublic());
        fileItemDAO.updateVisibility(id, nextVisibility);
        session.setAttribute("flashSuccess",
                "Visibilitas \"" + item.getOriginalName() + "\" diubah menjadi "
                        + (nextVisibility ? "Publik" : "Privat") + ".");
    }

    private void handleDelete(HttpServletRequest request, HttpSession session)
            throws SQLException, IOException {
        int id = parseFileId(request.getParameter("id"));
        FileItem item = fileItemDAO.findById(id);
        if (item == null) {
            throw new IllegalArgumentException("File tidak ditemukan.");
        }
        fileItemDAO.delete(id);

        Path resolved = resolveFile(item.getFilePath());
        if (resolved != null) {
            Path managedFilesDir = resolveUploadBase().resolve("files").toAbsolutePath().normalize();
            if (resolved.toAbsolutePath().normalize().startsWith(managedFilesDir)) {
                Files.deleteIfExists(resolved);
            }
        }
        session.setAttribute("flashSuccess", "File \"" + item.getOriginalName() + "\" berhasil dihapus.");
    }

    private int parseFileId(String idParam) {
        try {
            return Integer.parseInt(idParam);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("ID file tidak valid.");
        }
    }

    private void handleDownload(HttpServletRequest request, HttpServletResponse response, User user)
            throws IOException {
        int id;
        try {
            id = Integer.parseInt(request.getParameter("id"));
        } catch (NumberFormatException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "ID file tidak valid");
            return;
        }

        try {
            FileItem file = fileItemDAO.findById(id);
            if (file == null || !canDownload(file, user)) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }

            Path path = resolveFile(file.getFilePath());
            if (path == null || !Files.isRegularFile(path)) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }

            String mime = file.getMimeType() != null && !file.getMimeType().isBlank()
                    ? file.getMimeType() : getServletContext().getMimeType(path.getFileName().toString());
            response.setContentType(mime != null ? mime : "application/octet-stream");
            response.setHeader("Content-Disposition", "attachment; filename=\""
                    + safeFileName(file.getOriginalName()) + "\"");
            response.setHeader("X-Content-Type-Options", "nosniff");
            response.setContentLengthLong(Files.size(path));
            Files.copy(path, response.getOutputStream());
            response.getOutputStream().flush();

            fileItemDAO.recordDownload(file.getId());
        } catch (SQLException e) {
            throw new IOException("Gagal memproses unduhan", e);
        }
    }

    /** Siswa hanya boleh unduh file publik, miliknya, atau yang diberi izin. */
    private boolean canDownload(FileItem file, User user) {
        if (isAdminUser(user)) {
            return true;
        }
        if (Boolean.TRUE.equals(file.getIsPublic())) {
            return true;
        }
        return user.getId() != null && user.getId().equals(file.getUploaderId());
    }

    static boolean isAdminUser(User user) {
        if (user == null) {
            return false;
        }
        return user.isAdmin() || "owner".equalsIgnoreCase(user.getRole())
                || "pengajar".equalsIgnoreCase(user.getRole());
    }

    static String extractExtension(String filename) {
        if (filename == null || filename.isBlank()) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT).trim();
    }

    static boolean isAllowedExtension(String extension) {
        return extension != null && ALLOWED_EXTENSIONS.contains(extension.toLowerCase(Locale.ROOT));
    }

    static String classifyFileType(String extension) {
        if (extension == null) {
            return "document";
        }
        switch (extension.toLowerCase(Locale.ROOT)) {
            case "pdf":
                return "pdf";
            case "jpg":
            case "jpeg":
            case "png":
            case "gif":
            case "webp":
                return "image";
            case "xls":
            case "xlsx":
            case "csv":
                return "spreadsheet";
            case "ppt":
            case "pptx":
                return "presentation";
            case "txt":
                return "text";
            case "zip":
                return "archive";
            default:
                return "document";
        }
    }

    private String extractSubmittedFileName(String submitted) {
        if (submitted == null || submitted.isBlank()) {
            return "file";
        }
        String normalized = submitted.replace('\\', '/');
        int slash = normalized.lastIndexOf('/');
        String base = slash >= 0 ? normalized.substring(slash + 1) : normalized;
        String cleaned = safeFileName(base);
        return cleaned.length() > 250 ? cleaned.substring(0, 250) : cleaned;
    }

    private Path resolveUploadBase() {
        if (uploadRootOverride != null) {
            return uploadRootOverride;
        }
        String base = System.getenv("EXATUY_UPLOADS_DIR");
        if (base != null && !base.isBlank()) {
            return Paths.get(base);
        }
        String catalinaBase = System.getProperty("catalina.base");
        if (catalinaBase != null && !catalinaBase.isBlank()) {
            return Paths.get(catalinaBase, "uploads");
        }
        return Paths.get("/app/uploads");
    }

    private Path resolveFile(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            return null;
        }
        String relative = filePath.trim().replace('\\', '/');
        if (relative.startsWith("/")) relative = relative.substring(1);
        if (relative.startsWith("uploads/")) relative = relative.substring("uploads/".length());

        if (uploadRootOverride != null) {
            return resolveAgainst(uploadRootOverride.toString(), relative);
        }

        String base = System.getenv("EXATUY_UPLOADS_DIR");
        Path resolved = resolveAgainst(base, relative);
        if (resolved != null) return resolved;

        String catalinaBase = System.getProperty("catalina.base");
        resolved = catalinaBase != null ? resolveAgainst(catalinaBase + "/uploads", relative) : null;
        if (resolved != null) return resolved;

        return resolveAgainst("/app/uploads", relative);
    }

    private Path resolveAgainst(String base, String relative) {
        if (base == null || base.isBlank()) return null;
        // Canonical containment: path hasil resolusi WAJIB tetap di dalam base.
        // Tanpa ini, file_path berisi "../" bisa membaca berkas di luar folder uploads.
        Path basePath = Paths.get(base).toAbsolutePath().normalize();
        Path candidate = basePath.resolve(relative).normalize();
        if (!candidate.startsWith(basePath)) {
            return null;
        }
        return candidate;
    }

    private String safeFileName(String name) {
        if (name == null || name.isBlank()) return "file";
        String cleaned = name.replaceAll("[\\r\\n\"\\\\]", "_").trim();
        return cleaned.isEmpty() ? "file" : cleaned;
    }
}