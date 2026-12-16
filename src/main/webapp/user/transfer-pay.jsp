<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.examora.model.PaymentSetting" %>
<%@ page import="com.examora.util.ValidationUtil" %>
<%
    PaymentSetting bank = (PaymentSetting) request.getAttribute("bank");
    Object[] order = (Object[]) request.getAttribute("order");
    String orderId = (String) request.getAttribute("orderId");
    Boolean owned = (Boolean) request.getAttribute("owned");
    Boolean proofUploaded = (Boolean) request.getAttribute("proofUploaded");
    String error = (String) session.getAttribute("flashError");
    String success = (String) session.getAttribute("flashSuccess");
    if (error != null) session.removeAttribute("flashError");
    if (success != null) session.removeAttribute("flashSuccess");
%>
<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Pembayaran Transfer - Exatuy</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.2/dist/css/bootstrap.min.css" rel="stylesheet">
    <link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.1/font/bootstrap-icons.css" rel="stylesheet">
    <link href="../assets/css/style.css" rel="stylesheet">
    <link href="../assets/css/handdrawn.css" rel="stylesheet">
    <link rel="icon" type="image/svg+xml" href="../assets/img/favicon.svg?v=5">
</head>
<body class="bg-light">
    <%@ include file="navbar.jspf" %>

    <div class="container py-4" style="max-width: 620px;">
        <% if (error != null) { %>
        <div class="alert alert-danger"><i class="bi bi-exclamation-triangle me-2"></i><%= ValidationUtil.sanitizeHtml(error) %></div>
        <% } %>
        <% if (success != null) { %>
        <div class="alert alert-success"><i class="bi bi-check-circle me-2"></i><%= ValidationUtil.sanitizeHtml(success) %></div>
        <% } %>

        <div class="card border-0 shadow-sm mb-3">
            <div class="card-header bg-white border-0 pb-0">
                <h1 class="h4 mb-1"><i class="bi bi-receipt me-2"></i>Pembayaran Transfer</h1>
                <p class="text-muted small mb-0">Transfer ke rekening di bawah, lalu unggah bukti transfer.</p>
            </div>
            <div class="card-body">
                <h6 class="fw-bold mb-3">Rekening Tujuan</h6>
                <% if (bank != null && bank.hasBankAccount()) { %>
                <div class="d-flex justify-content-between py-1"><span class="text-muted">Bank</span><strong><%= ValidationUtil.sanitizeHtml(bank.getBankAccountName()) %></strong></div>
                <div class="d-flex justify-content-between py-1"><span class="text-muted">Nomor Rekening</span><strong><%= ValidationUtil.sanitizeHtml(bank.getBankAccountNumber()) %></strong></div>
                <div class="d-flex justify-content-between py-1"><span class="text-muted">Atas Nama</span><strong><%= ValidationUtil.sanitizeHtml(bank.getBankAccountHolder()) %></strong></div>
                <% } else { %>
                <div class="alert alert-warning mb-0">Rekening tujuan belum diatur pengajar.</div>
                <% } %>
            </div>
        </div>

        <% if (order != null) { %>
        <div class="card border-0 shadow-sm mb-3">
            <div class="card-body">
                <h6 class="fw-bold mb-3">Detail Pesanan</h6>
                <div class="d-flex justify-content-between py-1"><span class="text-muted">No. Pesanan</span><strong><%= ValidationUtil.sanitizeHtml(String.valueOf(order[0])) %></strong></div>
                <div class="d-flex justify-content-between py-1"><span class="text-muted">Nominal</span><strong>Rp <%= String.format("%,.0f", order[2]) %></strong></div>
                <div class="d-flex justify-content-between py-1"><span class="text-muted">Status</span><strong><%= ValidationUtil.sanitizeHtml(String.valueOf(order[5])) %></strong></div>
            </div>
        </div>
        <% } %>

        <% if (Boolean.TRUE.equals(proofUploaded)) { %>
        <div class="alert alert-info"><i class="bi bi-hourglass-split me-2"></i>Bukti sudah diunggah. Menunggu konfirmasi pengajar.</div>
        <% } else if (Boolean.TRUE.equals(owned) && order != null && "pending".equals(String.valueOf(order[5]))) { %>
        <div class="card border-0 shadow-sm">
            <div class="card-body">
                <h6 class="fw-bold mb-3">Unggah Bukti Transfer</h6>
                <form action="../TransferPaymentServlet" method="post" enctype="multipart/form-data">
                    <input type="hidden" name="csrfToken" value="<%= session.getAttribute("csrfToken") %>">
                    <input type="hidden" name="action" value="upload">
                    <input type="hidden" name="orderId" value="<%= ValidationUtil.sanitizeHtml(String.valueOf(order[0])) %>">
                    <input type="file" class="form-control mb-3" name="proof" accept="image/*" required>
                    <div class="form-text mb-3">Gambar maksimal 2MB (PNG/JPG).</div>
                    <button type="submit" class="btn btn-primary w-100"><i class="bi bi-cloud-upload me-2"></i>Unggah Bukti</button>
                </form>
            </div>
        </div>
        <% } %>

        <a href="../PaymentSettingsServlet?action=checkout" class="btn btn-outline-secondary mt-3"><i class="bi bi-arrow-left me-2"></i>Kembali</a>
    </div>
</body>
</html>