<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="java.util.List" %>
<%@ page import="java.util.Set" %>
<%@ page import="java.util.Collections" %>
<%@ page import="java.time.format.DateTimeFormatter" %>
<%@ page import="com.examora.model.User" %>
<%@ page import="com.examora.model.Achievement" %>
<%@ page import="com.examora.model.UserAchievement" %>
<%@ page import="com.examora.util.ValidationUtil" %>
<%!
    private String resolveBadgeBg(String raw) {
        if (raw == null || raw.isBlank()) return "bg-primary text-white";
        String val = raw.trim();
        if (val.startsWith("bg-")) {
            return "bg-warning".equals(val) || "bg-light".equals(val) ? val + " text-dark" : val + " text-white";
        }
        return "";
    }
    private String resolveBadgeStyle(String raw) {
        if (raw != null && raw.trim().matches("^#[0-9a-fA-F]{3,6}$")) {
            return "width: 60px; height: 60px; background-color: " + raw.trim() + "; color: #2b2b2b;";
        }
        return "width: 60px; height: 60px;";
    }
%>
<%
    User currentUser = (User) session.getAttribute("user");
    if (currentUser == null) {
        response.sendRedirect("../LoginServlet");
        return;
    }
    if (currentUser.isAdmin()) {
        response.sendRedirect("../AchievementServlet?action=list");
        return;
    }
    @SuppressWarnings("unchecked")
    List<UserAchievement> earnedAchievements = (List<UserAchievement>) request.getAttribute("earnedAchievements");
    @SuppressWarnings("unchecked")
    List<Achievement> activeAchievements = (List<Achievement>) request.getAttribute("activeAchievements");
    @SuppressWarnings("unchecked")
    Set<Integer> earnedIds = (Set<Integer>) request.getAttribute("earnedIds");
    if (earnedIds == null) earnedIds = Collections.emptySet();
    Integer totalPoints = (Integer) request.getAttribute("totalPoints");
    Integer earnedCount = (Integer) request.getAttribute("earnedCount");
    String error = (String) request.getAttribute("error");
    DateTimeFormatter dateFmt = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm 'WIB'");
%>
<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Achievement Saya - Exatuy</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.2/dist/css/bootstrap.min.css" rel="stylesheet">
    <link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.1/font/bootstrap-icons.css" rel="stylesheet">
    <link href="../assets/css/style.css" rel="stylesheet">
    <link href="../assets/css/handdrawn.css" rel="stylesheet">
    <link rel="icon" type="image/svg+xml" href="../assets/img/favicon.svg?v=5">
