<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ page import="com.examora.model.User" %>
<%@ page import="com.examora.model.FileItem" %>
<%@ page import="com.examora.util.ValidationUtil" %>
<%@ page import="java.util.List" %>
<%@ page import="java.time.format.DateTimeFormatter" %>
<%!
    private static String formatReadableSize(Long bytes) {
        if (bytes == null || bytes < 0) return "-";
        if (bytes < 1024) return bytes + " B";
        double kb = bytes / 1024.0;
        if (kb < 1024.0) return String.format(java.util.Locale.US, "%.1f KB", kb);
        double mb = kb / 1024.0;
        return String.format(java.util.Locale.US, "%.2f MB", mb);
    }
%>
<%
    User currentUser = (User) session.getAttribute("user");
    boolean canManageFiles = currentUser != null && (currentUser.isAdmin()
            || "owner".equalsIgnoreCase(currentUser.getRole())
            || "pengajar".equalsIgnoreCase(currentUser.getRole()));
    if (!canManageFiles) {
        response.sendRedirect("../LoginServlet");
        return;
    }

    @SuppressWarnings("unchecked")
    List<FileItem> files = (List<FileItem>) request.getAttribute("files");
    if (files == null) files = List.of();
    String searchQuery = (String) request.getAttribute("searchQuery");
    String success = (String) request.getAttribute("success");
    String error = (String) request.getAttribute("error");

    Integer totalFilesAttr = (Integer) request.getAttribute("totalFiles");
    Integer publicFilesAttr = (Integer) request.getAttribute("publicFiles");
    Integer totalDownloadsAttr = (Integer) request.getAttribute("totalDownloads");
    int totalFiles = totalFilesAttr != null ? totalFilesAttr : files.size();
    int publicFiles = publicFilesAttr != null ? publicFilesAttr : 0;
    int totalDownloads = totalDownloadsAttr != null ? totalDownloadsAttr : 0;

    String csrfToken = (String) session.getAttribute("csrfToken");
    if (csrfToken == null) {
        csrfToken = java.util.UUID.randomUUID().toString();
        session.setAttribute("csrfToken", csrfToken);
    }
    DateTimeFormatter fileDateFmt = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");
%>
<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Kelola Files - Admin Exatuy</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet">
    <link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.10.0/font/bootstrap-icons.css" rel="stylesheet">
    <link href="../assets/css/style.css" rel="stylesheet">
    <link rel="icon" type="image/svg+xml" href="../assets/img/favicon.svg?v=3">
    <link href="../assets/css/handdrawn.css" rel="stylesheet">
