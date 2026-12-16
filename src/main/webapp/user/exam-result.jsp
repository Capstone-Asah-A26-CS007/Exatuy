<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<%@ page import="com.examora.model.User" %>
<%@ page import="com.examora.model.Quiz" %>
<%@ page import="com.examora.model.Submission" %>
<%@ page import="com.examora.model.Answer" %>
<%@ page import="com.examora.util.ValidationUtil" %>
<%@ page import="java.util.List" %>
<%@ page import="java.time.ZoneId" %>
<%@ page import="java.time.format.DateTimeFormatter" %>
<%!
    private static String attrEsc(String s) {
        if (s == null) return "";
        return s.replace("&", "&amp;").replace("\"", "&quot;")
                .replace("<", "&lt;").replace(">", "&gt;").replace("'", "&#39;");
    }
%>
<%
    User currentUser = (User) session.getAttribute("user");
    if (currentUser == null) {
        response.sendRedirect("../LoginServlet");
        return;
    }
    Submission submission = (Submission) request.getAttribute("submission");
    Quiz quiz = (Quiz) request.getAttribute("quiz");
    if (submission == null) {
        response.sendRedirect("../ExamServlet?action=list");
        return;
    }
    List<Answer> answers = submission.getAnswers();

    // Check if review mode is enabled
    boolean showReview = quiz == null || quiz.getShowReview() == null || quiz.getShowReview();

    // Check if correct answers should be hidden (retake exploit prevention)
    boolean hideCorrectAnswers = Boolean.TRUE.equals(request.getAttribute("hideCorrectAnswers"));

    // Determine score class
    String scoreClass = "poor";
    if (submission.getScore() >= 90) scoreClass = "excellent";
    else if (submission.getScore() >= 75) scoreClass = "good";
    else if (submission.getScore() >= 60) scoreClass = "average";

    String scoreMessage = "";
    if (submission.getScore() >= 90) scoreMessage = "Luar biasa! Performa sangat baik!";
    else if (submission.getScore() >= 75) scoreMessage = "Bagus! Anda lulus dengan baik.";
    else if (submission.getScore() >= 60) scoreMessage = "Cukup baik. Masih bisa ditingkatkan.";
    else scoreMessage = "Perlu belajar lebih giat lagi.";

    String gdriveLink = currentUser.getGdriveLink() != null ? currentUser.getGdriveLink().trim() : "";
    boolean hasSafeGdriveLink = gdriveLink.startsWith("https://drive.google.com/") || gdriveLink.startsWith("https://docs.google.com/");

    ZoneId jakartaZone = ZoneId.of("Asia/Jakarta");
    DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy").withZone(jakartaZone);

    String resultCsrfToken = (String) session.getAttribute("csrfToken");
    if (resultCsrfToken == null) {
        resultCsrfToken = java.util.UUID.randomUUID().toString();
        session.setAttribute("csrfToken", resultCsrfToken);
    }
    String studentGradeLevel = currentUser.getGradeLevel() != null ? currentUser.getGradeLevel().trim() : "";

    // Student Feedback state
    boolean hasStudentFeedback = Boolean.TRUE.equals(
        request.getAttribute("hasStudentFeedback")
    );

    boolean feedbackWindowOpen = Boolean.TRUE.equals(
    request.getAttribute("feedbackWindowOpen")
    );

    boolean feedbackAlreadySentThisMonth = Boolean.TRUE.equals(
        request.getAttribute("feedbackAlreadySentThisMonth")
    );

    String feedbackSuccess = (String) session.getAttribute("flashFeedbackSuccess");
    String feedbackError = (String) session.getAttribute("flashFeedbackError");

    session.removeAttribute("flashFeedbackSuccess");
    session.removeAttribute("flashFeedbackError");

    boolean canSubmitFeedback = currentUser.isPeserta()
        && submission.getUserId().equals(currentUser.getId())
        && submission.isCompleted();
