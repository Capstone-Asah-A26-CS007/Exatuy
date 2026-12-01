package com.examora.controller;

import com.examora.dao.CashInTransactionDAO;
import com.examora.dao.PaymentSettingDAO;
import com.examora.model.CashInTransaction;
import com.examora.model.PaymentSetting;
import com.examora.model.User;
import com.examora.service.PaymentGatewayService;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

/**
 * TransferPaymentServlet — pembayaran manual via transfer bank.
 *
 * Aksi:
 * <ul>
 *   <li>GET {@code pay&orderId=...} — halaman instruksi + unggah bukti (siswa)</li>
 *   <li>GET {@code list} — antrean konfirmasi (admin/owner/pengajar)</li>
 *   <li>GET {@code proof&orderId=...} — tampilkan bukti (admin/owner)</li>
 *   <li>POST {@code upload} — siswa mengunggah bukti transfer</li>
 *   <li>POST {@code approve} / {@code reject} — admin menyetujui/menolak</li>
 * </ul>
 */
@WebServlet("/TransferPaymentServlet")
@MultipartConfig(fileSizeThreshold = 1024 * 1024, maxFileSize = 2 * 1024 * 1024, maxRequestSize = 4 * 1024 * 1024)
public class TransferPaymentServlet extends HttpServlet {

    private CashInTransactionDAO transactionDAO;
    private PaymentSettingDAO settingDAO;
    private PaymentGatewayService gatewayService;

    @Override
    public void init() {
        transactionDAO = new CashInTransactionDAO();
        settingDAO = new PaymentSettingDAO();
        gatewayService = new PaymentGatewayService();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User user = session != null ? (User) session.getAttribute("user") : null;
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/LoginServlet");
            return;
        }

