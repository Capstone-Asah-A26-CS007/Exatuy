
<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.examora.model.User" %>
<%@ page import="com.examora.model.Testimonial" %>
<%@ page import="com.examora.util.ValidationUtil" %>
<%@ page import="java.util.List" %>

<%
    User currentUser = (User) session.getAttribute("user");

    if (currentUser == null || !currentUser.isAdmin()) {
        response.sendRedirect("../LoginServlet");
        return;
    }

    List<Testimonial> testimonials =
        (List<Testimonial>) request.getAttribute("testimonials");

    String csrfToken = (String) session.getAttribute("csrfToken");

    String success = (String) session.getAttribute("flashSuccess");
    if (success != null) {
        session.removeAttribute("flashSuccess");
    }

    String error = (String) session.getAttribute("flashTestimonialError");
    if (error != null) {
        session.removeAttribute("flashTestimonialError");
    }
%>

<!DOCTYPE html>
<html lang="id">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>Kelola Testimonial - Exatuy</title>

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
            <h1 class="h3 mb-0">Kelola Testimonial</h1>
            <nav aria-label="breadcrumb">
                <ol class="breadcrumb mb-0">
                    <li class="breadcrumb-item">
                        <a href="../AdminServlet?action=dashboard">Dashboard</a>
                    </li>
                    <li class="breadcrumb-item active">Testimonial</li>
                </ol>
            </nav>
        </div>

        <% if (success != null) { %>
        <div class="alert alert-success alert-dismissible fade show">
            <i class="bi bi-check-circle me-2"></i>
            <%= ValidationUtil.sanitizeHtml(success) %>
            <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
        </div>
        <% } %>

        <% if (error != null) { %>
        <div class="alert alert-danger alert-dismissible fade show">
            <i class="bi bi-exclamation-triangle me-2"></i>
            <%= ValidationUtil.sanitizeHtml(error) %>
            <button type="button" class="btn-close" data-bs-dismiss="alert"></button>
        </div>
        <% } %>

        <div class="card shadow-sm">
            <div class="card-header bg-white d-flex justify-content-between align-items-center">
                <h5 class="mb-0">
                    <i class="bi bi-chat-square-text me-2"></i>Daftar Ulasan Siswa
                </h5>
                <span class="badge bg-primary">
                    <%= testimonials != null ? testimonials.size() : 0 %> Ulasan
                </span>
            </div>

            <div class="card-body">
                <% if (testimonials != null && !testimonials.isEmpty()) { %>
                <div class="table-responsive">
                    <table class="table table-hover align-middle">
                        <thead>
                            <tr>
                                <th>#</th>
                                <th>Pengirim</th>
                                <th>Rating</th>
                                <th>Ulasan</th>
                                <th>Tanggal</th>
                                <th>Status</th>
                                <th>Aksi</th>
                            </tr>
                        </thead>
                        <tbody>
                            <% int no = 1; for (Testimonial testimonial : testimonials) { %>
                            <tr>
                                <td><%= no++ %></td>

                                <td>
                                    <strong>
                                        <%= ValidationUtil.sanitizeHtml(testimonial.getUserName()) %>
                                    </strong>
                                </td>

                                <td>
                                    <span class="text-warning">
                                        <% for (int i = 0; i < testimonial.getRating(); i++) { %>★<% } %>
                                    </span>
                                    <small class="text-muted">
                                        (<%= testimonial.getRating() %>/5)
                                    </small>
                                </td>

                                <td style="min-width: 250px; max-width: 400px; white-space: normal;">
                                    <%= ValidationUtil.sanitizeHtml(testimonial.getContent()) %>
                                </td>

                                <td>
                                    <%= testimonial.getCreatedAt() != null
                                        ? testimonial.getCreatedAt().toString()
                                        : "-" %>
                                </td>

                                <td>
                                    <% if ("pending".equals(testimonial.getStatus())) { %>
                                        <span class="badge bg-warning text-dark">Pending</span>
                                    <% } else if ("published".equals(testimonial.getStatus())) { %>
                                        <span class="badge bg-success">Published</span>
                                    <% } else { %>
                                        <span class="badge bg-danger">Rejected</span>
                                    <% } %>
                                </td>

                                <td>
                                    <% if (!"published".equals(testimonial.getStatus())) { %>
                                    <form method="post"
                                          action="<%= request.getContextPath() %>/TestimonialServlet"
                                          class="d-inline">

                                        <input type="hidden" name="csrfToken" value="<%= csrfToken %>">
                                        <input type="hidden" name="action" value="moderate">
                                        <input type="hidden" name="id" value="<%= testimonial.getId() %>">
                                        <input type="hidden" name="status" value="published">

                                        <button type="submit" class="btn btn-sm btn-success mb-1">
                                            <i class="bi bi-check-circle me-1"></i>Publish
                                        </button>
                                    </form>
                                    <% } %>

                                    <% if (!"rejected".equals(testimonial.getStatus())) { %>
                                    <form method="post"
                                          action="<%= request.getContextPath() %>/TestimonialServlet"
                                          class="d-inline">

                                        <input type="hidden" name="csrfToken" value="<%= csrfToken %>">
                                        <input type="hidden" name="action" value="moderate">
                                        <input type="hidden" name="id" value="<%= testimonial.getId() %>">
                                        <input type="hidden" name="status" value="rejected">

                                        <button type="submit" class="btn btn-sm btn-outline-danger mb-1">
                                            <i class="bi bi-x-circle me-1"></i>Reject
                                        </button>
                                    </form>
                                    <% } %>
                                </td>
                            </tr>
                            <% } %>
                        </tbody>
                    </table>
                </div>

                <% } else { %>
                <div class="text-center py-5">
                    <i class="bi bi-chat-square-text display-1 text-muted mb-3 d-block"></i>
                    <h4 class="text-muted">Belum Ada Testimonial</h4>
                    <p class="text-muted mb-0">
                        Ulasan siswa akan muncul di sini setelah dikirim.
                    </p>
                </div>
                <% } %>
            </div>
        </div>
    </div> <!-- End main-content -->

    <script src="https://cdn.jsdelivr.net/npm/bootstrap@5.3.2/dist/js/bootstrap.bundle.min.js"></script>
</body>
</html>