</head>
<body class="admin-page">
    <%@ include file="sidebar.jsp" %>

    <div class="main-content" id="main-content">
        <div class="d-flex flex-wrap justify-content-between align-items-center gap-2 mb-4">
            <div>
                <h1 class="h3 mb-0"><i class="bi bi-folder2-open me-2"></i>Kelola Files</h1>
                <p class="text-muted mb-0">Unggah, atur publikasi, dan kelola berkas unduhan untuk siswa</p>
            </div>
            <button type="button" class="btn btn-primary" data-bs-toggle="modal" data-bs-target="#uploadFileModal">
                <i class="bi bi-cloud-upload me-2"></i>Upload File
            </button>
        </div>

        <% if (success != null) { %>
        <div class="alert alert-success alert-dismissible fade show text-break" role="alert">
            <i class="bi bi-check-circle me-2"></i><%= ValidationUtil.sanitizeHtml(success) %>
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Tutup"></button>
        </div>
        <% } %>

        <% if (error != null) { %>
        <div class="alert alert-danger alert-dismissible fade show text-break" role="alert">
            <i class="bi bi-exclamation-triangle me-2"></i><%= ValidationUtil.sanitizeHtml(error) %>
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Tutup"></button>
        </div>
        <% } %>

        <!-- KPI Stats -->
        <div class="row g-3 mb-4">
            <div class="col-md-4">
                <div class="card border-primary h-100">
                    <div class="card-body d-flex align-items-center">
                        <div class="fs-1 text-primary me-3"><i class="bi bi-files"></i></div>
                        <div>
                            <div class="text-muted small">Total File</div>
                            <div class="h3 mb-0"><%= totalFiles %></div>
                        </div>
                    </div>
                </div>
            </div>
            <div class="col-md-4">
                <div class="card border-success h-100">
                    <div class="card-body d-flex align-items-center">
                        <div class="fs-1 text-success me-3"><i class="bi bi-globe"></i></div>
                        <div>
                            <div class="text-muted small">Publik</div>
                            <div class="h3 mb-0"><%= publicFiles %></div>
                        </div>
                    </div>
                </div>
            </div>
            <div class="col-md-4">
                <div class="card border-info h-100">
                    <div class="card-body d-flex align-items-center">
                        <div class="fs-1 text-info me-3"><i class="bi bi-download"></i></div>
                        <div>
                            <div class="text-muted small">Total Unduhan</div>
                            <div class="h3 mb-0"><%= totalDownloads %></div>
                        </div>
                    </div>
                </div>
            </div>
        </div>

        <!-- Search Bar -->
        <div class="card mb-4">
            <div class="card-body">
                <form action="../FileManagementServlet" method="get" class="row g-2 align-items-center">
                    <input type="hidden" name="action" value="adminList">
                    <div class="col-md-9 col-lg-10">
                        <div class="input-group">
                            <span class="input-group-text"><i class="bi bi-search"></i></span>
                            <input type="text" name="q" class="form-control" placeholder="Cari nama file..."
                                   value="<%= searchQuery != null ? ValidationUtil.sanitizeHtml(searchQuery) : "" %>">
                        </div>
                    </div>
                    <div class="col-md-3 col-lg-2 d-flex gap-2">
                        <button type="submit" class="btn btn-outline-primary flex-grow-1">Cari</button>
                        <% if (searchQuery != null && !searchQuery.isBlank()) { %>
                        <a href="../FileManagementServlet?action=adminList" class="btn btn-outline-secondary" title="Reset">
                            <i class="bi bi-x-lg"></i>
                        </a>
                        <% } %>
                    </div>
                </form>
            </div>
        </div>

        <!-- Files Table -->
        <div class="card">
            <div class="card-header d-flex justify-content-between align-items-center">
                <h5 class="mb-0"><i class="bi bi-table me-2"></i>Daftar File</h5>
                <span class="badge bg-secondary"><%= files.size() %> item</span>
            </div>
            <div class="card-body p-0">
                <% if (files.isEmpty()) { %>
                <div class="text-center py-5 px-3">
                    <i class="bi bi-folder-x display-4 text-muted"></i>
                    <h5 class="mt-3 text-muted">Belum ada berkas</h5>
                    <p class="text-muted mb-3">Unggah modul, PDF, atau lampiran belajar untuk dibagikan kepada siswa.</p>
                    <button type="button" class="btn btn-primary" data-bs-toggle="modal" data-bs-target="#uploadFileModal">
                        <i class="bi bi-cloud-upload me-2"></i>Upload File Pertama
                    </button>
                </div>
                <% } else { %>
                <div class="table-responsive">
                    <table class="table table-hover align-middle mb-0">
                        <thead>
                            <tr>
                                <th>Nama File</th>
                                <th>Tipe</th>
                                <th>Ukuran</th>
                                <th>Status</th>
                                <th>Unduhan</th>
                                <th>Diunggah</th>
                                <th class="text-end">Aksi</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% for (FileItem f : files) { %>
                            <tr>
                                <td>
                                    <div class="d-flex align-items-start gap-2">
                                        <i class="bi <%= ValidationUtil.sanitizeHtml(f.getFileIconClass()) %> fs-4 text-primary"></i>
                                        <div class="text-break">
                                            <div class="fw-semibold"><%= ValidationUtil.sanitizeHtml(f.getOriginalName()) %></div>
                                            <% if (f.getDescription() != null && !f.getDescription().isBlank()) { %>
                                            <small class="text-muted d-block"><%= ValidationUtil.sanitizeHtml(f.getDescription()) %></small>
                                            <% } %>
                                        </div>
                                    </div>
                                </td>
                                <td><span class="badge bg-light text-dark border"><%= ValidationUtil.sanitizeHtml(f.getFileType() != null ? f.getFileType() : "-") %></span></td>
                                <td class="text-nowrap"><%= formatReadableSize(f.getFileSize()) %></td>
                                <td>
                                    <% if (Boolean.TRUE.equals(f.getIsPublic())) { %>
                                    <span class="badge bg-success"><i class="bi bi-globe me-1"></i>Publik</span>
                                    <% } else { %>
                                    <span class="badge bg-secondary"><i class="bi bi-lock me-1"></i>Privat</span>
                                    <% } %>
                                </td>
                                <td><%= f.getDownloadCount() %></td>
                                <td class="text-nowrap small text-muted">
                                    <%= f.getCreatedAt() != null ? f.getCreatedAt().format(fileDateFmt) : "-" %>
                                </td>
                                <td class="text-end text-nowrap">
                                    <div class="d-inline-flex gap-1">
                                        <a href="../FileManagementServlet?action=download&id=<%= f.getId() %>"
                                           class="btn btn-sm btn-outline-primary" title="Unduh">
                                            <i class="bi bi-download"></i>
                                        </a>
                                        <form action="../FileManagementServlet" method="post" class="d-inline">
                                            <input type="hidden" name="csrfToken" value="<%= ValidationUtil.sanitizeHtml(csrfToken) %>">
                                            <input type="hidden" name="action" value="togglePublic">
                                            <input type="hidden" name="id" value="<%= f.getId() %>">
                                            <button type="submit"
                                                    class="btn btn-sm btn-outline-<%= Boolean.TRUE.equals(f.getIsPublic()) ? "warning" : "success" %>"
                                                    title="<%= Boolean.TRUE.equals(f.getIsPublic()) ? "Jadikan Privat" : "Publikasikan ke Siswa" %>">
                                                <i class="bi bi-<%= Boolean.TRUE.equals(f.getIsPublic()) ? "eye-slash" : "eye" %>"></i>
                                            </button>
                                        </form>
                                        <form action="../FileManagementServlet" method="post" class="d-inline"
                                              onsubmit="return confirm('Hapus file ini secara permanen?');">
                                            <input type="hidden" name="csrfToken" value="<%= ValidationUtil.sanitizeHtml(csrfToken) %>">
                                            <input type="hidden" name="action" value="delete">
                                            <input type="hidden" name="id" value="<%= f.getId() %>">
                                            <button type="submit" class="btn btn-sm btn-outline-danger" title="Hapus">
                                                <i class="bi bi-trash"></i>
                                            </button>
                                        </form>
                                    </div>
                                </td>
                            </tr>
                            <% } %>
                        </tbody>
                    </table>
                </div>
                <% } %>
            </div>
        </div>
    </div>

    <!-- Upload File Modal -->
    <div class="modal fade" id="uploadFileModal" tabindex="-1" aria-labelledby="uploadFileModalLabel" aria-hidden="true">
        <div class="modal-dialog">
            <div class="modal-content">
                <form action="../FileManagementServlet" method="post" enctype="multipart/form-data">
                    <input type="hidden" name="csrfToken" value="<%= ValidationUtil.sanitizeHtml(csrfToken) %>">
                    <input type="hidden" name="action" value="upload">
                    <div class="modal-header">
                        <h5 class="modal-title" id="uploadFileModalLabel">
                            <i class="bi bi-cloud-upload me-2"></i>Upload File Baru
                        </h5>
                        <button type="button" class="btn-close" data-bs-dismiss="modal" aria-label="Tutup"></button>
                    </div>
                    <div class="modal-body">
                        <div class="mb-3">
                            <label for="adminUploadFile" class="form-label">Pilih Berkas <span class="text-danger">*</span></label>
                            <input type="file" class="form-control" id="adminUploadFile" name="file" required
                                   accept=".pdf,.doc,.docx,.xls,.xlsx,.ppt,.pptx,.txt,.csv,.zip,.jpg,.jpeg,.png,.gif,.webp">
                            <div class="form-text">Maksimal 50 MB. Format: PDF, Office, TXT, CSV, ZIP, JPG/PNG/GIF/WEBP.</div>
                        </div>
                        <div class="mb-3">
                            <label for="adminUploadDesc" class="form-label">Keterangan</label>
                            <textarea class="form-control" id="adminUploadDesc" name="description" rows="2"
                                      placeholder="Deskripsi singkat isi berkas (opsional)"></textarea>
                        </div>
                        <div class="form-check form-switch">
                            <input class="form-check-input" type="checkbox" id="adminUploadPublic"
                                   name="isPublic" value="true" checked>
                            <label class="form-check-label" for="adminUploadPublic">
                                Publikasikan agar terlihat di menu Files siswa
                            </label>
                        </div>
                    </div>
                    <div class="modal-footer">
                        <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Batal</button>
                        <button type="submit" class="btn btn-primary">
                            <i class="bi bi-upload me-2"></i>Upload Sekarang
                        </button>
                    </div>
                </form>
            </div>
        </div>
    </div>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js"></script>
</body>
</html>
