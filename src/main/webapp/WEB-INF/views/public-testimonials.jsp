<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ page import="com.examora.model.Testimonial" %>
<%@ page import="com.examora.util.ValidationUtil" %>
<%@ page import="java.util.List" %>

<%
    List<Testimonial> publishedTestimonials =
        (List<Testimonial>) request.getAttribute("publishedTestimonials");
%>

<%-- Bagian "Kata Mereka" hanya dirender bila sudah ada ulasan yang dipublikasikan.
     Selama belum ada, bagian ini tidak ditampilkan sama sekali agar tidak
     bertentangan dengan statistik/klaim di sekitarnya. --%>
<% if (publishedTestimonials != null && !publishedTestimonials.isEmpty()) { %>

<!-- Testimonials Section -->
<section class="testimonials" id="testimonials">
    <div class="container">

        <div class="section-header reveal">
            <div class="section-label">
                <i class="bi bi-chat-square-heart"></i>
                Kata Mereka
            </div>

            <h2 class="section-title">
                Pengalaman Pengguna Exatuy
            </h2>

            <p class="section-subtitle">
                Simak pengalaman siswa yang telah menggunakan platform Exatuy.
            </p>
        </div>

        <div class="row g-4 justify-content-center">

            <% for (Testimonial testimonial : publishedTestimonials) { %>

            <div class="col-lg-4 col-md-6 reveal">
                <div class="testimonial-card h-100">

                    <div class="testimonial-rating mb-3">
                        <% for (int i = 0; i < testimonial.getRating(); i++) { %>
                            <i class="bi bi-star-fill"></i>
                        <% } %>
                    </div>

                    <p class="testimonial-content">
                        "<%= ValidationUtil.sanitizeHtml(testimonial.getContent()) %>"
                    </p>

                    <div class="testimonial-author">
                        <div class="testimonial-avatar">
                            <i class="bi bi-person-fill"></i>
                        </div>

                        <div>
                            <h6 class="mb-0">
                                <%= ValidationUtil.sanitizeHtml(testimonial.getUserName()) %>
                            </h6>
                            <small>Pengguna Exatuy</small>
                        </div>
                    </div>

                </div>
            </div>

            <% } %>

        </div>

    </div>
</section>
<!-- End Testimonials Section -->

<% } %>
