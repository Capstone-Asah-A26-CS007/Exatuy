<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.examora.util.ValidationUtil" %>
<%
    String error = (String) request.getAttribute("error");
    String token = (String) request.getAttribute("token");
%>
<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>PIN Baru - Exatuy</title>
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
                        <h1><i class="bi bi-shield-lock-fill me-2"></i>PIN Baru</h1>
                        <p class="mb-0 opacity-75">Buat PIN 6 digit untuk akunmu</p>
                    </div>
                    <div class="auth-body">
                        <% if (error != null) { %>
                        <div class="alert alert-danger"><i class="bi bi-exclamation-triangle me-2"></i><%= ValidationUtil.sanitizeHtml(error) %></div>
                        <% } %>

                        <form action="<%= request.getContextPath() %>/ForgotPinServlet" method="post">
                            <input type="hidden" name="action" value="reset">
                            <input type="hidden" name="token" value="<%= token != null ? ValidationUtil.sanitizeHtml(token) : "" %>">
                            <div class="mb-3">
                                <label for="pin" class="form-label">PIN baru (6 digit)</label>
                                <input type="password" inputmode="numeric" pattern="\d{6}" maxlength="6"
                                       class="form-control" id="pin" name="pin" required placeholder="••••••">
                            </div>
                            <div class="mb-3">
                                <label for="pin2" class="form-label">Ulangi PIN baru</label>
                                <input type="password" inputmode="numeric" pattern="\d{6}" maxlength="6"
                                       class="form-control" id="pin2" name="pin2" required placeholder="••••••">
                            </div>
                            <button type="submit" class="btn btn-brand btn-primary w-100">
                                <i class="bi bi-check2-circle me-2"></i>Simpan PIN Baru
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
