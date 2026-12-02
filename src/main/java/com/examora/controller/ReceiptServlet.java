package com.examora.controller;

import com.examora.dao.CashInTransactionDAO;
import com.examora.model.CashInTransaction;
import com.examora.model.User;

import com.itextpdf.text.Document;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.format.DateTimeFormatter;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * ReceiptServlet — kwitansi pembayaran kuota dalam format PDF (item A4).
 *
 * GET {@code /ReceiptServlet?orderId=INV-...} → PDF. Hanya pemilik transaksi
 * atau admin yang boleh mengunduh.
 */
@WebServlet("/ReceiptServlet")
public class ReceiptServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(ReceiptServlet.class.getName());
    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm 'WIB'");

    private final CashInTransactionDAO transactionDAO = new CashInTransactionDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User user = session != null ? (User) session.getAttribute("user") : null;
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/LoginServlet");
            return;
        }

        String orderId = request.getParameter("orderId");
        if (orderId == null || orderId.isBlank()) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "orderId wajib diisi");
            return;
        }
        orderId = orderId.trim();

        CashInTransaction tx = transactionDAO.findByOrderId(orderId);
        if (tx == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "Transaksi tidak ditemukan");
            return;
        }
        boolean isOwner = user.getId() != null && user.getId().equals(tx.getStudentId());
        if (!isOwner && !user.isAdmin()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Akses ditolak");
            return;
        }

        try {
            byte[] pdf = buildPdf(tx);
            response.setContentType("application/pdf");
            response.setHeader("Content-Disposition",
                    "attachment; filename=\"kwitansi-" + safe(orderId) + ".pdf\"");
            response.setHeader("X-Content-Type-Options", "nosniff");
            response.setContentLength(pdf.length);
            response.getOutputStream().write(pdf);
            response.getOutputStream().flush();
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Gagal membuat kwitansi PDF untuk " + orderId, e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Gagal membuat kwitansi");
        }
    }

    private byte[] buildPdf(CashInTransaction tx) throws Exception {
        Document doc = new Document(PageSize.A5, 36, 36, 36, 36);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PdfWriter.getInstance(doc, out);

        Font title = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
        Font label = FontFactory.getFont(FontFactory.HELVETICA, 10, Font.BOLD);
        Font value = FontFactory.getFont(FontFactory.HELVETICA, 10);
        Font small = FontFactory.getFont(FontFactory.HELVETICA, 8, Font.ITALIC);

        doc.open();

        Paragraph head = new Paragraph("KWITANSI PEMBAYARAN", title);
        head.setAlignment(Element.ALIGN_CENTER);
        doc.add(head);

        Paragraph brand = new Paragraph("Exatuy — Bimbel Mentari", value);
        brand.setAlignment(Element.ALIGN_CENTER);
        brand.setSpacingAfter(16);
        doc.add(brand);

        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{35f, 65f});

        addRow(table, "No. Pesanan", tx.getOrderId(), label, value);
        addRow(table, "Nama", nz(tx.getStudentName()), label, value);
        addRow(table, "Email", nz(tx.getStudentEmail()), label, value);
        addRow(table, "Jumlah Poin", tx.getPointsPurchased() + " poin", label, value);
        addRow(table, "Nominal", "Rp " + formatAmount(tx.getAmount()), label, value);
        addRow(table, "Metode", nz(tx.getPaymentMethod()), label, value);
        addRow(table, "Status", nz(tx.getStatus()), label, value);
        addRow(table, "Waktu Bayar",
                tx.getPaidAt() != null ? tx.getPaidAt().format(DATE_FMT)
                        : (tx.getCreatedAt() != null ? tx.getCreatedAt().format(DATE_FMT) : "-"),
                label, value);

        doc.add(table);

        Paragraph foot = new Paragraph(
                "Kwitansi ini dibuat otomatis oleh sistem Exatuy dan sah tanpa tanda tangan basah.", small);
        foot.setSpacingBefore(18);
        foot.setAlignment(Element.ALIGN_CENTER);
        doc.add(foot);

        doc.close();
        return out.toByteArray();
    }

    private static void addRow(PdfPTable table, String key, String val, Font label, Font value) {
        PdfPCell c1 = new PdfPCell(new Phrase(key, label));
        c1.setBorder(0);
        c1.setPadding(5);
        PdfPCell c2 = new PdfPCell(new Phrase(val, value));
        c2.setBorder(0);
        c2.setPadding(5);
        table.addCell(c1);
        table.addCell(c2);
    }

    private static String formatAmount(BigDecimal amount) {
        if (amount == null) return "0";
        return String.format("%,.0f", amount).replace(',', '.');
    }

    private static String nz(String s) {
        return s == null || s.isBlank() ? "-" : s;
    }

    private static String safe(String s) {
        return s.replaceAll("[^A-Za-z0-9_-]", "_");
    }
}
