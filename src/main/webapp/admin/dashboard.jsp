<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ page import="com.examora.model.User" %>
<%@ page import="java.util.List" %>
<%@ page import="java.util.Map" %>
<%@ page import="com.examora.util.ValidationUtil" %>
<%
    User currentUser = (User) session.getAttribute("user");
    if (currentUser == null || !currentUser.isAdmin()) {
        response.sendRedirect("../LoginServlet");
        return;
    }

    // Get statistics
    Integer totalUsers = (Integer) request.getAttribute("totalUsers");
    Integer totalAdmins = (Integer) request.getAttribute("totalAdmins");
    Integer totalQuizzes = (Integer) request.getAttribute("totalQuizzes");
    Integer totalSubmissions = (Integer) request.getAttribute("totalSubmissions");
    Integer totalAttendanceSessions = (Integer) request.getAttribute("totalAttendanceSessions");
    Integer activeAttendanceSessions = (Integer) request.getAttribute("activeAttendanceSessions");
    List<?> quizzes = (List<?>) request.getAttribute("quizzes");
    List<?> submissions = (List<?>) request.getAttribute("submissions");

    String success = (String) request.getAttribute("success");
    String error = (String) request.getAttribute("error");

    String dashCsrfToken = (String) session.getAttribute("csrfToken");
    if (dashCsrfToken == null) {
        dashCsrfToken = java.util.UUID.randomUUID().toString();
        session.setAttribute("csrfToken", dashCsrfToken);
    }
%>
<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Dashboard Admin - Exatuy</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.2/dist/css/bootstrap.min.css" rel="stylesheet">
    <link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.1/font/bootstrap-icons.css" rel="stylesheet">
    <link href="../assets/css/style.css" rel="stylesheet">
    <link rel="icon" type="image/svg+xml" href="../assets/img/favicon.svg?v=5">
