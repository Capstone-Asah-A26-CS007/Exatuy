package com.examora.controller;

import com.examora.dao.FileItemDAO;
import com.examora.model.FileItem;
import com.examora.model.User;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.Part;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.ArgumentCaptor;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class FileManagementServletTest {

    @TempDir
    Path tempUploadsRoot;

    @Test
    void nonAdminForbiddenFromAdminListAndPost() throws Exception {
        FileItemDAO dao = mock(FileItemDAO.class);
        FileManagementServlet servlet = new FileManagementServlet(dao, tempUploadsRoot);

        User student = new User();
        student.setId(9);
        student.setRole("peserta");

        HttpSession session = mock(HttpSession.class);
        when(session.getAttribute("user")).thenReturn(student);

        HttpServletRequest getReq = mock(HttpServletRequest.class);
        HttpServletResponse getRes = mock(HttpServletResponse.class);
        when(getReq.getSession(false)).thenReturn(session);
        when(getReq.getParameter("action")).thenReturn("adminList");

        servlet.doGet(getReq, getRes);
        verify(getRes).sendError(eq(HttpServletResponse.SC_FORBIDDEN), any());

        HttpServletRequest postReq = mock(HttpServletRequest.class);
        HttpServletResponse postRes = mock(HttpServletResponse.class);
        when(postReq.getSession(false)).thenReturn(session);
        when(postReq.getParameter("action")).thenReturn("upload");

        servlet.doPost(postReq, postRes);
        verify(postRes).sendError(eq(HttpServletResponse.SC_FORBIDDEN), any());
        verifyNoInteractions(dao);
    }

    @Test
    void adminListForwardsToAdminFilesJspWithStats() throws Exception {
        FileItemDAO dao = mock(FileItemDAO.class);
        FileManagementServlet servlet = new FileManagementServlet(dao, tempUploadsRoot);

        User admin = adminUser(1);
        HttpSession session = mock(HttpSession.class);
        when(session.getAttribute("user")).thenReturn(admin);
        when(session.getAttribute("flashSuccess")).thenReturn("Berhasil");

        FileItem item1 = new FileItem();
        item1.setId(10);
        item1.setOriginalName("modul.pdf");
        item1.setIsPublic(true);
        item1.setDownloadCount(5);

        FileItem item2 = new FileItem();
        item2.setId(11);
        item2.setOriginalName("catatan.txt");
        item2.setIsPublic(false);
        item2.setDownloadCount(2);

        when(dao.findVisible(1, true, null)).thenReturn(List.of(item1, item2));

        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(request.getSession(false)).thenReturn(session);
        when(request.getParameter("action")).thenReturn("adminList");
        when(request.getRequestDispatcher("/admin/files.jsp")).thenReturn(dispatcher);

        servlet.doGet(request, response);

        verify(request).setAttribute("totalFiles", 2);
        verify(request).setAttribute("publicFiles", 1);
        verify(request).setAttribute("totalDownloads", 7);
        verify(request).setAttribute("success", "Berhasil");
        verify(session).removeAttribute("flashSuccess");
        verify(dispatcher).forward(request, response);
    }

    @Test
    void adminUploadStoresAllowedFileInFilesSubdirAndPersistsMetadata() throws Exception {
        FileItemDAO dao = mock(FileItemDAO.class);
        when(dao.create(any(FileItem.class))).thenReturn(15);
        FileManagementServlet servlet = new FileManagementServlet(dao, tempUploadsRoot);

        User admin = adminUser(3);
        HttpSession session = mock(HttpSession.class);
        when(session.getAttribute("user")).thenReturn(admin);

        byte[] content = "%PDF-1.4\nSample content".getBytes(StandardCharsets.UTF_8);
        Part filePart = mock(Part.class);
        when(filePart.getSize()).thenReturn((long) content.length);
        when(filePart.getSubmittedFileName()).thenReturn("C:\\temp\\modul-matematika.pdf");
        when(filePart.getContentType()).thenReturn("application/pdf");
        when(filePart.getInputStream()).thenReturn(new ByteArrayInputStream(content));

        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        when(request.getSession(false)).thenReturn(session);
        when(request.getContextPath()).thenReturn("");
        when(request.getParameter("action")).thenReturn("upload");
        when(request.getParameter("description")).thenReturn("Modul bab pecahan");
        when(request.getParameter("isPublic")).thenReturn("true");
        when(request.getPart("file")).thenReturn(filePart);

        servlet.doPost(request, response);

        ArgumentCaptor<FileItem> captor = ArgumentCaptor.forClass(FileItem.class);
        verify(dao).create(captor.capture());
        FileItem saved = captor.getValue();
        assertEquals("modul-matematika.pdf", saved.getOriginalName());
        assertEquals("pdf", saved.getFileType());
        assertEquals("application/pdf", saved.getMimeType());
        assertEquals(3, saved.getUploaderId());
        assertEquals("Modul bab pecahan", saved.getDescription());
        assertTrue(saved.getIsPublic());
        assertTrue(saved.getFilePath().startsWith("files/") && saved.getFilePath().endsWith(".pdf"));

        Path physical = tempUploadsRoot.resolve(saved.getFilePath());
        assertTrue(Files.isRegularFile(physical));
        assertArrayEquals(content, Files.readAllBytes(physical));

        verify(session).setAttribute(eq("flashSuccess"), contains("modul-matematika.pdf"));
        verify(response).sendRedirect("/FileManagementServlet?action=adminList");
    }

    @Test
    void adminUploadRejectsDisallowedExtension() throws Exception {
        FileItemDAO dao = mock(FileItemDAO.class);
        FileManagementServlet servlet = new FileManagementServlet(dao, tempUploadsRoot);

        for (String dangerousName : List.of("shell.jsp", "phishing.html")) {
            User admin = adminUser(1);
            HttpSession session = mock(HttpSession.class);
            when(session.getAttribute("user")).thenReturn(admin);

            Part badPart = mock(Part.class);
            when(badPart.getSize()).thenReturn(32L);
            when(badPart.getSubmittedFileName()).thenReturn(dangerousName);

            HttpServletRequest request = mock(HttpServletRequest.class);
            HttpServletResponse response = mock(HttpServletResponse.class);
            when(request.getSession(false)).thenReturn(session);
            when(request.getContextPath()).thenReturn("");
            when(request.getParameter("action")).thenReturn("upload");
            when(request.getPart("file")).thenReturn(badPart);

            servlet.doPost(request, response);

            verify(session).setAttribute(eq("flashError"), contains("Format file tidak didukung"));
            verify(response).sendRedirect("/FileManagementServlet?action=adminList");
        }
        verify(dao, never()).create(any());
        assertFalse(Files.exists(tempUploadsRoot.resolve("files")));
    }

    @Test
    void adminTogglePublicAndDeleteRemoveRecordAndPhysicalFile() throws Exception {
        FileItemDAO dao = mock(FileItemDAO.class);
        FileManagementServlet servlet = new FileManagementServlet(dao, tempUploadsRoot);
        User admin = adminUser(1);

        Path filesDir = tempUploadsRoot.resolve("files");
        Files.createDirectories(filesDir);
        Path physical = filesDir.resolve("sample-item.pdf");
        Files.writeString(physical, "data");

        FileItem item = new FileItem();
        item.setId(42);
        item.setOriginalName("latihan.pdf");
        item.setFilePath("files/sample-item.pdf");
        item.setIsPublic(false);
        when(dao.findById(42)).thenReturn(item);

        // Toggle visibility: false -> true
        HttpSession toggleSession = mock(HttpSession.class);
        when(toggleSession.getAttribute("user")).thenReturn(admin);
        HttpServletRequest toggleReq = mock(HttpServletRequest.class);
        HttpServletResponse toggleRes = mock(HttpServletResponse.class);
        when(toggleReq.getSession(false)).thenReturn(toggleSession);
        when(toggleReq.getContextPath()).thenReturn("");
        when(toggleReq.getParameter("action")).thenReturn("togglePublic");
        when(toggleReq.getParameter("id")).thenReturn("42");

        servlet.doPost(toggleReq, toggleRes);

        verify(dao).updateVisibility(42, true);
        verify(toggleSession).setAttribute(eq("flashSuccess"), contains("Publik"));
        verify(toggleRes).sendRedirect("/FileManagementServlet?action=adminList");

        // Delete: removes DB record and file under <uploadRoot>/files
        HttpSession delSession = mock(HttpSession.class);
        when(delSession.getAttribute("user")).thenReturn(admin);
        HttpServletRequest delReq = mock(HttpServletRequest.class);
        HttpServletResponse delRes = mock(HttpServletResponse.class);
        when(delReq.getSession(false)).thenReturn(delSession);
        when(delReq.getContextPath()).thenReturn("");
        when(delReq.getParameter("action")).thenReturn("delete");
        when(delReq.getParameter("id")).thenReturn("42");

        servlet.doPost(delReq, delRes);

        verify(dao).delete(42);
        assertFalse(Files.exists(physical));
        verify(delSession).setAttribute(eq("flashSuccess"), contains("berhasil dihapus"));
        verify(delRes).sendRedirect("/FileManagementServlet?action=adminList");
    }

    private User adminUser(int id) {
        User u = new User();
        u.setId(id);
        u.setRole("admin");
        u.setTag("Owner");
        return u;
    }
}