</head>
<body>
    <%@ include file="navbar.jspf" %>

    <main id="main-content" class="container py-4">
        <div class="d-flex flex-wrap justify-content-between align-items-center gap-3 mb-4 page-header">
            <div>
                <h1 class="h3 mb-1"><i class="bi bi-award me-2 text-primary"></i>Achievement Saya</h1>
                <p class="text-muted mb-0">Lencana pencapaian dari hasil belajar dan kuis Anda.</p>
            </div>
            <div class="d-flex flex-wrap gap-2">
                <span class="badge bg-primary fs-6">
                    <i class="bi bi-trophy me-1"></i><%= earnedCount != null ? earnedCount : 0 %> Lencana Diraih
                </span>
                <span class="badge bg-warning text-dark fs-6">
                    <i class="bi bi-star-fill me-1"></i><%= totalPoints != null ? totalPoints : 0 %> Poin
                </span>
            </div>
        </div>

        <% if (error != null && !error.isBlank()) { %>
        <div class="alert alert-danger alert-dismissible fade show" role="alert">
            <i class="bi bi-exclamation-triangle me-2"></i><%= ValidationUtil.sanitizeHtml(error) %>
            <button type="button" class="btn-close" data-bs-dismiss="alert" aria-label="Tutup"></button>
        </div>
        <% } %>

        <!-- Earned Achievements Section -->
        <div class="card mb-4">
            <div class="card-header d-flex justify-content-between align-items-center">
                <h5 class="mb-0"><i class="bi bi-patch-check-fill me-2 text-success"></i>Lencana yang Sudah Diraih</h5>
                <span class="badge bg-success"><%= earnedAchievements != null ? earnedAchievements.size() : 0 %></span>
            </div>
            <div class="card-body">
                <% if (earnedAchievements != null && !earnedAchievements.isEmpty()) { %>
                <div class="row g-3">
                    <% for (UserAchievement ua : earnedAchievements) {
                        Achievement a = ua.getAchievement();
                        if (a == null) continue;
                        String bgCls = resolveBadgeBg(a.getColor());
                        String iconStyle = resolveBadgeStyle(a.getColor());
                        String iconCls = (a.getIcon() != null && a.getIcon().startsWith("bi-")) ? a.getIcon() : "bi-award";
                    %>
                    <div class="col-sm-6 col-md-4 col-lg-3">
                        <div class="card h-100">
                            <div class="card-body text-center">
                                <div class="mb-3">
                                    <span class="<%= ValidationUtil.sanitizeHtml(bgCls) %> rounded-circle d-inline-flex align-items-center justify-content-center border border-2 border-dark"
                                          style="<%= iconStyle %>">
                                        <i class="bi <%= ValidationUtil.sanitizeHtml(iconCls) %> fs-3"></i>
                                    </span>
                                </div>
                                <h6 class="card-title fw-bold mb-1"><%= ValidationUtil.sanitizeHtml(a.getName()) %></h6>
                                <p class="card-text small text-muted mb-2"><%= ValidationUtil.sanitizeHtml(a.getDescription()) %></p>
                                <div class="d-flex justify-content-center gap-1 flex-wrap mb-2">
                                    <span class="badge bg-secondary"><%= ValidationUtil.sanitizeHtml(a.getCategoryDisplayName()) %></span>
                                    <span class="badge bg-warning text-dark">+<%= a.getPoints() != null ? a.getPoints() : 0 %> pts</span>
                                </div>
                                <small class="text-muted d-block">
                                    <i class="bi bi-calendar-check me-1"></i>
                                    <%= ua.getEarnedAt() != null ? ua.getEarnedAt().format(dateFmt) : "-" %>
                                </small>
                            </div>
                        </div>
                    </div>
                    <% } %>
                </div>
                <% } else { %>
                <div class="empty-state py-4">
                    <i class="bi bi-award display-4 d-block mb-3"></i>
                    <h5 class="mb-2">Belum ada lencana yang diraih</h5>
                    <p class="text-muted mb-3">Kerjakan kuis dan raih skor tinggi untuk membuka lencana pertama Anda.</p>
                    <a href="../ExamServlet?action=list" class="btn btn-primary btn-sm">
                        <i class="bi bi-pencil-square me-1"></i>Lihat Quiz Tersedia
                    </a>
                </div>
                <% } %>
            </div>
        </div>

        <!-- Catalog of All Active Achievements -->
        <div class="card">
            <div class="card-header d-flex justify-content-between align-items-center">
                <h5 class="mb-0"><i class="bi bi-bullseye me-2 text-primary"></i>Daftar Target Lencana</h5>
                <span class="badge bg-info"><%= activeAchievements != null ? activeAchievements.size() : 0 %> aktif</span>
            </div>
            <div class="card-body">
                <% if (activeAchievements != null && !activeAchievements.isEmpty()) { %>
                <div class="row g-3">
                    <% for (Achievement a : activeAchievements) {
                        boolean isEarned = a.getId() != null && earnedIds.contains(a.getId());
                        String bgCls = isEarned ? resolveBadgeBg(a.getColor()) : "bg-light text-dark";
                        String iconStyle = isEarned ? resolveBadgeStyle(a.getColor()) : "width: 56px; height: 56px;";
                        String iconCls = (a.getIcon() != null && a.getIcon().startsWith("bi-")) ? a.getIcon() : "bi-award";
                    %>
                    <div class="col-sm-6 col-md-4 col-lg-3">
                        <div class="card h-100 <%= isEarned ? "" : "opacity-75" %>">
                            <div class="card-body text-center">
                                <div class="mb-2">
                                    <span class="<%= ValidationUtil.sanitizeHtml(bgCls) %> rounded-circle d-inline-flex align-items-center justify-content-center border border-2 border-dark"
                                          style="<%= iconStyle %>">
                                        <i class="bi <%= ValidationUtil.sanitizeHtml(iconCls) %> fs-4"></i>
                                    </span>
                                </div>
                                <h6 class="card-title fw-bold mb-1"><%= ValidationUtil.sanitizeHtml(a.getName()) %></h6>
                                <p class="card-text small text-muted mb-2"><%= ValidationUtil.sanitizeHtml(a.getDescription()) %></p>
                                <div class="d-flex justify-content-center gap-1 flex-wrap mb-2">
                                    <span class="badge <%= isEarned ? "bg-success" : "bg-secondary" %>">
                                        <i class="bi <%= isEarned ? "bi-check-circle" : "bi-lock" %> me-1"></i>
                                        <%= isEarned ? "Diraih" : "Terkunci" %>
                                    </span>
                                    <span class="badge bg-warning text-dark">+<%= a.getPoints() != null ? a.getPoints() : 0 %> pts</span>
                                </div>
                            </div>
                        </div>
                    </div>
                    <% } %>
                </div>
                <% } else { %>
                <div class="text-center py-4 text-muted">Belum ada target lencana aktif.</div>
                <% } %>
            </div>
        </div>
    </main>

    <footer class="bg-light border-top py-3 mt-5">
        <div class="container text-center text-muted small">
            &copy; 2026 Exatuy. All rights reserved.
        </div>
    </footer>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.2/dist/js/bootstrap.bundle.min.js"></script>
</body>
</html>
