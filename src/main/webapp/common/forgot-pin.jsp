<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.examora.util.ValidationUtil" %>
<%
    String message = (String) request.getAttribute("message");
    String error = (String) request.getAttribute("error");
    String email = (String) request.getAttribute("email");
    String demoLink = (String) request.getAttribute("demoLink");
%>
<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Lupa PIN - Exatuy</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.2/dist/css/bootstrap.min.css" rel="stylesheet">
    <link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.1/font/bootstrap-icons.css" rel="stylesheet">
    <link href="../assets/css/style.css" rel="stylesheet">
    <link rel="icon" type="image/svg+xml" href="../assets/img/favicon.svg?v=5">
    <link href="../assets/css/handdrawn.css" rel="stylesheet">
    <style>
        .auth-card { border: none; border-radius: 20px; overflow: hidden; }
        .auth-header { background: linear-gradient(135deg, #2c6ba8 0%, #256c85 100%); color: #fff; padding: 2rem; text-align: center; }
        .auth-body { padding: 2rem; }
        .btn-brand { background: linear-gradient(135deg, #2c6ba8 0%, #1f5488 100%); border: none; border-radius: 12px; padding: .75rem; font-weight: 700; }
    </style>
</head>
<body class="auth-page">
    <main id="main-content" class="container">
        <div class="row justify-content-center align-items-center min-vh-100">
            <div class="col-md-5">
                <div class="card shadow-lg auth-card">
                    <div class="auth-header">
                        <h1><i class="bi bi-key-fill me-2"></i>Lupa PIN</h1>
                        <p class="mb-0 opacity-75">Reset PIN akun siswa Exatuy</p>
                    </div>
                    <div class="auth-body">
                        <% if (error != null) { %>
                        <div class="alert alert-danger"><i class="bi bi-exclamation-triangle me-2"></i><%= ValidationUtil.sanitizeHtml(error) %></div>
                        <% } %>
                        <% if (message != null) { %>
                        <div class="alert alert-success"><i class="bi bi-check-circle me-2"></i><%= ValidationUtil.sanitizeHtml(message) %></div>
                        <% } %>
                        <% if (demoLink != null) { %>
                        <div class="alert alert-warning small">
                            <strong>Mode demo</strong> (email belum dikonfigurasi). Tautan reset:
                            <div class="mt-1"><a href="<%= ValidationUtil.sanitizeHtml(demoLink) %>"><%= ValidationUtil.sanitizeHtml(demoLink) %></a></div>
                        </div>
                        <% } %>

                        <p class="text-muted small">Masukkan email terdaftar. Kami akan mengirim tautan untuk membuat PIN baru.</p>
                        <form action="<%= request.getContextPath() %>/ForgotPinServlet" method="post">
                            <input type="hidden" name="action" value="request">
                            <div class="mb-3">
                                <label for="email" class="form-label">Email</label>
                                <div class="input-group">
                                    <span class="input-group-text"><i class="bi bi-envelope"></i></span>
                                    <input type="email" class="form-control" id="email" name="email"
                                           value="<%= email != null ? ValidationUtil.sanitizeHtml(email) : "" %>"
                                           required placeholder="Masukkan email">
                                </div>
                            </div>
                            <button type="submit" class="btn btn-brand btn-primary w-100">
                                <i class="bi bi-send me-2"></i>Kirim Tautan Reset
                            </button>
                        </form>

                        <div class="text-center mt-3">
                            <a href="<%= request.getContextPath() %>/LoginServlet" class="text-decoration-none fw-semibold"><i class="bi bi-arrow-left me-1"></i>Kembali ke Masuk</a>
                        </div>
                    </div>
                </div>
            </div>
        </div>
    </main>
    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.2/dist/js/bootstrap.bundle.min.js"></script>
</body>
</html>
