<%@ page contentType="text/html;charset=UTF-8" language="java" isErrorPage="true" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>403 - Akses Ditolak</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.2/dist/css/bootstrap.min.css" rel="stylesheet">
    <link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.1/font/bootstrap-icons.css" rel="stylesheet">
    <link rel="icon" type="image/svg+xml" href="<%= request.getContextPath() %>/assets/img/favicon.svg?v=5">
    <link href="<%= request.getContextPath() %>/assets/css/style.css" rel="stylesheet">
    <style>
        body { background: linear-gradient(135deg, #c43b3b 0%, #962828 100%); min-height: 100vh; display: flex; align-items: center; justify-content: center; }
        .error-card { max-width: 500px; text-align: center; padding: 3rem; border-radius: 1rem; }
    </style>
<link href="<%= request.getContextPath() %>/assets/css/handdrawn.css" rel="stylesheet">
</head>
<body>
    <div class="card error-card shadow-lg">
        <i class="bi bi-shield-x text-danger" style="font-size: 5rem;"></i>
        <h1 class="display-4 mt-3">403</h1>
        <h4>Akses Ditolak</h4>
        <p class="text-muted">Anda tidak memiliki izin untuk mengakses halaman ini.</p>
        <a href="<%= request.getContextPath() %>/index.jsp" class="btn btn-primary mt-3">
            <i class="bi bi-house me-2"></i>Kembali ke Beranda
        </a>
    </div>
</body>
</html>
