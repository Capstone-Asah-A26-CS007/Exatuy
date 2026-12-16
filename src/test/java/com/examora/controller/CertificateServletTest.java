package com.examora.controller;

import com.examora.dao.UserDAO;
import com.examora.model.User;
import com.examora.service.CertificateService;
import com.examora.service.CertificateService.CertificateEligibility;
import jakarta.servlet.ServletOutputStream;
import jakarta.servlet.WriteListener;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CertificateServletTest {

    private CertificateService certificateService;
    private UserDAO userDAO;
    private CertificateServlet servlet;

    @BeforeEach
    void setUp() {
        certificateService = mock(CertificateService.class);
        userDAO = mock(UserDAO.class);
        servlet = new CertificateServlet(certificateService, userDAO);
    }

    @Test
    void participantCannotDownloadAnotherUsersCertificate() throws Exception {
        User student = new User();
        student.setId(5);
        student.setRole("peserta");

        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse res = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);

        when(req.getSession(false)).thenReturn(session);
        when(session.getAttribute("user")).thenReturn(student);
        when(req.getParameter("userId")).thenReturn("99");

        servlet.doGet(req, res);

        verify(res).sendError(HttpServletResponse.SC_FORBIDDEN, "Akses ditolak");
        verifyNoInteractions(certificateService);
    }

    @Test
    void ineligibleParticipantReceivesForbidden() throws Exception {
        User student = new User();
        student.setId(5);
        student.setRole("peserta");

        when(certificateService.evaluateEligibility(student, null))
                .thenReturn(CertificateEligibility.ineligible("Siswa Demo", "Semua Paket Kuis", 1, 2));

        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse res = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);

        when(req.getSession(false)).thenReturn(session);
        when(session.getAttribute("user")).thenReturn(student);

        servlet.doGet(req, res);

        verify(res).sendError(eq(HttpServletResponse.SC_FORBIDDEN), anyString());
    }

    @Test
    void eligibleParticipantDownloadsValidPdf() throws Exception {
        User student = new User();
        student.setId(5);
        student.setRole("peserta");
        student.setName("Siswa Demo");

        CertificateEligibility info = new CertificateEligibility(
                true, "Siswa Demo", "SD-4", "Matematika", 2, 2, 92.5,
                LocalDateTime.of(2026, 12, 16, 9, 0), List.of("Matematika"));
        when(certificateService.evaluateEligibility(student, "Matematika")).thenReturn(info);
        when(certificateService.loadBrandingSettings()).thenReturn(Map.of(
                "transcript_org_name", "Bimbel Mentari",
                "transcript_signer_name", "Budi Santoso"
        ));

        ByteArrayOutputStream bytesOut = new ByteArrayOutputStream();
        ServletOutputStream servletOut = new ServletOutputStream() {
            @Override
            public void write(int b) throws IOException { bytesOut.write(b); }
            @Override
            public boolean isReady() { return true; }
            @Override
            public void setWriteListener(WriteListener writeListener) {}
        };

        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse res = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);

        when(req.getSession(false)).thenReturn(session);
        when(session.getAttribute("user")).thenReturn(student);
        when(req.getParameter("subject")).thenReturn("Matematika");
        when(res.getOutputStream()).thenReturn(servletOut);

        servlet.doGet(req, res);

        verify(res).setContentType("application/pdf");
        String header = new String(bytesOut.toByteArray(), 0, Math.min(8, bytesOut.size()), StandardCharsets.US_ASCII);
        assertTrue(header.startsWith("%PDF-"), "Expected valid PDF header, got: " + header);
    }

    @Test
    void signatureLoaderRejectsTraversalAndMissingPathsSafely() {
        assertNull(servlet.loadSignatureImage("../etc/passwd"));
        assertNull(servlet.loadSignatureImage("/etc/passwd"));
        assertNull(servlet.loadSignatureImage("uploads/signatures/../../../etc/passwd"));
        assertNull(servlet.loadSignatureImage("uploads/signatures/does-not-exist.png"));
    }
}
