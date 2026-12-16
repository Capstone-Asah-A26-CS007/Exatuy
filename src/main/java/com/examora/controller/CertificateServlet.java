package com.examora.controller;

import com.examora.dao.UserDAO;
import com.examora.model.User;
import com.examora.service.CertificateService;
import com.examora.service.CertificateService.CertificateEligibility;

import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Document;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.Image;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.Rectangle;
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
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * CertificateServlet generates completion certificates as downloadable PDFs for eligible learners.
 */
@WebServlet("/CertificateServlet")
public class CertificateServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(CertificateServlet.class.getName());
    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd MMMM yyyy", new Locale("id", "ID"));

    private final CertificateService certificateService;
    private final UserDAO userDAO;

    public CertificateServlet() {
        this(new CertificateService(), new UserDAO());
    }

    CertificateServlet(CertificateService certificateService, UserDAO userDAO) {
        this.certificateService = certificateService;
        this.userDAO = userDAO;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        User sessionUser = session != null ? (User) session.getAttribute("user") : null;
        if (sessionUser == null) {
            response.sendRedirect(request.getContextPath() + "/LoginServlet");
            return;
        }

        User targetUser = sessionUser;
        String userIdParam = request.getParameter("userId");
        if (userIdParam != null && !userIdParam.isBlank()) {
            Integer requestedId;
            try {
                requestedId = Integer.parseInt(userIdParam.trim());
            } catch (NumberFormatException e) {
                response.sendError(HttpServletResponse.SC_BAD_REQUEST, "Parameter userId tidak valid");
                return;
            }
            if (!requestedId.equals(sessionUser.getId()) && !sessionUser.isAdmin()) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN, "Akses ditolak");
                return;
            }
            if (!requestedId.equals(sessionUser.getId())) {
                try {
                    targetUser = userDAO.findById(requestedId);
                    if (targetUser == null) {
                        response.sendError(HttpServletResponse.SC_NOT_FOUND, "Peserta tidak ditemukan");
                        return;
                    }
                } catch (SQLException e) {
                    LOGGER.log(Level.WARNING, "Failed to load certificate user", e);
                    response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Gagal memuat data peserta");
                    return;
                }
            }
        }

        String subject = request.getParameter("subject");
        try {
            CertificateEligibility info = certificateService.evaluateEligibility(targetUser, subject);
            if (!info.isEligible()) {
                response.sendError(HttpServletResponse.SC_FORBIDDEN,
                        "Sertifikat belum tersedia. Selesaikan seluruh kuis paket terlebih dahulu.");
                return;
            }

            Map<String, String> branding = certificateService.loadBrandingSettings();
            byte[] pdf = buildCertificatePdf(info, branding);
            String filename = "sertifikat-" + sanitizeFilename(info.getPackageName()) + ".pdf";
            response.setContentType("application/pdf");
            response.setHeader("Content-Disposition", "attachment; filename=\"" + filename + "\"");
            response.setHeader("X-Content-Type-Options", "nosniff");
            response.setContentLength(pdf.length);
            response.getOutputStream().write(pdf);
            response.getOutputStream().flush();
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Failed to generate certificate PDF", e);
            response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Gagal membuat sertifikat");
        }
    }

    byte[] buildCertificatePdf(CertificateEligibility info, Map<String, String> branding) throws Exception {
        Document doc = new Document(PageSize.A4.rotate(), 48, 48, 44, 44);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        PdfWriter.getInstance(doc, out);

        BaseColor brandBlue = new BaseColor(44, 107, 168);
        BaseColor brandOrange = new BaseColor(232, 163, 61);
        BaseColor darkInk = new BaseColor(43, 43, 43);
        BaseColor softInk = new BaseColor(74, 85, 104);

        Font orgFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 13, brandBlue);
        Font urlFont = FontFactory.getFont(FontFactory.HELVETICA, 9, softInk);
        Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 28, darkInk);
        Font subFont = FontFactory.getFont(FontFactory.HELVETICA, 12, softInk);
        Font nameFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 24, brandBlue);
        Font bodyFont = FontFactory.getFont(FontFactory.HELVETICA, 12, darkInk);
        Font pkgFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 15, darkInk);
        Font metaFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, softInk);
        Font signNameFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 11, darkInk);
        Font signTitleFont = FontFactory.getFont(FontFactory.HELVETICA, 10, softInk);

        String orgName = nonEmpty(branding.get("transcript_org_name"), "Exatuy Learning Platform");
        String orgUrl = nonEmpty(branding.get("transcript_org_url"), "");
        String signerName = nonEmpty(branding.get("transcript_signer_name"), "Pengelola Program");
        String signerTitle = nonEmpty(branding.get("transcript_signer_title"), "Koordinator Akademik");
        String signaturePath = nonEmpty(branding.get("transcript_signature_path"), "");

        doc.open();

        // Outer frame table creates a crisp certificate border.
        PdfPTable frame = new PdfPTable(1);
        frame.setWidthPercentage(100);
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.BOX);
        cell.setBorderWidth(3f);
        cell.setBorderColor(brandBlue);
        cell.setPaddingTop(28);
        cell.setPaddingBottom(26);
        cell.setPaddingLeft(36);
        cell.setPaddingRight(36);

        Paragraph pOrg = new Paragraph(orgName.toUpperCase(), orgFont);
        pOrg.setAlignment(Element.ALIGN_CENTER);
        cell.addElement(pOrg);

        if (!orgUrl.isEmpty()) {
            Paragraph pUrl = new Paragraph(orgUrl, urlFont);
            pUrl.setAlignment(Element.ALIGN_CENTER);
            pUrl.setSpacingAfter(12);
            cell.addElement(pUrl);
        }

        Paragraph pTitle = new Paragraph("SERTIFIKAT KELULUSAN", titleFont);
        pTitle.setAlignment(Element.ALIGN_CENTER);
        pTitle.setSpacingBefore(8);
        pTitle.setSpacingAfter(6);
        cell.addElement(pTitle);

        Paragraph pAccent = new Paragraph("________________________________________",
                FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10, brandOrange));
        pAccent.setAlignment(Element.ALIGN_CENTER);
        pAccent.setSpacingAfter(16);
        cell.addElement(pAccent);

        Paragraph pGive = new Paragraph("Diberikan kepada:", subFont);
        pGive.setAlignment(Element.ALIGN_CENTER);
        pGive.setSpacingAfter(6);
        cell.addElement(pGive);

        Paragraph pRecipient = new Paragraph(nonEmpty(info.getRecipientName(), "Peserta"), nameFont);
        pRecipient.setAlignment(Element.ALIGN_CENTER);
        pRecipient.setSpacingAfter(4);
        cell.addElement(pRecipient);

        if (info.getUserTag() != null && !info.getUserTag().isBlank()) {
            Paragraph pTag = new Paragraph("Kelas / Kelompok: " + info.getUserTag(), metaFont);
            pTag.setAlignment(Element.ALIGN_CENTER);
            pTag.setSpacingAfter(14);
            cell.addElement(pTag);
        }

        Paragraph pBody = new Paragraph(
                "Telah menyelesaikan seluruh rangkaian evaluasi pembelajaran pada paket:", bodyFont);
        pBody.setAlignment(Element.ALIGN_CENTER);
        pBody.setSpacingAfter(8);
        cell.addElement(pBody);

        Paragraph pPkg = new Paragraph(nonEmpty(info.getPackageName(), CertificateService.ALL_PACKAGES_LABEL), pkgFont);
        pPkg.setAlignment(Element.ALIGN_CENTER);
        pPkg.setSpacingAfter(8);
        cell.addElement(pPkg);

        String statsText = String.format(Locale.US, "%d kuis selesai  |  Rata-rata nilai: %.1f",
                info.getCompletedQuizzes(), info.getAverageScore());
        Paragraph pStats = new Paragraph(statsText, metaFont);
        pStats.setAlignment(Element.ALIGN_CENTER);
        pStats.setSpacingAfter(24);
        cell.addElement(pStats);

        PdfPTable footer = new PdfPTable(2);
        footer.setWidthPercentage(100);
        footer.setWidths(new float[]{50f, 50f});

        String issuedText = info.getIssuedAt() != null ? info.getIssuedAt().format(DATE_FMT) : "-";
        PdfPCell leftCell = new PdfPCell();
        leftCell.setBorder(Rectangle.NO_BORDER);
        leftCell.addElement(new Paragraph("Diterbitkan pada: " + issuedText, signTitleFont));
        leftCell.addElement(new Paragraph("Terverifikasi oleh sistem " + orgName, urlFont));
        footer.addCell(leftCell);

        PdfPCell rightCell = new PdfPCell();
        rightCell.setBorder(Rectangle.NO_BORDER);
        rightCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
        Paragraph pSignLabel = new Paragraph("Disahkan oleh,", signTitleFont);
        pSignLabel.setAlignment(Element.ALIGN_RIGHT);

        Image signatureImage = loadSignatureImage(signaturePath);
        if (signatureImage != null) {
            pSignLabel.setSpacingAfter(6);
            rightCell.addElement(pSignLabel);
            signatureImage.scaleToFit(120f, 42f);
            signatureImage.setAlignment(Element.ALIGN_RIGHT);
            rightCell.addElement(signatureImage);
        } else {
            pSignLabel.setSpacingAfter(22);
            rightCell.addElement(pSignLabel);
        }

        Paragraph pSignName = new Paragraph(signerName, signNameFont);
        pSignName.setAlignment(Element.ALIGN_RIGHT);
        Paragraph pSignRole = new Paragraph(signerTitle, signTitleFont);
        pSignRole.setAlignment(Element.ALIGN_RIGHT);
        rightCell.addElement(pSignName);
        rightCell.addElement(pSignRole);
        footer.addCell(rightCell);

        cell.addElement(footer);
        frame.addCell(cell);
        doc.add(frame);
        doc.close();
        return out.toByteArray();
    }

    Image loadSignatureImage(String signaturePath) {
        if (signaturePath == null || signaturePath.isBlank()) {
            return null;
        }
        String cleaned = signaturePath.trim().replace('\\', '/');
        if (cleaned.contains("..") || cleaned.startsWith("/") || !cleaned.startsWith("uploads/signatures/")) {
            return null;
        }
        String relativeInsideUploads = cleaned.substring("uploads/".length());
        Path[] candidates = new Path[]{
                Paths.get("/app/uploads").resolve(relativeInsideUploads).normalize(),
                Paths.get(cleaned).toAbsolutePath().normalize()
        };
        for (Path candidate : candidates) {
            if (Files.isRegularFile(candidate) && Files.isReadable(candidate)) {
                try {
                    return Image.getInstance(Files.readAllBytes(candidate));
                } catch (Exception e) {
                    LOGGER.log(Level.WARNING, "Signature image unreadable, falling back to text-only", e);
                    return null;
                }
            }
        }
        return null;
    }

    private static String nonEmpty(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value.trim();
    }

    private static String sanitizeFilename(String raw) {
        if (raw == null || raw.isBlank()) return "paket-belajar";
        String slug = raw.trim().toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
        return slug.isEmpty() ? "paket-belajar" : slug;
    }
}