<link href="../assets/css/handdrawn.css" rel="stylesheet">
</head>
<body>
    <!-- Sidebar -->
    <%@ include file="sidebar.jsp" %>

    <!-- Main Content -->
    <div class="main-content">
        <!-- Header -->
        <div class="d-flex justify-content-between align-items-center mb-4">
            <div>
                <h1 class="h3 mb-0">Dashboard Admin</h1>
                <p class="text-muted mb-0">Selamat datang, <%= ValidationUtil.sanitizeHtml(currentUser.getName()) %></p>
            </div>
            <div>
                <a href="../QuizServlet?action=create" class="btn btn-primary">
                    <i class="bi bi-plus-lg me-2"></i>Buat Quiz Baru
                </a>
            </div>
        </div>

        <% if (success != null) { %>
        <div class="alert alert-success alert-dismissible fade show" role="alert">
            <i class="bi bi-check-circle me-2"></i><%= ValidationUtil.sanitizeHtml(success) %>
            <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
        </div>
        <% } %>

        <% if (error != null) { %>
        <div class="alert alert-danger alert-dismissible fade show" role="alert">
            <i class="bi bi-exclamation-triangle me-2"></i><%= ValidationUtil.sanitizeHtml(error) %>
            <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
        </div>
        <% } %>

        <!-- Stats Cards -->
        <div class="row g-4 mb-4">
            <div class="col-lg-3 col-md-6">
                <div class="card stat-card bg-primary text-white h-100">
                    <div class="card-body">
                        <div class="d-flex justify-content-between align-items-center">
                            <div>
                                <p class="mb-1 opacity-75">Total Peserta</p>
                                <h2 class="stat-value mb-0"><%= totalUsers != null ? totalUsers : 0 %></h2>
                            </div>
                            <i class="bi bi-people stat-icon"></i>
                        </div>
                    </div>
                </div>
            </div>
            <div class="col-lg-3 col-md-6">
                <div class="card stat-card bg-success text-white h-100">
                    <div class="card-body">
                        <div class="d-flex justify-content-between align-items-center">
                            <div>
                                <p class="mb-1 opacity-75">Total Quiz</p>
                                <h2 class="stat-value mb-0"><%= totalQuizzes != null ? totalQuizzes : 0 %></h2>
                            </div>
                            <i class="bi bi-journal-text stat-icon"></i>
                        </div>
                    </div>
                </div>
            </div>
            <div class="col-lg-3 col-md-6">
                <div class="card stat-card bg-info text-white h-100">
                    <div class="card-body">
                        <div class="d-flex justify-content-between align-items-center">
                            <div>
                                <p class="mb-1 opacity-75">Sesi Absensi</p>
                                <h2 class="stat-value mb-0"><%= totalAttendanceSessions != null ? totalAttendanceSessions : 0 %></h2>
                                <small class="opacity-75"><%= activeAttendanceSessions != null ? activeAttendanceSessions : 0 %> aktif</small>
                            </div>
                            <i class="bi bi-check2-square stat-icon"></i>
                        </div>
                    </div>
                </div>
            </div>
            <div class="col-lg-3 col-md-6">
                <div class="card stat-card bg-warning text-dark h-100">
                    <div class="card-body">
                        <div class="d-flex justify-content-between align-items-center">
                            <div>
                                <p class="mb-1 opacity-75">Total Submissions</p>
                                <h2 class="stat-value mb-0"><%= totalSubmissions != null ? totalSubmissions : 0 %></h2>
                            </div>
                            <i class="bi bi-file-earmark-check stat-icon"></i>
                        </div>
                    </div>
                </div>
            </div>
        </div>

        <!-- Recent Quizzes -->
        <div class="row g-4">
            <div class="col-md-8">
                <div class="card">
                    <div class="card-header d-flex justify-content-between align-items-center">
                        <h5 class="mb-0"><i class="bi bi-journal-text me-2"></i>Quiz Terbaru</h5>
                        <a href="../QuizServlet?action=list" class="btn btn-sm btn-outline-primary">Lihat Semua</a>
                    </div>
                    <div class="card-body">
                        <% if (quizzes != null && !quizzes.isEmpty()) { %>
                        <div class="table-responsive">
                            <table class="table table-hover">
                                <thead>
                                    <tr>
                                        <th>Judul</th>
                                        <th>Durasi</th>
                                        <th>Soal</th>
                                        <th>Status</th>
                                        <th>Aksi</th>
                                    </tr>
                                </thead>
                                <tbody>
                                    <% for (Object q : quizzes) {
                                        com.examora.model.Quiz quiz = (com.examora.model.Quiz) q;
                                    %>
                                    <tr>
                                        <td><%= ValidationUtil.sanitizeHtml(quiz.getTitle()) %></td>
                                        <td><%= quiz.getDuration() %> menit</td>
                                        <td><%= quiz.getQuestionCount() %> soal</td>
                                        <td>
                                            <% if (quiz.getIsActive()) { %>
                                            <span class="badge bg-success">Published</span>
                                            <% } else { %>
                                            <span class="badge bg-secondary">Draft</span>
                                            <% } %>
                                        </td>
                                        <td>
                                            <a href="../QuizServlet?action=view&id=<%= quiz.getId() %>"
                                               class="btn btn-sm btn-outline-info" title="Lihat">
                                                <i class="bi bi-eye"></i>
                                            </a>
                                            <a href="../QuestionServlet?action=list&quizId=<%= quiz.getId() %>"
                                               class="btn btn-sm btn-outline-primary" title="Edit Soal">
                                                <i class="bi bi-pencil"></i>
                                            </a>
                                        </td>
                                    </tr>
                                    <% } %>
                                </tbody>
                            </table>
                        </div>
                        <% } else { %>
                        <div class="text-center py-4 text-muted">
                            <i class="bi bi-journal-x display-4 d-block mb-2"></i>
                            Belum ada quiz. <a href="../QuizServlet?action=create">Buat quiz pertama</a>
                        </div>
                        <% } %>
                    </div>
                </div>
            </div>

            <!-- Quick Actions -->
            <div class="col-md-4">
                <div class="card">
                    <div class="card-header">
                        <h5 class="mb-0"><i class="bi bi-lightning me-2"></i>Aksi Cepat</h5>
                    </div>
                    <div class="card-body">
                        <div class="d-grid gap-2">
                            <a href="../QuizServlet?action=create" class="btn btn-outline-primary">
                                <i class="bi bi-plus-circle me-2"></i>Buat Quiz Baru
                            </a>
                            <a href="../AttendanceServlet?action=list" class="btn btn-outline-success">
                                <i class="bi bi-check2-square me-2"></i>Kelola Absensi
                            </a>
                            <a href="../AdminServlet?action=users" class="btn btn-outline-info">
                                <i class="bi bi-people me-2"></i>Kelola User
                            </a>
                            <a href="../AdminServlet?action=statistics" class="btn btn-outline-secondary">
                                <i class="bi bi-graph-up me-2"></i>Lihat Statistik
                            </a>
                        </div>
                    </div>
                </div>

                <div class="card mt-4">
                    <div class="card-header">
                        <h5 class="mb-0"><i class="bi bi-info-circle me-2"></i>Informasi</h5>
                    </div>
                    <div class="card-body">
                        <p class="text-muted small mb-2">
                            <i class="bi bi-person-badge me-2"></i>
                            Login sebagai: <strong><%= ValidationUtil.sanitizeHtml(currentUser.getEmail()) %></strong>
                        </p>
                        <p class="text-muted small mb-2">
                            <i class="bi bi-shield-check me-2"></i>
                            Role: <span class="badge bg-primary">Admin</span>
                        </p>
                    </div>
                </div>
            </div>
        </div>

        <!-- AI & Data Science Summary Row (FR-005 #4 & FR-006) -->
        <div class="row g-4 mt-2">
            <!-- Kartu Ringkasan Sentimen Ulasan Siswa -->
            <div class="col-lg-7">
                <div class="card h-100">
                    <div class="card-header d-flex justify-content-between align-items-center flex-wrap gap-2">
                        <h5 class="mb-0"><i class="bi bi-emoji-smile me-2 text-success"></i>Ringkasan Sentimen Siswa</h5>
                        <div class="d-flex gap-2">
                            <button type="button" class="btn btn-sm btn-outline-secondary" id="dashSentimentRefresh" aria-label="Muat ulang ringkasan sentimen">
                                <i class="bi bi-arrow-clockwise"></i>
                            </button>
                            <a href="../AdminServlet?action=aiAnalytics" class="btn btn-sm btn-outline-primary">
                                Detail AI/DS
                            </a>
                        </div>
                    </div>
                    <div class="card-body">
                        <div id="dashSentimentBody"></div>
                        <hr class="my-3">
                        <form id="dashSentimentTestForm" class="d-flex flex-wrap gap-2 align-items-center">
                            <label for="dashSentimentTestInput" class="visually-hidden">Uji kalimat sentimen</label>
                            <input type="text" class="form-control form-control-sm flex-grow-1" id="dashSentimentTestInput"
                                   maxlength="400" placeholder="Uji klasifikasi sentimen AI (mis. Penjelasan sangat jelas)">
                            <button type="submit" class="btn btn-sm btn-primary">
                                <i class="bi bi-magic me-1"></i>Uji Sentimen
                            </button>
                            <div id="dashSentimentTestResult" class="w-100"></div>
                        </form>
                    </div>
                </div>
            </div>

            <!-- Kartu Ringkasan Prediksi DS -->
            <div class="col-lg-5">
                <div class="card h-100">
                    <div class="card-header d-flex justify-content-between align-items-center">
                        <h5 class="mb-0"><i class="bi bi-cpu me-2 text-primary"></i>Prediksi Risiko Remedial (DS)</h5>
                        <span class="badge bg-warning text-dark" id="dashDsDummyBadge" style="display:none;">Data Dummy</span>
                    </div>
                    <div class="card-body">
                        <div id="dashDsSummary">
                            <div class="text-center py-4 text-muted">
                                <div class="spinner-border spinner-border-sm text-primary me-2" role="status"></div>
                                Memuat analitik DS...
                            </div>
                        </div>
                    </div>
                    <div class="card-footer bg-transparent d-flex justify-content-between align-items-center">
                        <small class="text-muted">Topik tersulit, risiko, &amp; upload dataset</small>
                        <a href="../AdminServlet?action=aiAnalytics" class="btn btn-sm btn-primary">
                            <i class="bi bi-bar-chart-line me-1"></i>Buka Analitik AI &amp; DS
                        </a>
                    </div>
                </div>
            </div>
        </div>

        <!-- Follow-up Card: Negative Feedback Needing Action -->
        <div class="row g-4 mt-1">
            <div class="col-12">
                <div class="card">
                    <div class="card-header d-flex justify-content-between align-items-center flex-wrap gap-2">
                        <h5 class="mb-0">
                            <i class="bi bi-exclamation-diamond me-2 text-danger"></i>Perlu Ditindaklanjuti
                        </h5>
                        <div class="d-flex gap-2">
                            <button type="button" class="btn btn-sm btn-outline-secondary" id="dashNegFeedbackRefresh" title="Muat ulang daftar tindak lanjut">
                                <i class="bi bi-arrow-clockwise"></i>
                            </button>
                            <a href="../AdminServlet?action=aiAnalytics" class="btn btn-sm btn-outline-primary">
                                Detail Analitik
                            </a>
                        </div>
                    </div>
                    <div class="card-body">
                        <div id="dashNegativeFeedbackBody">
                            <div class="text-center py-4 text-muted">
                                <div class="spinner-border spinner-border-sm text-danger me-2" role="status"></div>
                                Memuat daftar ulasan negatif...
                            </div>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.2/dist/js/bootstrap.bundle.min.js"></script>
    <script src="../assets/js/ai-sentiment-card.js"></script>
    <script>
        (function () {
            ExatuySentimentCard.init({
                baseUrl: '../AiServlet',
                csrfToken: '<%= dashCsrfToken %>',
                containerId: 'dashSentimentBody',
                refreshBtnId: 'dashSentimentRefresh',
                testFormId: 'dashSentimentTestForm',
                testInputId: 'dashSentimentTestInput',
                testResultId: 'dashSentimentTestResult'
            });

            ExatuySentimentCard.initNegativeFeedbackCard({
                baseUrl: '../AiServlet',
                containerId: 'dashNegativeFeedbackBody',
                refreshBtnId: 'dashNegFeedbackRefresh',
                limit: 5
            });

            var dsContainer = document.getElementById('dashDsSummary');
            var dummyBadge = document.getElementById('dashDsDummyBadge');
            if (!dsContainer) return;

            fetch('../AiServlet?action=analytics&topN=5', { headers: { 'Accept': 'application/json' } })
                .then(function (r) { return r.json(); })
                .then(function (data) {
                    dsContainer.innerHTML = '';
                    if (data.available === false) {
                        var msg = document.createElement('div');
                        msg.className = 'alert alert-warning mb-0 small text-break';
                        msg.textContent = data.message || 'Layanan DS belum dapat dihubungi.';
                        dsContainer.appendChild(msg);
                        return;
                    }
                    if (data.dummy_data && dummyBadge) {
                        dummyBadge.style.display = 'inline-block';
                    }
                    var kpi = data.kpi || {};
                    var row = document.createElement('div');
                    row.className = 'row g-2 mb-3 text-center';
                    [
                        { label: 'Total Siswa', val: kpi.total_siswa || 0, cls: 'bg-light', lblCls: 'text-muted', valCls: '' },
                        { label: 'Berisiko', val: kpi.siswa_berisiko || 0, cls: 'bg-danger bg-opacity-10', lblCls: 'text-danger', valCls: 'text-danger' },
                        { label: '% Risiko', val: (kpi.persentase_berisiko || 0) + '%', cls: 'bg-primary bg-opacity-10', lblCls: 'text-primary', valCls: 'text-primary' }
                    ].forEach(function (card) {
                        var col = document.createElement('div');
                        col.className = 'col-4';
                        var box = document.createElement('div');
                        box.className = 'p-2 rounded ' + card.cls;
                        var lbl = document.createElement('div');
                        lbl.className = 'small ' + card.lblCls;
                        lbl.textContent = card.label;
                        var val = document.createElement('div');
                        val.className = 'fw-bold fs-5 ' + card.valCls;
                        val.textContent = String(card.val);
                        box.appendChild(lbl);
                        box.appendChild(val);
                        col.appendChild(box);
                        row.appendChild(col);
                    });
                    dsContainer.appendChild(row);

                    var topics = Array.isArray(data.hardest_topics) ? data.hardest_topics : [];
                    if (topics.length > 0) {
                        var h = document.createElement('div');
                        h.className = 'small fw-semibold text-muted mb-1';
                        h.textContent = 'Topik Tersulit:';
                        dsContainer.appendChild(h);
                        var ul = document.createElement('ul');
                        ul.className = 'list-unstyled small mb-0';
                        topics.slice(0, 3).forEach(function (t) {
                            var li = document.createElement('li');
                            li.className = 'd-flex justify-content-between py-1 border-bottom';
                            var nameSpan = document.createElement('span');
                            nameSpan.textContent = (t.topic || '-') + ' (' + (t.kelompok || '-') + ')';
                            var errBadge = document.createElement('span');
                            errBadge.className = 'badge bg-danger';
                            errBadge.textContent = Math.round((t.rata_rata_error || 0) * 100) + '% error';
                            li.appendChild(nameSpan);
                            li.appendChild(errBadge);
                            ul.appendChild(li);
                        });
                        dsContainer.appendChild(ul);
                    }
                })
                .catch(function () {
                    dsContainer.innerHTML = '<div class="alert alert-warning mb-0 small">Gagal memuat analitik DS.</div>';
                });
        })();
    </script>
</body>
</html>
