package com.examora.controller;

import com.examora.dao.FileItemDAO;
import com.examora.model.FileItem;
import com.examora.model.User;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.util.List;

/**
 * FileManagementServlet — halaman Files siswa + unduhan.
 *
 * Dipetakan lewat {@code web.xml} (bukan anotasi) ke {@code /FileManagementServlet}.
 * Aksi GET:
 * <ul>
 *   <li>tanpa parameter / {@code action=list} — daftar file yang terlihat</li>
 *   <li>{@code action=search&q=...} — daftar hasil pencarian</li>
 *   <li>{@code action=download&id=...} — unduh + catat penghitung</li>
 * </ul>
 */
public class FileManagementServlet extends HttpServlet {

    private FileItemDAO fileItemDAO;

    @Override
    public void init() {
        fileItemDAO = new FileItemDAO();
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

        boolean isAdmin = user.isAdmin() || "owner".equals(user.getRole())
                || "pengajar".equals(user.getRole());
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
            request.setAttribute("error", "Gagal memuat daftar file.");
            request.getRequestDispatcher("/user/files.jsp").forward(request, response);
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
        if (user.isAdmin() || "owner".equals(user.getRole()) || "pengajar".equals(user.getRole())) {
            return true;
        }
        if (file.getIsPublic()) {
            return true;
        }
        return user.getId() != null && user.getId().equals(file.getUploaderId());
    }

    private Path resolveFile(String filePath) {
        if (filePath == null || filePath.isBlank()) {
            return null;
        }
        String relative = filePath.trim().replace('\\', '/');
        if (relative.startsWith("/")) relative = relative.substring(1);
        if (relative.startsWith("uploads/")) relative = relative.substring("uploads/".length());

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