%>
<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Hasil Ujian - Exatuy</title>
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
    <div class="container py-5">
        <!-- Result Summary -->
        <div class="result-summary mb-5 fade-in">
            <div class="row align-items-center">
                <div class="col-md-6 text-center">
                    <h2 class="mb-3">
                        <%= ValidationUtil.sanitizeHtml(submission.getQuizTitle()) %>
                        <% if (submission.getIsRetake() != null && submission.getIsRetake()) { %>
                            <span class="badge bg-warning text-dark ms-2">
                                <i class="bi bi-arrow-clockwise"></i> Retake
                            </span>
                        <% } %>
                        <% if (submission.isTimeout()) { %>
                            <span class="badge bg-danger ms-2">
                                <i class="bi bi-clock-history"></i> Timeout
                            </span>
                        <% } %>
                        <% boolean anyEssayAi = submission.isAiGraded() || (answers != null && answers.stream().anyMatch(a -> a.getAiReason() != null && !a.getAiReason().isBlank())); %>
                        <% boolean anyNeedsReview = submission.isNeedsReview() || (answers != null && answers.stream().anyMatch(Answer::isNeedsReview)); %>
                        <% if (anyEssayAi) { %>
                            <span class="badge bg-info ms-2">
                                <i class="bi bi-stars me-1"></i>Ditinjau AI
                            </span>
                        <% } %>
                        <% if (anyNeedsReview) { %>
                            <span class="badge bg-warning text-dark ms-2">
                                <i class="bi bi-hourglass-split me-1"></i>Perlu Review Pengajar
                            </span>
                        <% } %>
                    </h2>
                    <div class="score-display <%= scoreClass %>">
                        <%= String.format("%.0f", submission.getScore()) %>
                    </div>
                    <p class="lead mt-2"><%= scoreMessage %></p>
                </div>
                <div class="col-md-6">
                    <div class="row text-center">
                        <div class="col-4">
                            <div class="border-end">
                                <h4><%= submission.getTotalQuestions() %></h4>
                                <small class="opacity-75">Total Soal</small>
                            </div>
                        </div>
                        <div class="col-4">
                            <div class="border-end">
                                <h4 class="text-success"><%= submission.getCorrectAnswers() %></h4>
                                <small class="opacity-75">Benar</small>
                            </div>
                        </div>
                        <div class="col-4">
                            <h4 class="text-danger"><%= submission.getTotalQuestions() - submission.getCorrectAnswers() %></h4>
                            <small class="opacity-75">Salah</small>
                        </div>
                    </div>
                    <hr class="my-3 opacity-25">
                    <div class="row">
                        <div class="col-6">
                            <i class="bi bi-clock me-2"></i>Waktu: <%= submission.getFormattedTimeSpent() %>
                        </div>
                        <div class="col-6">
                            <i class="bi bi-calendar me-2"></i><%= submission.getSubmittedAt() != null ?
                                submission.getSubmittedAt().atZone(ZoneId.systemDefault()).withZoneSameInstant(jakartaZone).format(dateFormatter) : "-" %>
                        </div>
                    </div>
                </div>
            </div>
        </div>

        <!-- Student Feedback -->
        <% if (canSubmitFeedback) { %>
        <div class="card shadow-sm mb-4">
            <div class="card-body p-4 text-center">
                <h4 class="mb-2">
                    <i class="bi bi-chat-heart me-2"></i>Bagaimana pengalaman ujianmu?
                </h4>
                <p class="text-muted mb-4">
                    Berikan penilaian dan ulasan untuk membantu kami meningkatkan kualitas Exatuy.
                </p>

                <% if (feedbackSuccess != null) { %>
                    <div class="alert alert-success"><%= attrEsc(feedbackSuccess) %></div>
                <% } %>
                <% if (feedbackError != null) { %>
                    <div class="alert alert-danger"><%= attrEsc(feedbackError) %></div>
                <% } %>

                <% if (hasStudentFeedback) { %>
                    <div class="alert alert-info mb-0">
                        <i class="bi bi-check-circle me-2"></i>
                        Terima kasih! Ulasan kamu sudah kami terima.
                    </div>

                <% } else if (feedbackAlreadySentThisMonth) { %>
                    <div class="alert alert-info mb-0">
                        <i class="bi bi-calendar-check me-2"></i>
                        Kamu sudah mengirim ulasan untuk bulan ini.
                        Terima kasih atas partisipasimu!
                    </div>

                <% } else if (!feedbackWindowOpen) { %>
                    <div class="alert alert-warning mb-0">
                        <i class="bi bi-calendar-event me-2"></i>
                        Form ulasan hanya tersedia pada minggu terakhir setiap bulan.
                        Silakan kembali saat periode feedback dibuka.
                    </div>

                <% } else { %>
                    <form action="../FeedbackServlet" method="post" class="text-start">
                        <input type="hidden" name="attemptId" value="<%= submission.getId() %>">
                        <input type="hidden" name="csrfToken" value="<%= attrEsc(resultCsrfToken) %>">

                        <label class="form-label fw-semibold d-block text-center">
                            Berikan rating (1–5 bintang)
                        </label>

                        <div class="student-rating mb-4">
                            <% for (int rating = 5; rating >= 1; rating--) { %>
                                <input type="radio" id="rating<%= rating %>"
                                    name="rating" value="<%= rating %>" required>
                                <label for="rating<%= rating %>" title="<%= rating %> bintang">
                                    <i class="bi bi-star-fill"></i>
                                </label>
                            <% } %>
                        </div>

                        <label for="feedbackText" class="form-label fw-semibold">
                            Ulasan atau saran
                        </label>

                        <textarea class="form-control mb-3" id="feedbackText"
                                name="feedbackText" rows="4" maxlength="1000"
                                placeholder="Ceritakan pengalamanmu mengikuti ujian ini..."
                                required></textarea>

                        <div class="text-center">
                            <button type="submit" class="btn btn-primary px-4">
                                <i class="bi bi-send me-2"></i>Kirim Ulasan
                            </button>
                        </div>
                    </form>
                <% } %>
            </div>
        </div>
        <% } %>
        <!-- Action Buttons -->
        <div class="text-center mb-4">
            <a href="../ExamServlet?action=list" class="btn btn-primary btn-lg me-2">
                <i class="bi bi-journal-text me-2"></i>Quiz Lainnya
            </a>
            <a href="../ExamServlet?action=dashboard" class="btn btn-outline-primary btn-lg">
                <i class="bi bi-house me-2"></i>Dashboard
            </a>
        </div>

        <!-- Answer Review -->
        <% if (showReview) { %>
        <div class="card">
            <div class="card-header">
                <h5 class="mb-0"><i class="bi bi-list-check me-2"></i>Review Jawaban</h5>
            </div>
            <div class="card-body">
                <% if (answers != null && !answers.isEmpty()) {
                    for (int i = 0; i < answers.size(); i++) {
                        Answer ans = answers.get(i);
                        boolean isCorrect = ans.getIsCorrect() != null && ans.getIsCorrect();
                        String userAnswer = ans.getSelectedAnswer();
                        boolean hasAnswer = userAnswer != null && !userAnswer.isEmpty();
                        boolean isEssay = ans.isEssay();
                        boolean hasAiReason = ans.getAiReason() != null && !ans.getAiReason().isBlank();
                        boolean ansNeedsReview = ans.isNeedsReview();
                %>
                <div class="card mb-3 border-<%= ansNeedsReview ? "warning" : (isCorrect ? "success" : "danger") %>">
                    <div class="card-header bg-<%= ansNeedsReview ? "warning" : (isCorrect ? "success" : "danger") %> <%= ansNeedsReview ? "text-dark" : "text-white" %> py-2">
                        <div class="d-flex justify-content-between align-items-center flex-wrap gap-2">
                            <span>
                                <strong>Soal #<%= i + 1 %></strong>
                                <% if (isEssay || hasAiReason) { %>
                                <span class="badge bg-info ms-2"><i class="bi bi-stars me-1"></i>Ditinjau AI</span>
                                <% } %>
                                <% if (ansNeedsReview) { %>
                                <span class="badge bg-dark ms-1">Perlu Review</span>
                                <% } %>
                            </span>
                            <span>
                                <% if (ansNeedsReview) { %>
                                <i class="bi bi-hourglass-split me-1"></i>Menunggu Review
                                <% } else if (isCorrect) { %>
                                <i class="bi bi-check-circle-fill me-1"></i>Benar
                                <% } else { %>
                                <i class="bi bi-x-circle-fill me-1"></i>Salah
                                <% } %>
                            </span>
                        </div>
                    </div>
                    <div class="card-body">
                        <p class="mb-3"><%= ValidationUtil.sanitizeHtml(ans.getQuestionText() != null ? ans.getQuestionText() : "Pertanyaan tidak tersedia") %></p>
                        <% if (ans.getImagePath() != null && !ans.getImagePath().isEmpty()) { %>
                        <div class="mb-3 text-center">
                            <img src="../<%= ans.getImagePath() %>" alt="Question Image"
                                 class="img-fluid rounded" style="max-width: 100%; max-height: 300px;">
                        </div>
                        <% } %>
                        <div class="row">
                            <div class="col-12">
                                <p class="mb-1">
                                    <strong><%= isEssay ? "Jawaban Esai Anda:" : "Jawaban Anda:" %></strong>
                                    <%
                                        String answerDisplay;
                                        if (!hasAnswer) {
                                            answerDisplay = "Tidak dijawab";
                                        } else if (isEssay) {
                                            answerDisplay = userAnswer;
                                        } else {
                                            String optText = ans.getSelectedAnswerText();
                                            answerDisplay = optText != null ? userAnswer + ". " + optText : userAnswer;
                                        }
                                    %>
                                    <span class="<%= ansNeedsReview ? "text-dark" : (isCorrect ? "text-success" : "text-danger") %>">
                                        <%= ValidationUtil.sanitizeHtml(answerDisplay) %>
                                    </span>
                                    <% if (ans.getAiScore() != null) { %>
                                    <span class="badge bg-secondary ms-2">Skor AI: <%= String.format(java.util.Locale.US, "%.0f", ans.getAiScore()) %></span>
                                    <% } %>
                                </p>
                            </div>
                        </div>
                        <%-- Show AI essay grading reason if available --%>
                        <% if (hasAiReason) { %>
                        <div class="mt-3 p-3 rounded border bg-primary bg-opacity-10">
                            <p class="mb-0 text-dark">
                                <i class="bi bi-stars text-primary me-2"></i>
                                <strong>Alasan Penilaian AI:</strong> <%= ValidationUtil.sanitizeHtml(ans.getAiReason()) %>
                            </p>
                        </div>
                        <% } %>
                        <%-- Show explanation/solution if available --%>
                        <% if (ans.getExplanation() != null && !ans.getExplanation().isEmpty()) { %>
                        <div class="mt-3 p-2 bg-light rounded">
                            <p class="mb-0">
                                <i class="bi bi-lightbulb text-warning me-2"></i>
                                <strong>Pembahasan:</strong> <%= ValidationUtil.sanitizeHtml(ans.getExplanation()) %>
                            </p>
                        </div>
                        <% } %>
                        <% if (!hideCorrectAnswers) { %>
                        <div class="mt-3">
                            <button type="button" class="btn btn-sm btn-outline-primary btn-student-ai-explain"
                                    data-question="<%= attrEsc(ans.getQuestionText()) %>"
                                    data-opt-a="<%= attrEsc(ans.getOptionA()) %>"
                                    data-opt-b="<%= attrEsc(ans.getOptionB()) %>"
                                    data-opt-c="<%= attrEsc(ans.getOptionC()) %>"
                                    data-opt-d="<%= attrEsc(ans.getOptionD()) %>"
                                    data-student="<%= attrEsc(userAnswer) %>"
                                    data-correct="<%= attrEsc(ans.getCorrectAnswer()) %>"
                                    data-subject="<%= attrEsc(quiz != null ? quiz.getEffectiveSubject() : "") %>">
                                <i class="bi bi-stars me-1"></i>Bahas dengan Kakak Tutor AI
                            </button>
                        </div>
                        <% } %>
                    </div>
                </div>
                <% }
                } else { %>
                <div class="text-center py-4 text-muted">
                    <i class="bi bi-eye-slash display-4 d-block mb-2"></i>
                    Tidak ada detail jawaban tersedia.
                </div>
                <% } %>
            </div>
        </div>
        <% } else { %>
        <div class="card">
            <div class="card-body text-center py-5">
                <i class="bi bi-eye-slash display-1 text-muted mb-3 d-block"></i>
                <h5 class="text-muted">Review Jawaban Tidak Tersedia</h5>
                <p class="text-muted mb-0">Admin tidak mengaktifkan fitur review jawaban untuk quiz ini.</p>
            </div>
        </div>
        <% } %>
    </div>

    <!-- Footer -->
    <footer class="bg-light py-3 mt-auto">
        <div class="container text-center">
            <span class="text-muted">&copy; 2026 Exatuy. All rights reserved.</span>
        </div>
    </footer>

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.2/dist/js/bootstrap.bundle.min.js"></script>

    <!-- Modal Pembahasan Kakak Tutor AI (FR-005 #1) -->
    <div class="modal fade" id="studentAiExplainModal" tabindex="-1" aria-hidden="true">
        <div class="modal-dialog modal-lg modal-dialog-scrollable modal-dialog-centered">
            <div class="modal-content">
                <div class="modal-header bg-primary text-white">
                    <h5 class="modal-title text-white"><i class="bi bi-stars me-2"></i>Pembahasan Kakak Tutor AI</h5>
                    <button type="button" class="btn-close btn-close-white" data-bs-dismiss="modal" aria-label="Tutup"></button>
                </div>
                <div class="modal-body">
                    <p class="small text-muted mb-2 text-break" id="studentAiQuestion"></p>
                    <div id="studentAiBody" class="text-break"></div>
                </div>
                <div class="modal-footer">
                    <span class="small text-muted me-auto" id="studentAiMeta"></span>
                    <button type="button" class="btn btn-secondary" data-bs-dismiss="modal">Tutup</button>
                </div>
            </div>
        </div>
    </div>

    <script>
        (function () {
            var modalEl = document.getElementById('studentAiExplainModal');
            if (!modalEl) return;
            var modal = new bootstrap.Modal(modalEl);
            var qEl = document.getElementById('studentAiQuestion');
            var bodyEl = document.getElementById('studentAiBody');
            var metaEl = document.getElementById('studentAiMeta');
            var csrfToken = '<%= resultCsrfToken %>';
            var gradeLevel = '<%= attrEsc(studentGradeLevel) %>';

            document.querySelectorAll('.btn-student-ai-explain').forEach(function (btn) {
                btn.addEventListener('click', async function () {
                    var question = btn.dataset.question || '';
                    qEl.textContent = question;
                    bodyEl.textContent = 'Meminta pembahasan ramah anak dari Kakak Tutor AI...';
                    metaEl.textContent = '';
                    modal.show();

                    var params = new URLSearchParams();
                    params.append('action', 'explain');
                    params.append('question', question);
                    [btn.dataset.optA, btn.dataset.optB, btn.dataset.optC, btn.dataset.optD].forEach(function (opt) {
                        if (opt) params.append('options', opt);
                    });
                    if (btn.dataset.student) params.append('studentAnswer', btn.dataset.student);
                    if (btn.dataset.correct) params.append('correctAnswer', btn.dataset.correct);
                    if (btn.dataset.subject) params.append('subject', btn.dataset.subject);
                    if (gradeLevel) params.append('gradeLevel', gradeLevel);
                    params.append('csrfToken', csrfToken);

                    try {
                        var res = await fetch('../AiServlet', {
                            method: 'POST',
                            headers: {
                                'Content-Type': 'application/x-www-form-urlencoded',
                                'X-CSRF-Token': csrfToken
                            },
                            body: params.toString()
                        });
                        var data = await res.json();
                        bodyEl.innerHTML = '';
                        var p = document.createElement('p');
                        p.textContent = data.explanation || data.reply || 'Pembahasan belum tersedia.';
                        bodyEl.appendChild(p);

                        if (Array.isArray(data.steps) && data.steps.length) {
                            var ol = document.createElement('ol');
                            data.steps.forEach(function (s) {
                                var li = document.createElement('li');
                                li.textContent = s;
                                ol.appendChild(li);
                            });
                            bodyEl.appendChild(ol);
                        }
                        if (Array.isArray(data.sources) && data.sources.length) {
                            var h = document.createElement('div');
                            h.className = 'fw-semibold mt-3 small';
                            h.textContent = 'Sumber materi:';
                            bodyEl.appendChild(h);
                            var ul = document.createElement('ul');
                            ul.className = 'small text-muted mb-0';
                            data.sources.forEach(function (src) {
                                var li = document.createElement('li');
                                li.textContent = src.title || src.doc_id || 'materi';
                                ul.appendChild(li);
                            });
                            bodyEl.appendChild(ul);
                        }
                        metaEl.textContent = 'Sumber: ' + (data.provider || (data.fallback ? 'fallback' : 'ai'));
                    } catch (err) {
                        bodyEl.textContent = 'Gagal menghubungi layanan AI. Silakan coba lagi.';
                    }
                });
            });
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
                <div class="modal-footer border-0 bg-light">
                    <button type="button" class="btn btn-outline-secondary px-4" data-bs-dismiss="modal">
                        <i class="bi bi-x-lg me-1"></i>Tutup
                    </button>
                    <a href="<%= ValidationUtil.sanitizeHtml(gdriveLink) %>" target="_blank" rel="noopener noreferrer" class="btn btn-danger px-4">
                        <i class="bi bi-box-arrow-up-right me-1"></i>Buka Google Drive
                    </a>
                </div>
            </div>
        </div>
    </div>
    <% } %>
</body>
</html>