        String action = request.getParameter("action");
        if ("proof".equals(action)) {
            serveProof(request, response, user);
            return;
        }
        if ("list".equals(action)) {
            if (!isAdmin(user)) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN);
                return;
            }
            showReview(request, response);
            return;
        }
        // default: halaman bayar transfer siswa
        showPay(request, response, user);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession(false);
        User user = session != null ? (User) session.getAttribute("user") : null;
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/LoginServlet");
            return;
        }

        String action = request.getParameter("action");
        try {
            if ("upload".equals(action)) {
                uploadProof(request, response, user);
            } else if ("approve".equals(action)) {
                if (!isAdmin(user)) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN);
                    return;
                }
                review(request, response, user, true);
            } else if ("reject".equals(action)) {
                if (!isAdmin(user)) {
                    response.sendError(HttpServletResponse.SC_FORBIDDEN);
                    return;
                }
                review(request, response, user, false);
            } else {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST);
            }
        } catch (Exception e) {
            session.setAttribute("flashError", "Gagal memproses transfer: " + e.getMessage());
            response.sendRedirect(request.getContextPath() + "/TransferPaymentServlet?action="
                    + ("upload".equals(action) ? "pay&orderId=" + request.getParameter("orderId") : "list"));
        }
    }

    private void showPay(HttpServletRequest request, HttpServletResponse response, User user)
            throws ServletException, IOException {
        String orderId = request.getParameter("orderId");
        request.setAttribute("orderId", orderId);
        request.setAttribute("bank", settingDAO.getSettings());
        if (orderId != null && !orderId.isBlank()) {
            try {
                Object[] order = gatewayService.findOrder(orderId);
                boolean owned = order != null && user.getId() != null
                        && user.getId().equals(order[8]);
                request.setAttribute("order", order);
                request.setAttribute("owned", owned);
                if (order != null) {
                    CashInTransaction detail = transactionDAO.findByStudentId(user.getId()).stream()
                            .filter(t -> t.getOrderId().equals(orderId)).findFirst().orElse(null);
                    request.setAttribute("proofUploaded", detail != null && detail.getPaymentProof() != null);
                }
            } catch (PaymentGatewayService.ServiceException e) {
                request.setAttribute("order", null);
            }
        }
        request.getRequestDispatcher("/user/transfer-pay.jsp").forward(request, response);
    }

    private void showReview(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setAttribute("transfers", transactionDAO.findPendingTransfers());
        request.getRequestDispatcher("/admin/transfer-review.jsp").forward(request, response);
    }

    private void uploadProof(HttpServletRequest request, HttpServletResponse response, User user)
            throws IOException, ServletException {
        String orderId = request.getParameter("orderId");
        Part part = request.getPart("proof");
        if (orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException("Nomor pesanan tidak valid.");
        }
        if (part == null || part.getSize() == 0) {
            throw new IllegalArgumentException("Pilih gambar bukti transfer terlebih dahulu.");
        }
        if (part.getSize() > 2 * 1024 * 1024) {
            throw new IllegalArgumentException("Ukuran bukti maksimal 2MB.");
        }
        String contentType = part.getContentType();
        if (contentType == null || !contentType.toLowerCase().startsWith("image/")) {
            throw new IllegalArgumentException("Bukti transfer harus berupa gambar.");
        }

        String ext = extensionFromContentType(contentType);
        String fileName = "transfer_proofs/" + UUID.randomUUID() + "." + ext;
        Path target = uploadRoot().resolve(fileName);
        Files.createDirectories(target.getParent());
        part.write(target.toString());

        try {
            if (!transactionDAO.attachProof(orderId, user.getId(), fileName)) {
                Files.deleteIfExists(target);
                throw new IllegalArgumentException("Pesanan tidak ditemukan atau sudah tidak pending.");
            }
        } catch (SQLException e) {
            Files.deleteIfExists(target);
            throw new IOException("Gagal menyimpan bukti transfer.", e);
        }

        request.getSession().setAttribute("flashSuccess",
                "Bukti transfer diunggah. Menunggu konfirmasi pengajar.");
        response.sendRedirect(request.getContextPath() + "/TransferPaymentServlet?action=pay&orderId="
                + java.net.URLEncoder.encode(orderId, "UTF-8"));
    }

    private void review(HttpServletRequest request, HttpServletResponse response, User user, boolean approve)
            throws IOException {
        String orderId = request.getParameter("orderId");
        if (orderId == null || orderId.isBlank()) {
            throw new IllegalArgumentException("Nomor pesanan tidak valid.");
        }
        try {
            if (approve) {
                boolean settled = gatewayService.settle(orderId);
                if (!settled) {
                    throw new IllegalArgumentException("Pesanan tidak dapat disetujui.");
                }
                transactionDAO.markTransferReviewed(orderId, user.getId(), true);
            } else {
                transactionDAO.markTransferReviewed(orderId, user.getId(), false);
            }
            request.getSession().setAttribute("flashSuccess",
                    approve ? "Transfer disetujui. Poin sudah ditambahkan." : "Transfer ditolak.");
        } catch (SQLException | PaymentGatewayService.ServiceException e) {
            throw new IOException(e.getMessage(), e);
        }
        response.sendRedirect(request.getContextPath() + "/TransferPaymentServlet?action=list");
    }

    private void serveProof(HttpServletRequest request, HttpServletResponse response, User user)
            throws IOException {
        if (!isAdmin(user)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        String orderId = request.getParameter("orderId");
        CashInTransaction tx = transactionDAO.findPendingTransfers().stream()
                .filter(t -> t.getOrderId().equals(orderId)).findFirst().orElse(null);
        if (tx == null || tx.getPaymentProof() == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        Path file = uploadRoot().resolve(tx.getPaymentProof()).normalize();
        if (!file.startsWith(uploadRoot().normalize()) || !Files.isRegularFile(file)) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        response.setContentType(getServletContext().getMimeType(file.getFileName().toString()));
        response.setHeader("X-Content-Type-Options", "nosniff");
        Files.copy(file, response.getOutputStream());
    }

    private Path uploadRoot() {
        String env = System.getenv("EXATUY_UPLOADS_DIR");
        if (env != null && !env.isBlank()) {
            return Paths.get(env).toAbsolutePath();
        }
        String catalina = System.getProperty("catalina.base");
        if (catalina != null && !catalina.isBlank()) {
            return Paths.get(catalina, "uploads").toAbsolutePath();
        }
        return Paths.get("/app/uploads").toAbsolutePath();
    }

    private static boolean isAdmin(User user) {
        return user.isAdmin() || "owner".equals(user.getRole()) || "pengajar".equals(user.getRole());
    }

    private static String extensionFromContentType(String contentType) {
        String ct = contentType.toLowerCase();
        if (ct.contains("png")) return "png";
        if (ct.contains("gif")) return "gif";
        if (ct.contains("webp")) return "webp";
        return "jpg";
    }
}