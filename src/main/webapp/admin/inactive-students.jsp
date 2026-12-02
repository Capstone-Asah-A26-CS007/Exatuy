<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ page import="com.examora.model.User" %>
<%@ page import="com.examora.util.ValidationUtil" %>
<%@ page import="java.util.List" %>
<%@ page import="java.util.Map" %>
<%@ page import="java.sql.Timestamp" %>
<%@ page import="java.time.format.DateTimeFormatter" %>
<%@ page import="java.time.ZoneId" %>
<%
    User currentUser = (User) session.getAttribute("user");
    if (currentUser == null || !currentUser.isAdmin()) {
        response.sendRedirect("../LoginServlet");
        return;
    }

    @SuppressWarnings("unchecked")
    List<Map<String, Object>> students = (List<Map<String, Object>>) request.getAttribute("inactiveStudents");
    Integer days = (Integer) request.getAttribute("inactiveDays");
    if (days == null) days = 14;
    String error = (String) request.getAttribute("error");

    DateTimeFormatter fmt = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm").withZone(ZoneId.of("Asia/Jakarta"));
%>
<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Siswa Pasif - Exatuy Admin</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/css/bootstrap.min.css" rel="stylesheet">
    <link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.10.0/font/bootstrap-icons.css" rel="stylesheet">
    <link href="../assets/css/style.css" rel="stylesheet">
    <link rel="icon" type="image/svg+xml" href="../assets/img/favicon.svg?v=3">
    <link href="../assets/css/handdrawn.css" rel="stylesheet">
</head>
<body class="admin-page">
    <div class="wrapper">
        <%@ include file="sidebar.jsp" %>

        <div class="main-content">
            <div class="container-fluid py-4">
                <div class="d-flex justify-content-between align-items-center mb-4 flex-wrap gap-2">
                    <div>
                        <h4 class="mb-1"><i class="bi bi-person-dash me-2"></i>Siswa Pasif</h4>
                        <p class="text-muted mb-0">Siswa yang tidak aktif lebih dari <%= days %> hari (ujian/absensi)</p>
                    </div>
                    <nav aria-label="breadcrumb">
                        <ol class="breadcrumb mb-0">
                            <li class="breadcrumb-item"><a href="../AdminServlet?action=dashboard">Dashboard</a></li>
                            <li class="breadcrumb-item active">Siswa Pasif</li>
                        </ol>
                    </nav>
                </div>

                <% if (error != null) { %>
                <div class="alert alert-danger alert-dismissible fade show">
                    <i class="bi bi-exclamation-triangle me-2"></i><%= ValidationUtil.sanitizeHtml(error) %>
                    <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
                </div>
                <% } %>

                <div class="card border-0 shadow-sm mb-4">
                    <div class="card-body d-flex flex-wrap align-items-end gap-2">
                        <form method="get" action="../AdminServlet" class="d-flex align-items-end gap-2">
                            <input type="hidden" name="action" value="inactiveStudents">
                            <div>
                                <label for="days" class="form-label mb-1 small">Ambang tidak aktif (hari)</label>
                                <input type="number" min="1" max="365" class="form-control" id="days" name="days"
                                       value="<%= days %>" style="width: 130px;">
                            </div>
                            <button type="submit" class="btn btn-primary"><i class="bi bi-funnel me-1"></i>Terapkan</button>
                        </form>
                        <a href="../BulkEmailServlet" class="btn btn-outline-secondary ms-auto">
                            <i class="bi bi-envelope-paper me-1"></i>Kirim Email Massal
                        </a>
                    </div>
                </div>

                <div class="card border-0 shadow-sm">
                    <div class="card-body">
                        <% if (students != null && !students.isEmpty()) { %>
                        <p class="text-muted small mb-3">
                            Ditemukan <strong><%= students.size() %></strong> siswa. Data diurutkan dari yang paling lama tidak aktif.
                        </p>
                        <div class="table-responsive">
                            <table class="table table-hover align-middle">
                                <thead>
                                    <tr>
                                        <th width="50">#</th>
                                        <th>Nama</th>
                                        <th>Email</th>
                                        <th>Jenjang / Tag</th>
                                        <th>Aktivitas Terakhir</th>
                                        <th width="120" class="text-center">Aksi</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <% int no = 1; for (Map<String, Object> s : students) {
                                        Object la = s.get("lastActivity");
                                        String lastLabel = "Belum pernah aktif";
                                        if (la instanceof Timestamp) {
                                            lastLabel = fmt.format(((Timestamp) la).toInstant());
                                        }
                                        String email = s.get("email") != null ? s.get("email").toString() : "";
                                        String name = s.get("name") != null ? s.get("name").toString() : "-";
                                        String jenjang = s.get("gradeLevel") != null ? s.get("gradeLevel").toString() : "";
                                        String tag = s.get("tag") != null ? s.get("tag").toString() : "";
                                    %>
                                    <tr>
                                        <td><%= no++ %></td>
                                        <td class="fw-semibold"><%= ValidationUtil.sanitizeHtml(name) %></td>
                                        <td><%= ValidationUtil.sanitizeHtml(email) %></td>
                                        <td>
                                            <% if (!jenjang.isEmpty()) { %><span class="badge bg-light text-dark border"><%= ValidationUtil.sanitizeHtml(jenjang) %></span><% } %>
                                            <% if (!tag.isEmpty()) { %><span class="badge bg-light text-dark border"><%= ValidationUtil.sanitizeHtml(tag) %></span><% } %>
                                        </td>
                                        <td class="text-muted small"><%= lastLabel %></td>
                                        <td class="text-center">
                                            <a class="btn btn-sm btn-outline-primary"
                                               href="mailto:<%= ValidationUtil.sanitizeHtml(email) %>?subject=Yuk%20kembali%20belajar%20di%20Exatuy">
                                                <i class="bi bi-envelope"></i> Ingatkan
                                            </a>
                                        </td>
                                    </tr>
                                    <% } %>
                                </tbody>
                            </table>
                        </div>
                        <% } else { %>
                        <div class="text-center py-5">
                            <i class="bi bi-emoji-smile display-1 text-success mb-3 d-block"></i>
                            <h5 class="text-muted">Tidak ada siswa pasif</h5>
                            <p class="text-muted mb-0">Semua siswa aktif dalam <%= days %> hari terakhir.</p>
                        </div>
                        <% } %>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.0/dist/js/bootstrap.bundle.min.js"></script>
</body>
</html>
