<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ page import="com.examora.model.User" %>
<%@ page import="com.examora.model.Quiz" %>
<%@ page import="com.examora.model.Submission" %>
<%@ page import="com.examora.model.InformationBoard" %>
<%@ page import="com.examora.model.CustomPage" %>
<%@ page import="com.examora.model.Achievement" %>
<%@ page import="com.examora.model.UserAchievement" %>
<%@ page import="com.examora.service.ChatService" %>
<%@ page import="com.examora.dao.SettingsDAO" %>
<%@ page import="java.util.List" %>
<%@ page import="java.util.Map" %>
<%@ page import="com.examora.util.ValidationUtil" %>
<%
    User currentUser = (User) session.getAttribute("user");
    if (currentUser == null) {
        response.sendRedirect("../LoginServlet");
        return;
    }
    if (currentUser.isAdmin()) {
        response.sendRedirect("../AdminServlet?action=dashboard");
        return;
    }
    List<Quiz> quizzes = (List<Quiz>) request.getAttribute("quizzes");
    Map<Integer, Submission> userSubmissions = (Map<Integer, Submission>) request.getAttribute("userSubmissions");
    List<Submission> recentSubmissions = (List<Submission>) request.getAttribute("recentSubmissions");
    List<InformationBoard> informationBoards = (List<InformationBoard>) request.getAttribute("informationBoards");
    List<CustomPage> customPages = (List<CustomPage>) request.getAttribute("customPages");
    @SuppressWarnings("unchecked")
    List<UserAchievement> recentAchievements = (List<UserAchievement>) request.getAttribute("recentAchievements");
    Integer achievementCountObj = (Integer) request.getAttribute("achievementCount");
    Integer achievementPointsObj = (Integer) request.getAttribute("achievementPoints");
    int achievementCount = achievementCountObj != null ? achievementCountObj : 0;
    int achievementPoints = achievementPointsObj != null ? achievementPointsObj : 0;
    boolean certificateEligible = Boolean.TRUE.equals(request.getAttribute("certificateEligible"));
    @SuppressWarnings("unchecked")
    List<String> eligibleSubjects = (List<String>) request.getAttribute("eligibleSubjects");
    if (eligibleSubjects == null) eligibleSubjects = java.util.Collections.emptyList();
    String success = (String) request.getAttribute("success");
    String flashSuccess = (String) session.getAttribute("flashSuccess");
    if (flashSuccess != null) { session.removeAttribute("flashSuccess"); success = flashSuccess; }
    String error = (String) request.getAttribute("error");
    String gdriveLink = currentUser.getGdriveLink() != null ? currentUser.getGdriveLink().trim() : "";
    boolean hasSafeGdriveLink = gdriveLink.startsWith("https://drive.google.com/")
            || gdriveLink.startsWith("https://docs.google.com/")
            || gdriveLink.startsWith("https://meet.google.com/");
    boolean isGmeetLink = gdriveLink.startsWith("https://meet.google.com/");
    String quotaError = (String) session.getAttribute("flashError");
    if (quotaError != null) { session.removeAttribute("flashError"); }

    String testimonialError =
        (String) session.getAttribute("flashTestimonialError");

    if (testimonialError != null) {
        session.removeAttribute("flashTestimonialError");
    }

    // Check if chat is enabled
    boolean chatEnabled = new SettingsDAO().isChatEnabled();

    // Check if file management is enabled
    boolean fileManagementEnabled = new SettingsDAO().isFileManagementEnabled();

    // Check if leaderboard is published/visible to peserta
    boolean leaderboardPublished = new SettingsDAO().isLeaderboardPublished();

    // Get unread chat count
    int chatUnreadCount = 0;
    if (chatEnabled) {
        try {
            chatUnreadCount = new ChatService().getUnreadCountForUser(currentUser.getId());
        } catch (Exception e) {
            // Ignore errors
        }
    }

    // Student Quota Balance (P1 #18 - Max 12 Poin / bulan)
    int quotaBalance = currentUser.getQuotaBalance();
    int maxQuota = 12;
    String quotaBadgeClass = quotaBalance == 0 ? "bg-danger text-white" : (quotaBalance <= 3 ? "bg-warning text-dark" : "bg-success text-white");

    String dashCsrfToken = (String) session.getAttribute("csrfToken");
    if (dashCsrfToken == null) {
        dashCsrfToken = java.util.UUID.randomUUID().toString();
        session.setAttribute("csrfToken", dashCsrfToken);
    }
    String studentGradeLevel = currentUser.getGradeLevel() != null ? currentUser.getGradeLevel().trim() : "";
%>
<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Dashboard - Exatuy</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.2/dist/css/bootstrap.min.css" rel="stylesheet">
    <link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.1/font/bootstrap-icons.css" rel="stylesheet">
    <link href="../assets/css/style.css" rel="stylesheet">
    <link rel="icon" type="image/svg+xml" href="../assets/img/favicon.svg?v=5">
