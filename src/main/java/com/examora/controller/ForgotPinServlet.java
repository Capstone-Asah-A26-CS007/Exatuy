package com.examora.controller;

import com.examora.dao.PinResetDAO;
import com.examora.dao.UserDAO;
import com.examora.model.User;
import com.examora.service.EmailService;
import com.examora.util.PasswordUtil;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * ForgotPinServlet — reset PIN siswa self-service (item A1).
 *
 * <ul>
 *   <li>{@code GET} — form minta tautan reset (email).</li>
 *   <li>{@code GET ?token=...} — form isi PIN baru.</li>
 *   <li>{@code POST action=request} — buat token &amp; kirim tautan via email.</li>
 *   <li>{@code POST action=reset} — set PIN baru dengan token valid.</li>
 * </ul>
 *
 * <p>Token mentah hanya dikirim via email; DB menyimpan hash SHA-256. Respons
 * permintaan selalu generik untuk mencegah enumerasi email terdaftar.</p>
 */
@WebServlet("/ForgotPinServlet")
public class ForgotPinServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(ForgotPinServlet.class.getName());
    private static final int EXPIRY_MINUTES = 30;
    private static final String GENERIC_MESSAGE =
            "Jika email terdaftar sebagai siswa, tautan reset PIN sudah dikirim. Cek kotak masuk "
            + "(termasuk folder spam). Tautan berlaku " + EXPIRY_MINUTES + " menit.";

    private final UserDAO userDAO = new UserDAO();
    private final PinResetDAO pinResetDAO = new PinResetDAO();
    private final EmailService emailService = new EmailService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String token = request.getParameter("token");
        if (token != null && !token.isBlank()) {
            String hash = PinResetDAO.sha256Hex(token.trim());
            try {
                Integer userId = pinResetDAO.findValidUserId(hash);
                if (userId == null) {
                    request.setAttribute("error", "Tautan reset tidak valid atau sudah kedaluwarsa.");
                    request.getRequestDispatcher("/common/forgot-pin.jsp").forward(request, response);
                    return;
                }
                request.setAttribute("token", token.trim());
                request.getRequestDispatcher("/common/reset-pin.jsp").forward(request, response);
                return;
            } catch (SQLException e) {
                LOGGER.log(Level.WARNING, "Gagal memvalidasi token reset PIN", e);
                request.setAttribute("error", "Terjadi kesalahan. Coba lagi nanti.");
                request.getRequestDispatcher("/common/forgot-pin.jsp").forward(request, response);
                return;
            }
        }
        request.getRequestDispatcher("/common/forgot-pin.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        String action = request.getParameter("action");
        if ("reset".equals(action)) {
            handleReset(request, response);
        } else {
            handleRequest(request, response);
        }
    }

    /** Kirim tautan reset (selalu respons generik). */
    private void handleRequest(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String email = request.getParameter("email");
        email = email == null ? "" : email.trim().toLowerCase();

        request.setAttribute("message", GENERIC_MESSAGE);
        request.setAttribute("email", email);

        if (email.isEmpty()) {
            request.getRequestDispatcher("/common/forgot-pin.jsp").forward(request, response);
            return;
        }

        try {
            User user = userDAO.findByEmail(email);
            if (user != null && user.isPeserta()) {
                String rawToken = PasswordUtil.generateToken();
                pinResetDAO.invalidateOpenTokens(user.getId());
                pinResetDAO.createToken(user.getId(),
                        PinResetDAO.sha256Hex(rawToken),
                        LocalDateTime.now().plusMinutes(EXPIRY_MINUTES));

                String link = baseUrl(request) + "/ForgotPinServlet?token="
                        + URLEncoder.encode(rawToken, StandardCharsets.UTF_8);

                boolean sent = false;
                try {
                    sent = emailService.sendEmail(user.getEmail(),
                            "Reset PIN Exatuy",
                            "Halo " + nz(user.getName()) + ",\n\n"
                            + "Kami menerima permintaan reset PIN akun Exatuy Anda.\n"
                            + "Buka tautan berikut untuk membuat PIN baru (berlaku "
                            + EXPIRY_MINUTES + " menit):\n\n" + link + "\n\n"
                            + "Abaikan email ini bila Anda tidak meminta reset PIN.");
                } catch (Exception e) {
                    LOGGER.log(Level.WARNING, "Gagal mengirim email reset PIN", e);
                }

                LOGGER.info("Tautan reset PIN untuk " + user.getEmail() + ": " + link);

                // Mode demo: bila email belum dikonfigurasi (atau EXATUY_PIN_RESET_DEMO=true),
                // tunjukkan tautan agar alur bisa didemokan tanpa SMTP.
                boolean demo = !emailService.isConfigured()
                        || "true".equalsIgnoreCase(System.getenv("EXATUY_PIN_RESET_DEMO"));
                if (demo && !sent) {
                    request.setAttribute("demoLink", link);
                }
            }
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Gagal membuat token reset PIN", e);
            // Tetap tampilkan pesan generik (jangan bocorkan detail internal).
        }

        request.getRequestDispatcher("/common/forgot-pin.jsp").forward(request, response);
    }

    /** Set PIN baru memakai token yang valid. */
    private void handleReset(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String token = request.getParameter("token");
        String pin = request.getParameter("pin");
        String pin2 = request.getParameter("pin2");

        if (token == null || token.isBlank()) {
            request.setAttribute("error", "Tautan tidak valid.");
            request.getRequestDispatcher("/common/forgot-pin.jsp").forward(request, response);
            return;
        }
        request.setAttribute("token", token.trim());

        Integer userId;
        try {
            userId = pinResetDAO.findValidUserId(PinResetDAO.sha256Hex(token.trim()));
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Gagal memvalidasi token reset PIN", e);
            request.setAttribute("error", "Terjadi kesalahan. Coba lagi nanti.");
            request.getRequestDispatcher("/common/reset-pin.jsp").forward(request, response);
            return;
        }

        if (userId == null) {
            request.setAttribute("error", "Tautan reset tidak valid atau sudah kedaluwarsa.");
            request.getRequestDispatcher("/common/forgot-pin.jsp").forward(request, response);
            return;
        }
        if (pin == null || !pin.trim().matches("\\d{6}")) {
            request.setAttribute("error", "PIN baru harus 6 digit angka.");
            request.getRequestDispatcher("/common/reset-pin.jsp").forward(request, response);
            return;
        }
        if (!pin.trim().equals(pin2 == null ? null : pin2.trim())) {
            request.setAttribute("error", "Konfirmasi PIN tidak cocok.");
            request.getRequestDispatcher("/common/reset-pin.jsp").forward(request, response);
            return;
        }

        try {
            userDAO.updatePinHash(userId, PasswordUtil.hashPassword(pin.trim()));
            pinResetDAO.markUsed(PinResetDAO.sha256Hex(token.trim()));
            response.sendRedirect(request.getContextPath() + "/login?pinReset=1");
        } catch (SQLException e) {
            LOGGER.log(Level.WARNING, "Gagal menyimpan PIN baru", e);
            request.setAttribute("error", "Gagal menyimpan PIN baru. Coba lagi nanti.");
            request.getRequestDispatcher("/common/reset-pin.jsp").forward(request, response);
        }
    }

    private static String baseUrl(HttpServletRequest request) {
        String scheme = request.getScheme();
        String host = request.getServerName();
        int port = request.getServerPort();
        String portPart = (port == 80 || port == 443) ? "" : (":" + port);
        return scheme + "://" + host + portPart + request.getContextPath();
    }

    private static String nz(String s) {
        return s == null || s.isBlank() ? "Siswa" : s;
    }
}
