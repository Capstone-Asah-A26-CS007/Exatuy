
package com.examora.controller;

import com.examora.dao.TestimonialDAO;
import com.examora.model.Testimonial;
import com.examora.model.User;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.SQLException;

@WebServlet("/TestimonialServlet")
public class TestimonialServlet extends HttpServlet {

    private final TestimonialDAO testimonialDAO = new TestimonialDAO();

    @Override
    protected void doGet(HttpServletRequest request,
                         HttpServletResponse response)
            throws ServletException, IOException {

        HttpSession session = request.getSession(false);
        User user = session != null
                ? (User) session.getAttribute("user")
                : null;

        if (user == null) {
            response.sendRedirect(
                    request.getContextPath() + "/LoginServlet");
            return;
        }

        // Hanya admin yang boleh melihat daftar moderasi
        if (!user.isAdmin()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        try {
            request.setAttribute(
                    "testimonials",
                    testimonialDAO.findAll()
            );

            request.getRequestDispatcher(
                    "/admin/testimonials.jsp"
            ).forward(request, response);

        } catch (SQLException e) {
            getServletContext().log(
                    "Gagal mengambil daftar testimonial", e);

            response.sendError(
                    HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request,
                          HttpServletResponse response)
            throws ServletException, IOException {

        request.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);
        User user = session != null
                ? (User) session.getAttribute("user")
                : null;

        if (user == null) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
            return;
        }

        String action = request.getParameter("action");

        if ("submit".equals(action)) {
            submitTestimonial(request, response, user);
            return;
        }

        if ("moderate".equals(action)) {
            if (!user.isAdmin()) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }

            moderateTestimonial(request, response, user);
            return;
        }

        response.sendError(HttpServletResponse.SC_BAD_REQUEST);
    }

    private void submitTestimonial(HttpServletRequest request,
                                   HttpServletResponse response,
                                   User user)
            throws IOException {

        String dashboardURL =
                request.getContextPath() + "/ExamServlet?action=list";

        // Hanya siswa/peserta yang boleh mengirim ulasan
        if (!user.isPeserta()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        String ratingParam = request.getParameter("rating");
        String content = request.getParameter("content");

        // Validasi rating
        int rating;

        try {
            rating = Integer.parseInt(ratingParam);

            if (rating < 1 || rating > 5) {
                throw new NumberFormatException();
            }

        } catch (NumberFormatException | NullPointerException e) {
            request.getSession().setAttribute(
                    "flashTestimonialError",
                    "Rating harus dipilih antara 1 sampai 5."
            );

            response.sendRedirect(dashboardURL);
            return;
        }

        // Validasi isi ulasan
        if (content == null || content.trim().isEmpty()) {
            request.getSession().setAttribute(
                    "flashTestimonialError",
                    "Ulasan tidak boleh kosong."
            );

            response.sendRedirect(dashboardURL);
            return;
        }

        content = content.trim();

        if (content.length() > 1000) {
            request.getSession().setAttribute(
                    "flashTestimonialError",
                    "Ulasan maksimal 1000 karakter."
            );

            response.sendRedirect(dashboardURL);
            return;
        }

        // Guard anti-spam: maksimal 1 ulasan per 24 jam untuk tiap siswa.
        try {
            if (testimonialDAO.countRecentByUser(user.getId(), 24) >= 1) {
                request.getSession().setAttribute(
                        "flashTestimonialError",
                        "Kamu sudah mengirim ulasan hari ini. Coba lagi besok ya."
                );
                response.sendRedirect(dashboardURL);
                return;
            }
        } catch (SQLException e) {
            getServletContext().log("Gagal memeriksa kuota ulasan", e);
        }

        Testimonial testimonial = new Testimonial();
        testimonial.setUserId(user.getId());
        testimonial.setRating(rating);
        testimonial.setContent(content);

        try {
            testimonialDAO.create(testimonial);

            request.getSession().setAttribute(
                    "flashSuccess",
                    "Terima kasih! Ulasan berhasil dikirim dan menunggu moderasi admin."
            );

        } catch (SQLException e) {
            getServletContext().log(
                    "Gagal menyimpan testimonial", e);

            request.getSession().setAttribute(
                    "flashTestimonialError",
                    "Ulasan gagal disimpan. Silakan coba kembali."
            );
        }

        response.sendRedirect(dashboardURL);
    }

    private void moderateTestimonial(HttpServletRequest request,
                                     HttpServletResponse response,
                                     User admin)
            throws IOException {

        String adminURL =
                request.getContextPath() + "/TestimonialServlet";

        String idParam = request.getParameter("id");
        String status = request.getParameter("status");

        int id;

        try {
            id = Integer.parseInt(idParam);

            if (id <= 0) {
                throw new NumberFormatException();
            }

        } catch (NumberFormatException | NullPointerException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        if (!"published".equals(status) &&
                !"rejected".equals(status)) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        try {
            boolean updated = testimonialDAO.moderate(
                    id,
                    status,
                    admin.getId()
            );

            if (updated) {
                request.getSession().setAttribute(
                        "flashSuccess",
                        "Status ulasan berhasil diperbarui."
                );
            } else {
                request.getSession().setAttribute(
                        "flashTestimonialError",
                        "Ulasan tidak ditemukan."
                );
            }

        } catch (SQLException e) {
            getServletContext().log(
                    "Gagal memoderasi testimonial", e);

            request.getSession().setAttribute(
                    "flashTestimonialError",
                    "Gagal memperbarui status ulasan."
            );
        }

        response.sendRedirect(adminURL);
    }
}
