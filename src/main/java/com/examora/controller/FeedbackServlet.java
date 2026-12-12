package com.examora.controller;

import com.examora.dao.FeedbackDAO;
import com.examora.dao.SettingsDAO;
import com.examora.dao.SubmissionDAO;
import com.examora.model.Submission;
import com.examora.model.User;
import com.examora.service.FeedbackWindow;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;

@WebServlet("/FeedbackServlet")
public class FeedbackServlet extends HttpServlet {

    private final FeedbackDAO feedbackDAO = new FeedbackDAO();
    private final SubmissionDAO submissionDAO = new SubmissionDAO();
    private final SettingsDAO settingsDAO = new SettingsDAO();

    /**
     * Membaca konfigurasi tanggal pembukaan feedback.
     * Default: tanggal 25.
     */
    private int getFeedbackWindowStartDay() {
        String value = settingsDAO.getSetting(
                "feedback_window_start_day");

        try {
            return FeedbackWindow.normalizeStartDay(
                    Integer.parseInt(value));
        } catch (NumberFormatException | NullPointerException e) {
            return FeedbackWindow.DEFAULT_START_DAY;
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

        // Pastikan pengguna sudah login.
        if (user == null) {
            response.sendRedirect(
                    request.getContextPath() + "/LoginServlet");
            return;
        }

        // Hanya peserta yang boleh mengirim feedback.
        if (!user.isPeserta()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        String attemptIdParam = request.getParameter("attemptId");
        String ratingParam = request.getParameter("rating");
        String feedbackText = request.getParameter("feedbackText");

        int attemptId;
        int rating;

        // Validasi ID ujian.
        try {
            attemptId = Integer.parseInt(attemptIdParam);

            if (attemptId <= 0) {
                throw new NumberFormatException();
            }

        } catch (NumberFormatException | NullPointerException e) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            return;
        }

        String resultURL = request.getContextPath()
                + "/ExamServlet?action=result&submissionId=" + attemptId;

        // Validasi rating 1-5.
        try {
            rating = Integer.parseInt(ratingParam);

            if (rating < 1 || rating > 5) {
                throw new NumberFormatException();
            }

        } catch (NumberFormatException | NullPointerException e) {
            session.setAttribute(
                    "flashFeedbackError",
                    "Silakan pilih rating antara 1 sampai 5."
            );

            response.sendRedirect(resultURL);
            return;
        }

        // Validasi isi feedback.
        if (feedbackText == null || feedbackText.trim().isEmpty()) {
            session.setAttribute(
                    "flashFeedbackError",
                    "Ulasan tidak boleh kosong."
            );

            response.sendRedirect(resultURL);
            return;
        }

        feedbackText = feedbackText.trim();

        if (feedbackText.length() > 1000) {
            session.setAttribute(
                    "flashFeedbackError",
                    "Ulasan maksimal 1000 karakter."
            );

            response.sendRedirect(resultURL);
            return;
        }

        try {
            // Ambil data ujian berdasarkan ID.
            Submission submission = submissionDAO.findById(attemptId);

            if (submission == null) {
                response.sendError(HttpServletResponse.SC_NOT_FOUND);
                return;
            }

            // Pastikan ujian benar-benar milik peserta yang login.
            if (!submission.getUserId().equals(user.getId())) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }

            // Feedback hanya boleh dikirim setelah ujian selesai.
            if (!submission.isCompleted()) {
                session.setAttribute(
                        "flashFeedbackError",
                        "Feedback hanya dapat dikirim setelah ujian selesai."
                );

                response.sendRedirect(resultURL);
                return;
            }

            // Tentukan periode berdasarkan tanggal WIB.
            LocalDate today = FeedbackWindow.today();
            YearMonth currentPeriod = YearMonth.from(today);
            String periodMonth = currentPeriod.toString();

            // Ambil konfigurasi tanggal pembukaan.
            int configuredStartDay = getFeedbackWindowStartDay();

            int windowStartDay = FeedbackWindow.getWindowStartDay(
                    currentPeriod, configuredStartDay);

            int windowEndDay = FeedbackWindow.getWindowEndDay(
                    currentPeriod);

            // Backend menolak pengiriman di luar jendela feedback.
            if (!FeedbackWindow.isWithinWindow(
                    today, configuredStartDay)) {

                session.setAttribute(
                        "flashFeedbackError",
                        "Feedback hanya dibuka pada minggu terakhir bulan (tgl "
                                + windowStartDay + "-" + windowEndDay + ")."
                );

                response.sendRedirect(resultURL);
                return;
            }

            // Batasi satu feedback per siswa setiap bulan.
            if (feedbackDAO.hasFeedbackThisMonth(
                    user.getId(), periodMonth)) {

                session.setAttribute(
                        "flashFeedbackError",
                        "Feedback bulan ini sudah kamu kirim."
                );

                response.sendRedirect(resultURL);
                return;
            }

            // Pertahankan pemeriksaan feedback pada attempt yang sama.
            if (feedbackDAO.findByAttemptId(attemptId)) {
                session.setAttribute(
                        "flashFeedbackError",
                        "Kamu sudah mengirim feedback untuk ujian ini."
                );

                response.sendRedirect(resultURL);
                return;
            }

            // Simpan feedback beserta periode bulanan.
            boolean saved = feedbackDAO.createFeedback(
                    attemptId,
                    user.getId(),
                    rating,
                    feedbackText,
                    periodMonth
            );

            if (saved) {
                session.setAttribute(
                        "flashFeedbackSuccess",
                        "Terima kasih! Feedback kamu berhasil dikirim."
                );
            } else {
                session.setAttribute(
                        "flashFeedbackError",
                        "Feedback gagal disimpan. Silakan coba kembali."
                );
            }

        } catch (SQLException e) {

            getServletContext().log(
                    "Gagal menyimpan student feedback", e);

            // Periksa apakah constraint gagal karena feedback bulanan
            // atau attempt yang sama sudah tersimpan.
            if (e.getSQLState() != null
                    && e.getSQLState().startsWith("23")) {

                try {
                    LocalDate today = FeedbackWindow.today();
                    String periodMonth = YearMonth.from(today).toString();

                    if (feedbackDAO.hasFeedbackThisMonth(
                            user.getId(), periodMonth)) {

                        session.setAttribute(
                                "flashFeedbackError",
                                "Feedback bulan ini sudah kamu kirim."
                        );

                    } else if (feedbackDAO.findByAttemptId(attemptId)) {

                        session.setAttribute(
                                "flashFeedbackError",
                                "Kamu sudah mengirim feedback untuk ujian ini."
                        );

                    } else {
                        session.setAttribute(
                                "flashFeedbackError",
                                "Feedback gagal disimpan karena data tidak memenuhi ketentuan."
                        );
                    }

                } catch (SQLException checkException) {
                    getServletContext().log(
                            "Gagal memeriksa duplikasi feedback",
                            checkException);

                    session.setAttribute(
                            "flashFeedbackError",
                            "Terjadi kesalahan saat menyimpan feedback."
                    );
                }

            } else {
                session.setAttribute(
                        "flashFeedbackError",
                        "Terjadi kesalahan saat menyimpan feedback."
                );
            }
        }

        response.sendRedirect(resultURL);
    }
}
