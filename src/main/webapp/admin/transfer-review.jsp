<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.examora.model.CashInTransaction" %>
<%@ page import="com.examora.model.User" %>
<%@ page import="com.examora.util.ValidationUtil" %>
<%@ page import="java.util.List" %>
<%
    User currentUser = (User) session.getAttribute("user");
    if (currentUser == null || !(currentUser.isAdmin() || "owner".equals(currentUser.getRole()) || "pengajar".equals(currentUser.getRole()))) {
        response.sendRedirect("../LoginServlet");
        return;
    }
    List<CashInTransaction> transfers = (List<CashInTransaction>) request.getAttribute("transfers");
    String success = (String) session.getAttribute("flashSuccess");
    String error = (String) session.getAttribute("flashError");
    if (success != null) session.removeAttribute("flashSuccess");
    if (error != null) session.removeAttribute("flashError");
%>
<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Konfirmasi Transfer - Exatuy</title>
    <link href="https://cdn.jsdelivr.net/npm/bootstrap@5.3.2/dist/css/bootstrap.min.css" rel="stylesheet">
    <link href="https://cdn.jsdelivr.net/npm/bootstrap-icons@1.11.1/font/bootstrap-icons.css" rel="stylesheet">
    <link href="../assets/css/style.css" rel="stylesheet">
    <link href="../assets/css/handdrawn.css" rel="stylesheet">
    <link rel="icon" type="image/svg+xml" href="../assets/img/favicon.svg?v=5">
</head>
<body>
    <%@ include file="sidebar.jsp" %>

    <div class="main-content">
        <div class="mb-4">
            <h1 class="h3 mb-0">Konfirmasi Transfer</h1>
            <nav aria-label="breadcrumb">
                <ol class="breadcrumb mb-0">
                    <li class="breadcrumb-item"><a href="../AdminServlet?action=dashboard">Dashboard</a></li>
                    <li class="breadcrumb-item"><a href="../PaymentSettingsServlet">Pembayaran Online</a></li>
                    <li class="breadcrumb-item active">Konfirmasi Transfer</li>
                </ol>
            </nav>
        </div>

        <% if (success != null) { %>
        <div class="alert alert-success"><i class="bi bi-check-circle me-2"></i><%= ValidationUtil.sanitizeHtml(success) %></div>
        <% } %>
        <% if (error != null) { %>
        <div class="alert alert-danger"><i class="bi bi-exclamation-triangle me-2"></i><%= ValidationUtil.sanitizeHtml(error) %></div>
        <% } %>

        <div class="card">
            <div class="card-body p-0">
                <% if (transfers == null || transfers.isEmpty()) { %>
                <div class="empty-state p-4">
                    <i class="bi bi-inbox"></i>
                    <h3>Tidak ada transfer menunggu</h3>
                    <p class="mb-0">Bukti transfer dari siswa akan muncul di sini.</p>
                </div>
                <% } else { %>
                <div class="table-responsive">
                    <table class="table table-hover align-middle mb-0">
                        <thead>
                            <tr>
                                <th>Siswa</th>
                                <th>No. Pesanan</th>
                                <th>Poin</th>
                                <th>Nominal</th>
                                <th>Bukti</th>
                                <th>Aksi</th>
                            </tr>
                        </thead>
                        <tbody>
                        <% for (CashInTransaction tx : transfers) { %>
                            <tr>
                                <td>
                                    <div class="fw-semibold"><%= ValidationUtil.sanitizeHtml(tx.getStudentName()) %></div>
                                    <div class="small text-muted"><%= ValidationUtil.sanitizeHtml(tx.getStudentEmail()) %></div>
                                </td>
                                <td><%= ValidationUtil.sanitizeHtml(tx.getOrderId()) %></td>
                                <td><%= tx.getPointsPurchased() %></td>
                                <td>Rp <%= String.format("%,.0f", tx.getAmount()) %></td>
                                <td>
                                    <a href="../TransferPaymentServlet?action=proof&orderId=<%= java.net.URLEncoder.encode(tx.getOrderId(), "UTF-8") %>" target="_blank" class="btn btn-sm btn-outline-primary">
                                        <i class="bi bi-image me-1"></i>Lihat
                                    </a>
                                </td>
                                <td>
                                    <div class="d-flex gap-2">
                                        <form action="../TransferPaymentServlet" method="post" class="m-0">
                                            <input type="hidden" name="csrfToken" value="<%= session.getAttribute("csrfToken") %>">
                                            <input type="hidden" name="action" value="approve">
                                            <input type="hidden" name="orderId" value="<%= ValidationUtil.sanitizeHtml(tx.getOrderId()) %>">
                                            <button type="submit" class="btn btn-sm btn-success"><i class="bi bi-check-lg"></i> Setujui</button>
                                        </form>
                                        <form action="../TransferPaymentServlet" method="post" class="m-0">
                                            <input type="hidden" name="csrfToken" value="<%= session.getAttribute("csrfToken") %>">
                                            <input type="hidden" name="action" value="reject">
                                            <input type="hidden" name="orderId" value="<%= ValidationUtil.sanitizeHtml(tx.getOrderId()) %>">
                                            <button type="submit" class="btn btn-sm btn-outline-danger"><i class="bi bi-x-lg"></i> Tolak</button>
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
</body>
</html>