<link href="../assets/css/handdrawn.css" rel="stylesheet">
</head>
<body>
    <!-- Navbar -->
    <%@ include file="navbar.jspf" %>

    <!-- Main Content -->
    <main id="main-content" class="container py-4">
        <% if (success != null) { %>
        <div class="alert alert-success alert-dismissible fade show">
            <i class="bi bi-check-circle me-2"></i><%= ValidationUtil.sanitizeHtml(success) %>
            <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
        </div>
        <% } %>

        <% if (quotaError != null) { %>
        <div class="alert alert-warning alert-dismissible fade show">
            <i class="bi bi-wallet2 me-2"></i><%= ValidationUtil.sanitizeHtml(quotaError) %>
            <a href="PaymentSettingsServlet?action=checkout" class="alert-link ms-1">Beli paket kuota</a>
            <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
        </div>
        <% } %>

        <% if (testimonialError != null) { %>
        <div class="alert alert-danger alert-dismissible fade show">
            <i class="bi bi-exclamation-triangle me-2"></i>
            <%= ValidationUtil.sanitizeHtml(testimonialError) %>
            <button type="button" class="btn-close"
                    data-bs-dismiss="alert"></button>
        </div>
        <% } %>

        <% if (error != null) { %>
        <div class="alert alert-danger alert-dismissible fade show">
            <i class="bi bi-exclamation-triangle me-2"></i><%= ValidationUtil.sanitizeHtml(error) %>
            <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
        </div>
        <% } %>

        <!-- Welcome Banner -->
        <div class="card bg-primary text-white mb-4">
            <div class="card-body py-4">
                <div class="row align-items-center">
                    <div class="col-md-8">
                        <h1 class="h2 mb-2 text-white">Selamat Datang, <%= ValidationUtil.sanitizeHtml(currentUser.getName()) %>!</h1>
                        <p class="mb-3 opacity-75">Siap untuk memulai ujian? Pilih quiz yang tersedia atau tanya Kakak Tutor AI.</p>
                        <button type="button" class="btn btn-light btn-sm fw-semibold" data-bs-toggle="modal" data-bs-target="#aiTutorModal">
                            <i class="bi bi-stars text-primary me-1"></i>Tanya Kakak Tutor AI
                        </button>
                    </div>
                    <div class="col-md-4 text-end">
                        <img src="../assets/img/logo-icon.svg?v=5" alt="Exatuy" style="width: 64px; height: 64px;">
                    </div>
                </div>
            </div>
        </div>

        <!-- Information Board (P1 #20 - Always shown with empty state if no announcements) -->
        <div class="mb-4">
            <div class="d-flex align-items-center justify-content-between flex-wrap gap-2 mb-3">
                <div class="d-flex align-items-center">
                    <h5 class="mb-0 me-2"><i class="bi bi-bell me-2 text-primary"></i>Pengumuman & Informasi</h5>
                    <% if (informationBoards != null && !informationBoards.isEmpty()) {
                           long urgentCount = informationBoards.stream().filter(i -> "urgent".equals(i.getPriority())).count();
                           if (urgentCount > 0) { %>
                        <span class="badge bg-danger bg-opacity-10 text-danger"><i class="bi bi-exclamation-circle me-1"></i><%= urgentCount %> Penting</span>
                    <%     }
                       } %>
                </div>
            </div>
            <% if (informationBoards != null && !informationBoards.isEmpty()) { %>
            <div class="row g-3">
                <% for (InformationBoard info : informationBoards) { %>
                <div class="col-12">
                    <div class="card border-0 shadow-sm <% if ("urgent".equals(info.getPriority())) { %>border-start border-4 border-danger<% } else if ("high".equals(info.getPriority())) { %>border-start border-4 border-warning<% } else if ("announcement".equals(info.getInfoType())) { %>border-start border-4 border-primary<% } else { %>border-start border-4 border-info<% } %>">
                        <div class="card-body p-4">
                            <div class="d-flex justify-content-between align-items-start">
                                <div class="flex-grow-1">
                                    <div class="mb-3">
                                        <% if ("announcement".equals(info.getInfoType())) { %>
                                            <span class="badge bg-primary bg-opacity-10 text-primary me-2"><i class="bi bi-megaphone me-1"></i>Pengumuman</span>
                                        <% } else if ("warning".equals(info.getInfoType())) { %>
                                            <span class="badge bg-warning bg-opacity-10 text-dark me-2"><i class="bi bi-exclamation-triangle me-1"></i>Peringatan</span>
                                        <% } else if ("success".equals(info.getInfoType())) { %>
                                            <span class="badge bg-success bg-opacity-10 text-success me-2"><i class="bi bi-check-circle me-1"></i>Informasi</span>
                                        <% } else { %>
                                            <span class="badge bg-info bg-opacity-10 text-info me-2"><i class="bi bi-info-circle me-1"></i>Info</span>
                                        <% } %>
                                        <% if ("urgent".equals(info.getPriority())) { %>
                                            <span class="badge bg-danger"><i class="bi bi-exclamation-circle me-1"></i>Penting</span>
                                        <% } else if ("high".equals(info.getPriority())) { %>
                                            <span class="badge bg-warning text-dark"><i class="bi bi-arrow-up-circle me-1"></i>Menengah</span>
                                        <% } else if ("normal".equals(info.getPriority())) { %>
                                            <span class="badge bg-info"><i class="bi bi-dash-circle me-1"></i>Normal</span>
                                        <% } %>
                                    </div>
                                    <h6 class="fw-bold mb-3 fs-5"><%= ValidationUtil.sanitizeHtml(info.getTitle()) %></h6>
                                    <div class="text-secondary mb-3" style="line-height: 1.6;">
                                        <%= ValidationUtil.sanitizeHtml(info.getContent()) %>
                                    </div>
                                    <small class="text-muted"><i class="bi bi-clock me-1"></i><%= info.getFormattedCreatedAt() %></small>
                                </div>
                                <button type="button" class="btn-close ms-3" data-bs-dismiss="alert" aria-label="Close" onclick="this.closest('.col-12').remove()"></button>
                            </div>
                        </div>
                    </div>
                </div>
                <% } %>
            </div>
            <% } else { %>
            <div class="card border-0 shadow-sm">
                <div class="card-body text-center py-4">
                    <i class="bi bi-megaphone text-muted opacity-50 fs-2 d-block mb-2"></i>
                    <p class="mb-0 text-muted fw-semibold">Belum ada pengumuman baru hari ini.</p>
                </div>
            </div>
            <% } %>
        </div>

        <!-- Available Quizzes -->
        <h4 class="mb-3"><i class="bi bi-journal-text me-2"></i>Quiz Tersedia</h4>

        <% if (quizzes != null && !quizzes.isEmpty()) { %>
        <div class="row g-4 mb-4">
            <% for (Quiz quiz : quizzes) {
                Submission sub = userSubmissions != null ? userSubmissions.get(quiz.getId()) : null;
                boolean hasSubmitted = sub != null && sub.isCompleted();
                boolean isTimeout = sub != null && sub.isTimeout();
                boolean inProgress = sub != null && sub.isInProgress();
            %>
            <div class="col-md-6 col-lg-4">
                <div class="card h-100 quiz-card">
                    <div class="card-body">
                        <div class="d-flex justify-content-between align-items-start mb-2">
                            <h5 class="card-title mb-0"><%= ValidationUtil.sanitizeHtml(quiz.getTitle()) %></h5>
                            <% if (inProgress) { %>
                            <span class="badge bg-info text-dark"><i class="bi bi-hourglass-split me-1"></i>Sedang dikerjakan</span>
                            <% } else if (isTimeout) { %>
                            <span class="badge bg-warning text-dark"><i class="bi bi-clock-history me-1"></i>Waktu Habis</span>
                            <% } else if (hasSubmitted) { %>
                            <span class="badge bg-success"><i class="bi bi-check-circle me-1"></i>Selesai</span>
                            <% } else { %>
                            <span class="badge bg-primary"><i class="bi bi-play-circle me-1"></i>Tersedia</span>
                            <% } %>
                        </div>
                        <% if (inProgress) { %>
                        <div class="alert alert-info small py-2 mb-3">
                            <i class="bi bi-info-circle me-1"></i>
                            Ujian ini belum kamu selesaikan. Sisa waktu mengikuti timer server.
                            <a href="ExamServlet?action=start&amp;quizId=<%= quiz.getId() %>"
                               class="btn btn-sm btn-info ms-1 mt-1">
                                <i class="bi bi-play-fill me-1"></i>Lanjutkan Ujian
                            </a>
                        </div>
                        <% } %>
                        <p class="card-text text-muted small mb-3">
                            <%= ValidationUtil.sanitizeHtml(quiz.getDescription() != null && quiz.getDescription().length() > 80 ?
                                quiz.getDescription().substring(0, 80) + "..." : (quiz.getDescription() != null ? quiz.getDescription() : "Tidak ada deskripsi")) %>
                        </p>
                        <div class="d-flex justify-content-between align-items-center mb-3">
                            <span class="text-muted small">
                                <i class="bi bi-clock me-1"></i><%= quiz.getDuration() %> menit
                            </span>
                            <span class="text-muted small">
                                <i class="bi bi-question-circle me-1"></i><%= quiz.getQuestionCount() %> soal
                            </span>
                        </div>
                        <% if (isTimeout) { %>
                        <div class="alert alert-warning py-2 mb-3 text-center">
                            <i class="bi bi-clock-history me-1"></i>
                            <strong>Waktu Habis!</strong> Nilai: <%= String.format("%.0f", sub.getScore()) %>
                        </div>
                        <div class="alert alert-info py-2 mb-3 text-center">
                            <i class="bi bi-info-circle me-1"></i>
                            <small>Hubungi admin untuk mengizinkan retake quiz ini</small>
                        </div>
                        <a href="../ExamServlet?action=result&submissionId=<%= sub.getId() %>"
                           class="btn btn-outline-warning w-100">
                            <i class="bi bi-eye me-1"></i>Lihat Hasil
                        </a>
                        <% } else if (hasSubmitted) { %>
                        <div class="d-flex gap-2">
                            <a href="../ExamServlet?action=result&submissionId=<%= sub.getId() %>"
                               class="btn btn-outline-primary w-100">
                                <i class="bi bi-eye me-1"></i>Lihat Hasil
                            </a>
                        </div>
                        <div class="text-center mt-2">
                            <strong>Nilai: <%= String.format("%.0f", sub.getScore()) %></strong>
                        </div>
                        <% } else { %>
                        <button type="button" class="btn btn-primary w-100"
                                onclick="showStartQuizModal(<%= quiz.getId() %>, '<%= ValidationUtil.sanitizeHtml(ValidationUtil.sanitizeJs(quiz.getTitle())) %>', <%= quiz.getDuration() %>, <%= quiz.getQuestionCount() %>)">
                            <i class="bi bi-play-fill me-1"></i>Mulai Quiz
                        </button>
                        <% } %>
                    </div>
                </div>
            </div>
            <% } %>
        </div>
        <% } else { %>
        <div class="card">
            <div class="card-body text-center py-5">
                <i class="bi bi-journal-x display-1 text-muted mb-3 d-block"></i>
                <h5 class="text-muted">Belum ada quiz tersedia</h5>
                <p class="text-muted">Quiz akan muncul di sini setelah admin mempublish.</p>
            </div>
        </div>
        <% } %>

        <%-- Expired Quizzes Section --%>
        <%
        List<Quiz> expiredQuizzes = (List<Quiz>) request.getAttribute("expiredQuizzes");
        if (expiredQuizzes != null && !expiredQuizzes.isEmpty()) {
        %>
        <div class="row mt-4">
            <div class="col-12">
                <h4 class="mb-3">
                    <i class="bi bi-calendar-x me-2 text-danger"></i>
                    <span class="text-danger">Quiz Kadaluarsa</span>
                    <span class="badge bg-danger ms-2"><%= expiredQuizzes.size() %></span>
                </h4>
                <div class="alert alert-warning mb-3">
                    <i class="bi bi-exclamation-triangle-fill me-2"></i>
                    <strong>Perhatian:</strong> Quiz berikut sudah melewati batas waktu pengerjaan (deadline) dan tidak dapat dikerjakan lagi.
                    Jika Anda belum sempat mengerjakan, silakan hubungi admin untuk informasi lebih lanjut.
                </div>
            </div>
        </div>
        <div class="row g-4 mb-4">
            <% for (Quiz quiz : expiredQuizzes) {
                Submission sub = userSubmissions != null ? userSubmissions.get(quiz.getId()) : null;
                boolean hasSubmitted = sub != null && sub.isCompleted();
                boolean isTimeout = sub != null && sub.isTimeout();
            %>
            <div class="col-md-6 col-lg-4">
                <div class="card h-100 border-secondary">
                    <div class="card-header bg-secondary text-white">
                        <div class="d-flex justify-content-between align-items-center">
                            <span><%= ValidationUtil.sanitizeHtml(quiz.getTitle()) %></span>
                            <span class="badge bg-danger">
                                <i class="bi bi-calendar-x me-1"></i>Kadaluarsa
                            </span>
                        </div>
                    </div>
                    <div class="card-body">
                        <p class="card-text text-muted small mb-3">
                            <%= ValidationUtil.sanitizeHtml(quiz.getDescription() != null && quiz.getDescription().length() > 80 ?
                                quiz.getDescription().substring(0, 80) + "..." : (quiz.getDescription() != null ? quiz.getDescription() : "Tidak ada deskripsi")) %>
                        </p>
                        <div class="d-flex justify-content-between align-items-center mb-3">
                            <span class="text-muted small">
                                <i class="bi bi-clock me-1"></i><%= quiz.getDuration() %> menit
                            </span>
                            <span class="text-muted small">
                                <i class="bi bi-question-circle me-1"></i><%= quiz.getQuestionCount() %> soal
                            </span>
                        </div>
                        <% if (hasSubmitted) { %>
                        <div class="alert alert-success py-2 mb-3 text-center">
                            <i class="bi bi-check-circle me-1"></i>
                            <strong>Selesai!</strong> Nilai: <%= String.format("%.0f", sub.getScore()) %>
                        </div>
                        <a href="../ExamServlet?action=result&submissionId=<%= sub.getId() %>"
                           class="btn btn-outline-secondary w-100">
                            <i class="bi bi-eye me-1"></i>Lihat Hasil
                        </a>
                        <% } else if (isTimeout) { %>
                        <div class="alert alert-warning py-2 mb-3 text-center">
                            <i class="bi bi-clock-history me-1"></i>
                            <strong>Waktu Habis!</strong> Nilai: <%= String.format("%.0f", sub.getScore()) %>
                        </div>
                        <a href="../ExamServlet?action=result&submissionId=<%= sub.getId() %>"
                           class="btn btn-outline-secondary w-100">
                            <i class="bi bi-eye me-1"></i>Lihat Hasil
                        </a>
                        <% } else { %>
                        <div class="alert alert-danger py-2 mb-3 text-center">
                            <i class="bi bi-x-circle me-1"></i>
                            <strong>Belum Dikerjakan</strong>
                        </div>
                        <button class="btn btn-secondary w-100" disabled>
                            <i class="bi bi-x-lg me-1"></i>Quiz Kadaluarsa
                        </button>
                        <% } %>
                    </div>
                </div>
            </div>
            <% } %>
        </div>
        <% } %>
    </main>

    <!-- Start Quiz Confirmation Modal -->
    <div class="modal fade" id="startQuizModal" tabindex="-1">
        <div class="modal-dialog modal-dialog-centered">
            <div class="modal-content border-0 shadow-lg">
                <div class="modal-header bg-primary text-white border-0">
                    <h5 class="modal-title">
                        <i class="bi bi-play-circle me-2"></i>Konfirmasi Mulai Quiz
                    </h5>
                    <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal"></button>
                </div>
                <div class="modal-body text-center py-4">
                    <div class="mb-4">
                        <div class="bg-primary bg-opacity-10 rounded-circle d-inline-flex align-items-center justify-content-center"
                             style="width: 80px; height: 80px;">
                            <i class="bi bi-journal-check text-primary" style="font-size: 2.5rem;"></i>
                        </div>
                    </div>
                    <h5 class="mb-3" id="modalQuizTitle">Nama Quiz</h5>
                    <div class="row justify-content-center mb-4">
                        <div class="col-auto">
                            <div class="text-center px-3">
                                <i class="bi bi-clock text-primary fs-4"></i>
                                <div class="fw-bold" id="modalQuizDuration">30</div>
                                <small class="text-muted">menit</small>
                            </div>
                        </div>
                        <div class="col-auto">
                            <div class="text-center px-3 border-start">
                                <i class="bi bi-question-circle text-primary fs-4"></i>
                                <div class="fw-bold" id="modalQuizQuestions">10</div>
                                <small class="text-muted">soal</small>
                            </div>
                        </div>
                    </div>
                    <div class="alert alert-warning text-start mb-0">
                        <h6 class="alert-heading mb-2">
                            <i class="bi bi-exclamation-triangle me-2"></i>Perhatian!
                        </h6>
                        <ul class="mb-0 small">
                            <li>Pastikan Anda memiliki waktu yang cukup</li>
                            <li>Quiz tidak dapat dijeda setelah dimulai</li>
                            <li>Pastikan koneksi internet stabil</li>
                            <li>Jangan refresh atau tutup halaman saat mengerjakan</li>
                        </ul>
                    </div>
                </div>
                <div class="modal-footer border-0 bg-light">
                    <button type="button" class="btn btn-outline-secondary px-4" data-bs-dismiss="modal">
                        <i class="bi bi-x-lg me-1"></i>Batal
                    </button>
                    <a href="#" id="startQuizBtn" class="btn btn-primary px-4">
                        <i class="bi bi-play-fill me-1"></i>Mulai Sekarang
                    </a>
                </div>
            </div>
        </div>
    </div>

    <!-- Achievements and Certificate Eligibility Section -->
    <div class="container pb-2">
        <div class="row g-4">
            <div class="<%= certificateEligible || !eligibleSubjects.isEmpty() ? "col-lg-7" : "col-12" %>">
                <div class="card h-100">
                    <div class="card-header d-flex justify-content-between align-items-center flex-wrap gap-2">
                        <div class="d-flex align-items-center gap-2">
                            <i class="bi bi-award text-primary fs-5"></i>
                            <h5 class="mb-0">Achievement Terbaru</h5>
                            <span class="badge bg-warning text-dark"><%= achievementPoints %> pts</span>
                        </div>
                        <a href="../AchievementServlet?action=mine" class="btn btn-sm btn-outline-primary">
                            <i class="bi bi-grid me-1"></i>Lihat Semua (<%= achievementCount %>)
                        </a>
                    </div>
                    <div class="card-body">
                        <% if (recentAchievements != null && !recentAchievements.isEmpty()) { %>
                        <div class="list-group list-group-flush">
                            <% for (UserAchievement ua : recentAchievements) {
                                Achievement a = ua.getAchievement();
                                if (a == null) continue;
                                String iconCls = (a.getIcon() != null && a.getIcon().startsWith("bi-")) ? a.getIcon() : "bi-award";
                            %>
                            <div class="list-group-item px-0 py-2 d-flex justify-content-between align-items-center gap-2">
                                <div class="d-flex align-items-center gap-2">
                                    <span class="badge bg-primary"><i class="bi <%= ValidationUtil.sanitizeHtml(iconCls) %>"></i></span>
                                    <div>
                                        <div class="fw-semibold small"><%= ValidationUtil.sanitizeHtml(a.getName()) %></div>
                                        <small class="text-muted"><%= ValidationUtil.sanitizeHtml(a.getDescription()) %></small>
                                    </div>
                                </div>
                                <span class="badge bg-warning text-dark flex-shrink-0">+<%= a.getPoints() != null ? a.getPoints() : 0 %> pts</span>
                            </div>
                            <% } %>
                        </div>
                        <% } else { %>
                        <div class="text-center py-3 text-muted">
                            <i class="bi bi-award fs-2 d-block mb-2"></i>
                            <div class="small">Belum ada lencana. Selesaikan kuis untuk mengumpulkan achievement.</div>
                        </div>
                        <% } %>
                    </div>
                </div>
            </div>

            <% if (certificateEligible || !eligibleSubjects.isEmpty()) { %>
            <div class="col-lg-5">
                <div class="card h-100">
                    <div class="card-header d-flex align-items-center gap-2">
                        <i class="bi bi-patch-check-fill text-success fs-5"></i>
                        <h5 class="mb-0">Sertifikat Kelulusan</h5>
                    </div>
                    <div class="card-body d-flex flex-column justify-content-between">
                        <div>
                            <p class="small text-muted mb-3">
                                Selamat! Anda telah menyelesaikan semua kuis yang ditetapkan dan berhak mengunduh sertifikat resmi.
                            </p>
                        </div>
                        <div class="d-flex flex-column gap-2">
                            <% if (certificateEligible) { %>
                            <a href="../CertificateServlet" class="btn btn-success w-100">
                                <i class="bi bi-download me-2"></i>Unduh Sertifikat
                            </a>
                            <% } %>
                            <% if (!eligibleSubjects.isEmpty()) { %>
                            <div class="d-flex flex-wrap gap-1 pt-1">
                                <% for (String subj : eligibleSubjects) { %>
                                <a href="../CertificateServlet?subject=<%= java.net.URLEncoder.encode(subj, "UTF-8") %>"
                                   class="btn btn-sm btn-outline-primary">
                                    <i class="bi bi-file-earmark-pdf me-1"></i><%= ValidationUtil.sanitizeHtml(subj) %>
                                </a>
                                <% } %>
                            </div>
                            <% } %>
                        </div>
                    </div>
                </div>
            </div>
            <% } %>
        </div>
    </div>

    <!-- Testimonial Form -->
    <div class="container py-4">
        <div class="card border-0 shadow-sm rounded-4">
            <div class="card-body p-4">
                <div class="mb-3">
                    <h4 class="fw-bold">
                        <i class="bi bi-chat-heart text-danger me-2"></i>
                        Bagikan Pengalamanmu!
                    </h4>
                    <p class="text-muted mb-0">
                        Ceritakan pengalamanmu menggunakan Exatuy.
                        Ulasanmu dapat membantu siswa lainnya.
                    </p>
                </div>

                <form method="post"
                    action="<%= request.getContextPath() %>/TestimonialServlet">

                    <input type="hidden" name="csrfToken"
                        value="<%= session.getAttribute("csrfToken") %>">

                    <input type="hidden" name="action" value="submit">

                    <div class="mb-3">
                        <label for="rating" class="form-label fw-semibold">
                            Berikan Rating
                        </label>

                        <select class="form-select" id="rating"
                                name="rating" required>
                            <option value="">Pilih rating</option>
                            <option value="5">★★★★★ - Sangat Baik</option>
                            <option value="4">★★★★ - Baik</option>
                            <option value="3">★★★ - Cukup</option>
                            <option value="2">★★ - Kurang</option>
                            <option value="1">★ - Sangat Kurang</option>
                        </select>
                    </div>

                    <div class="mb-3">
                        <label for="content" class="form-label fw-semibold">
                            Ceritakan Pengalamanmu
                        </label>

                        <textarea class="form-control"
                                id="content"
                                name="content"
                                rows="4"
                                maxlength="1000"
                                placeholder="Apa pendapatmu tentang pengalaman belajar di Exatuy?"
                                required></textarea>

                        <div class="form-text">
                            Maksimal 1.000 karakter.
                        </div>
                    </div>

                    <button type="submit" class="btn btn-danger px-4">
                        <i class="bi bi-send me-2"></i>
                        Kirim Ulasan
                    </button>
                </form>

                <div class="alert alert-info mt-3 mb-0 small">
                    <i class="bi bi-info-circle me-2"></i>
                    Ulasan akan diperiksa oleh admin sebelum ditampilkan
                    di halaman utama Exatuy.
                </div>
            </div>
        </div>
    </div>
    <!-- End Testimonial Form -->

    <!-- Footer -->
    <footer class="bg-light py-3 mt-auto">
        <div class="container text-center">
            <span class="text-muted">&copy; 2026 Exatuy. All rights reserved.</span>
        </div>
    </footer>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.2/dist/js/bootstrap.bundle.min.js"></script>

    <!-- Floating Chatbot Launcher + Modal Tanya Kakak Tutor AI (FR-005 #2) -->
    <button type="button"
            class="btn btn-primary rounded-pill shadow-lg position-fixed d-flex align-items-center gap-2 px-3 py-2"
            style="bottom: 1.25rem; right: 1.25rem; z-index: 1040;"
            data-bs-toggle="modal" data-bs-target="#aiTutorModal"
            aria-label="Buka Chatbot Tanya Tutor AI">
        <i class="bi bi-stars"></i>
        <span class="d-none d-sm-inline fw-semibold">Tanya Tutor AI</span>
    </button>

    <div class="modal fade" id="aiTutorModal" tabindex="-1" aria-labelledby="aiTutorModalTitle" aria-hidden="true">
        <div class="modal-dialog modal-lg modal-dialog-scrollable modal-dialog-centered">
            <div class="modal-content border-0 shadow-lg">
                <div class="modal-header bg-primary text-white">
                    <div>
                        <h5 class="modal-title mb-0 text-white" id="aiTutorModalTitle">
                            <i class="bi bi-robot me-2"></i>Kakak Tutor Mentari (AI)
                        </h5>
                        <small class="opacity-75">Bantu materi pelajaran SD/SMP, kuota, &amp; info exam</small>
                    </div>
                    <div class="d-flex align-items-center gap-2 ms-auto">
                        <label for="aiChatGrade" class="visually-hidden">Jenjang Kelas</label>
                        <select id="aiChatGrade" class="form-select form-select-sm" style="width: auto;">
                            <option value="">Umum</option>
                            <option value="SD-3" <%= "SD-3".equalsIgnoreCase(studentGradeLevel) ? "selected" : "" %>>SD-3</option>
                            <option value="SD-4" <%= "SD-4".equalsIgnoreCase(studentGradeLevel) ? "selected" : "" %>>SD-4</option>
                            <option value="SD-5" <%= "SD-5".equalsIgnoreCase(studentGradeLevel) ? "selected" : "" %>>SD-5</option>
                            <option value="SD-6" <%= "SD-6".equalsIgnoreCase(studentGradeLevel) ? "selected" : "" %>>SD-6</option>
                            <option value="SMP-7" <%= "SMP-7".equalsIgnoreCase(studentGradeLevel) ? "selected" : "" %>>SMP-7</option>
                            <option value="SMP-8" <%= "SMP-8".equalsIgnoreCase(studentGradeLevel) ? "selected" : "" %>>SMP-8</option>
                            <option value="SMP-9" <%= "SMP-9".equalsIgnoreCase(studentGradeLevel) ? "selected" : "" %>>SMP-9</option>
                        </select>
                        <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal" aria-label="Tutup"></button>
                    </div>
                </div>
                <div class="modal-body bg-light">
                    <!-- Quick suggestion chips -->
                    <div class="d-flex flex-wrap gap-2 mb-3">
                        <button type="button" class="btn btn-sm btn-outline-primary ai-quick-prompt"
                                data-prompt="Kak, jelaskan cara menjumlahkan pecahan dengan penyebut berbeda">
                            Penjumlahan pecahan
                        </button>
                        <button type="button" class="btn btn-sm btn-outline-primary ai-quick-prompt"
                                data-prompt="Apa saja bahan utama dan hasil fotosintesis?">
                            Proses fotosintesis
                        </button>
                        <button type="button" class="btn btn-sm btn-outline-secondary ai-quick-prompt"
                                data-prompt="Bagaimana aturan kuota 12 poin setiap bulan?">
                            Info kuota 12 poin
                        </button>
                        <button type="button" class="btn btn-sm btn-outline-secondary ai-quick-prompt"
                                data-prompt="Di mana saya bisa melihat jadwal pengumuman terbaru?">
                            Jadwal pengumuman
                        </button>
                    </div>

                    <!-- Chat thread -->
                    <div id="aiChatMessages" class="d-flex flex-column gap-3 p-2"
                         style="min-height: 240px; max-height: 46vh; overflow-y: auto;">
                        <div class="align-self-start bg-white border rounded-3 p-3 shadow-sm" style="max-width: 88%;">
                            <div class="small fw-bold text-primary mb-1">
                                <i class="bi bi-stars me-1"></i>Kakak Tutor Mentari
                            </div>
                            <div class="small mb-0">
                                Halo <%= ValidationUtil.sanitizeHtml(currentUser.getName()) %>! Ada materi Matematika, IPA, Bahasa Indonesia, atau pertanyaan seputar kuota &amp; jadwal yang ingin kamu tanyakan?
                            </div>
                        </div>
                    </div>
                </div>
                <div class="modal-footer bg-white flex-column align-items-stretch gap-2">
                    <form id="aiChatForm" class="d-flex gap-2 w-100">
                        <label for="aiChatInput" class="visually-hidden">Tulis pertanyaan untuk Kakak Tutor AI</label>
                        <input type="text" class="form-control" id="aiChatInput" maxlength="2000"
                               placeholder="Ketik pertanyaan belajarmu di sini..." required>
                        <button type="submit" class="btn btn-primary px-3" id="aiChatSendBtn">
                            <i class="bi bi-send-fill"></i>
                        </button>
                    </form>
                    <small class="text-muted">Kakak Tutor hanya menjawab topik belajar bimbel, pembahasan soal, kuota, dan jadwal.</small>
                </div>
            </div>
        </div>
    </div>

    <script>
        (function initAiTutorChatbot() {
            var form = document.getElementById('aiChatForm');
            var input = document.getElementById('aiChatInput');
            var sendBtn = document.getElementById('aiChatSendBtn');
            var messagesEl = document.getElementById('aiChatMessages');
            var gradeSelect = document.getElementById('aiChatGrade');
            if (!form || !input || !messagesEl) return;

            var csrfToken = '<%= dashCsrfToken %>';

            function appendBubble(role, text, meta) {
                var wrap = document.createElement('div');
                wrap.className = role === 'user'
                    ? 'align-self-end bg-primary text-white rounded-3 p-3 shadow-sm text-break'
                    : 'align-self-start bg-white border rounded-3 p-3 shadow-sm text-break';
                wrap.style.maxWidth = '88%';
                wrap.style.wordBreak = 'break-word';

                if (role === 'assistant') {
                    var head = document.createElement('div');
                    head.className = 'd-flex flex-wrap align-items-center gap-2 mb-1';
                    var title = document.createElement('span');
                    title.className = 'small fw-bold ' + (meta && meta.blocked ? 'text-warning' : 'text-primary');
                    title.textContent = 'Kakak Tutor Mentari';
                    head.appendChild(title);

                    if (meta && meta.intent) {
                        var intentBadge = document.createElement('span');
                        intentBadge.className = 'badge ' + (meta.blocked ? 'bg-warning text-dark' : 'bg-light text-dark border');
                        intentBadge.textContent = meta.blocked ? 'Di luar topik belajar' : meta.intent;
                        head.appendChild(intentBadge);
                    }
                    if (meta && meta.fallback) {
                        var fbBadge = document.createElement('span');
                        fbBadge.className = 'badge bg-secondary';
                        fbBadge.textContent = 'Fallback';
                        head.appendChild(fbBadge);
                    }
                    wrap.appendChild(head);
                }

                var body = document.createElement('div');
                body.className = 'small';
                body.style.whiteSpace = 'pre-wrap';
                body.textContent = text;
                wrap.appendChild(body);

                if (meta && Array.isArray(meta.sources) && meta.sources.length > 0 && !meta.blocked) {
                    var srcWrap = document.createElement('div');
                    srcWrap.className = 'mt-2 pt-2 border-top small text-muted';
                    var srcTitle = document.createElement('div');
                    srcTitle.className = 'fw-semibold mb-1';
                    srcTitle.textContent = 'Sumber materi:';
                    srcWrap.appendChild(srcTitle);
                    var ul = document.createElement('ul');
                    ul.className = 'mb-0 ps-3';
                    meta.sources.slice(0, 3).forEach(function (src) {
                        var li = document.createElement('li');
                        var label = src.title || src.doc_id || 'Materi Kurikulum';
                        if (src.grade_level) label += ' (' + src.grade_level + ')';
                        li.textContent = label;
                        ul.appendChild(li);
                    });
                    srcWrap.appendChild(ul);
                    wrap.appendChild(srcWrap);
                }

                messagesEl.appendChild(wrap);
                messagesEl.scrollTop = messagesEl.scrollHeight;
                return wrap;
            }

            async function sendMessage(msgText) {
                var trimmed = (msgText || '').trim();
                if (!trimmed) return;

                appendBubble('user', trimmed, null);
                input.value = '';
                sendBtn.disabled = true;

                var loadingBubble = appendBubble('assistant', 'Kakak Tutor sedang mengetik...', null);

                var params = new URLSearchParams({
                    action: 'chat',
                    message: trimmed,
                    csrfToken: csrfToken
                });
                if (gradeSelect && gradeSelect.value) {
                    params.append('gradeLevel', gradeSelect.value);
                }

                try {
                    var res = await fetch('<%= request.getContextPath() %>/AiServlet', {
                        method: 'POST',
                        headers: {
                            'Content-Type': 'application/x-www-form-urlencoded',
                            'X-CSRF-Token': csrfToken
                        },
                        body: params.toString()
                    });
                    var data = await res.json();
                    loadingBubble.remove();

                    if (data.error) {
                        appendBubble('assistant', data.error, { blocked: true });
                        return;
                    }
                    if (data.available === false || data.fallback === true) {
                        appendBubble('assistant',
                            data.reply || data.answer || 'Maaf, asisten AI sedang tidak tersedia. Silakan coba lagi nanti.',
                            { fallback: true });
                        return;
                    }

                    var isBlocked = Boolean(data.blocked) || data.intent === 'out_of_context';
                    var answerText = data.answer || data.reply || 'Maaf, Kakak Tutor belum dapat menjawab pertanyaan itu.';
                    appendBubble('assistant', answerText, {
                        intent: data.intent,
                        blocked: isBlocked,
                        sources: data.sources,
                        fallback: data.provider === 'fallback'
                    });
                } catch (err) {
                    loadingBubble.remove();
                    appendBubble('assistant', 'Gagal menghubungi Kakak Tutor AI. Periksa koneksimu lalu coba lagi.', { fallback: true });
                } finally {
                    sendBtn.disabled = false;
                    input.focus();
                }
            }

            form.addEventListener('submit', function (e) {
                e.preventDefault();
                sendMessage(input.value);
            });

            document.querySelectorAll('.ai-quick-prompt').forEach(function (btn) {
                btn.addEventListener('click', function () {
                    sendMessage(btn.getAttribute('data-prompt') || '');
                });
            });
        })();
    </script>
    <script>
        function showStartQuizModal(quizId, title, duration, questions) {
            document.getElementById('modalQuizTitle').textContent = title;
            document.getElementById('modalQuizDuration').textContent = duration;
            document.getElementById('modalQuizQuestions').textContent = questions;
            document.getElementById('startQuizBtn').href = '../ExamServlet?action=start&quizId=' + quizId;

            var modal = new bootstrap.Modal(document.getElementById('startQuizModal'));
            modal.show();
        }

        // P1 #18: Live countdown to 1st of next month 00:00 WIB (UTC+7)
        (function initQuotaResetCountdown() {
            function tick() {
                var els = document.querySelectorAll('.quota-reset-countdown');
                if (!els.length) return;
                var nowUtcMs = Date.now();
                var wibOffsetMs = 7 * 60 * 60 * 1000;
                var nowWib = new Date(nowUtcMs + wibOffsetMs);
                var nextResetUtcMs = Date.UTC(nowWib.getUTCFullYear(), nowWib.getUTCMonth() + 1, 1, 0, 0, 0) - wibOffsetMs;
                var diff = Math.max(0, nextResetUtcMs - nowUtcMs);
                var days = Math.floor(diff / 86400000);
                var hours = Math.floor((diff % 86400000) / 3600000);
                var mins = Math.floor((diff % 3600000) / 60000);
                var label = days + 'h ' + String(hours).padStart(2, '0') + 'j ' + String(mins).padStart(2, '0') + 'm';
                els.forEach(function(el) { el.textContent = label; });
            }
            tick();
            setInterval(tick, 30000);
        })();
    </script>

    <!-- Google Drive Modal -->
    <% if (hasSafeGdriveLink) { %>
    <div class="modal fade" id="gdriveModal" tabindex="-1">
        <div class="modal-dialog modal-dialog-centered">
            <div class="modal-content border-0 shadow-lg">
                <div class="modal-header bg-danger text-white border-0">
                    <h5 class="modal-title">
                        <i class="bi bi-google me-2"></i>Google Drive - Pengumpulan Tugas
                    </h5>
                    <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal"></button>
                </div>
                <div class="modal-body text-center py-4">
                    <div class="mb-4">
                        <div class="bg-danger bg-opacity-10 rounded-circle d-inline-flex align-items-center justify-content-center"
                             style="width: 80px; height: 80px;">
                            <i class="bi bi-folder2-open text-danger" style="font-size: 2.5rem;"></i>
                        </div>
                    </div>
                    <h5 class="mb-3">Folder Pengumpulan Tugas & Feedback</h5>
                    <p class="text-muted mb-4">
                        Ini adalah folder Google Drive pribadi Anda untuk:
                    </p>
                    <div class="text-start bg-light p-3 rounded mb-4">
                        <ul class="mb-0">
                            <li class="mb-2"><i class="bi bi-check-circle text-success me-2"></i>Mengumpulkan tugas dan assignment</li>
                            <li class="mb-2"><i class="bi bi-check-circle text-success me-2"></i>Menerima feedback dari mentor</li>
                            <li class="mb-2"><i class="bi bi-check-circle text-success me-2"></i>Melihat hasil review dan nilai</li>
                            <li><i class="bi bi-check-circle text-success me-2"></i>Dokumen pembelajaran lainnya</li>
                        </ul>
                    </div>
                    <div class="alert alert-info text-start mb-0">
                        <i class="bi bi-info-circle me-2"></i>
                        <strong>Catatan:</strong> Pastikan Anda sudah login dengan akun Google yang terdaftar untuk mengakses folder ini.
                    </div>
                </div>
                <div class="modal-footer border-0 bg-light flex-column align-items-stretch">
                    <div class="alert <%= quotaBalance >= 1 ? "alert-success" : "alert-warning" %> small mb-2 text-start">
                        <i class="bi bi-wallet2 me-1"></i>
                        Saldo poin Anda: <strong><%= quotaBalance %> / 12</strong>.
                        Membuka sesi memotong <strong>1 poin sekali per hari WIB</strong>;
                        melihat halaman sesi tidak memotong poin<% if (quotaBalance < 1) { %> —
                        jika belum membuka hari ini, <a href="PaymentSettingsServlet?action=checkout">beli paket kuota</a> dulu<% } %>.
                    </div>
                    <div class="d-flex gap-2">
                        <button type="button" class="btn btn-outline-secondary px-4 flex-fill" data-bs-dismiss="modal">
                            <i class="bi bi-x-lg me-1"></i>Tutup
                        </button>
                        <a href="GMeetServlet" class="btn btn-danger px-4 flex-fill">
                            <i class="bi bi-box-arrow-up-right me-1"></i>
                            Lihat Sesi <%= isGmeetLink ? "Google Meet" : "Google Drive" %>
                        </a>
                    </div>
                </div>
            </div>
        </div>
    </div>
    <% } %>
</body>
</html>
