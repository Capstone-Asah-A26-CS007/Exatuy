package com.examora.controller;

import com.examora.model.User;
import com.examora.service.AiServiceClient;
import com.examora.service.SentimentSummaryService;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

class AiServletTest {

    @Test
    void chatReturnsFallbackWhenAiServiceUnavailable() throws Exception {
        AiServiceClient ai = mock(AiServiceClient.class);
        when(ai.chat(anyString(), anyInt(), anyString(), anyString()))
                .thenThrow(new IOException("tidak terhubung"));

        String json = runChat(ai, "Halo kak");

        assertTrue(json.contains("\"available\":false"), json);
        assertTrue(json.contains("\"fallback\":true"), json);
        assertTrue(json.contains("asisten AI sedang tidak tersedia"), json);
    }

    @Test
    void chatReturnsAiReplyWhenAvailable() throws Exception {
        AiServiceClient ai = mock(AiServiceClient.class);
        JsonObject reply = new JsonObject();
        reply.addProperty("reply", "Halo! Ada yang bisa Kakak bantu?");
        when(ai.chat(anyString(), anyInt(), anyString(), anyString())).thenReturn(reply);

        String json = runChat(ai, "Halo kak");

        assertTrue(json.contains("\"available\":true"), json);
        assertTrue(json.contains("Ada yang bisa Kakak bantu"), json);
    }

    @Test
    void chatRejectsEmptyMessage() throws Exception {
        AiServiceClient ai = mock(AiServiceClient.class);

        String json = runChat(ai, "   ");

        assertTrue(json.contains("\"available\":false"), json);
        assertTrue(json.contains("Pesan tidak boleh kosong"), json);
        verify(ai, never()).chat(anyString(), anyInt(), anyString(), anyString());
    }

    @Test
    void analyticsIsForbiddenForStudents() throws Exception {
        AiServiceClient ai = mock(AiServiceClient.class);
        AiServlet servlet = new AiServlet(ai);

        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        User student = new User();
        student.setId(7);
        student.setRole("peserta");

        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("user")).thenReturn(student);
        when(request.getParameter("action")).thenReturn("analytics");

        StringWriter buffer = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(buffer));

        servlet.doGet(request, response);

        verify(response).setStatus(HttpServletResponse.SC_FORBIDDEN);
        assertTrue(buffer.toString().contains("Akses khusus pengajar"), buffer.toString());
        verifyNoInteractions(ai);
    }

    @Test
    void analyticsReturnsDataAndFallsBackForAdmin() throws Exception {
        AiServiceClient ai = mock(AiServiceClient.class);
        JsonObject payload = new JsonObject();
        payload.addProperty("dummy_data", true);
        payload.add("hardest_topics", new JsonArray());
        when(ai.analytics(null, 20)).thenReturn(payload);

        AiServlet servlet = new AiServlet(ai);
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        User admin = new User();
        admin.setId(1);
        admin.setRole("admin");

        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("user")).thenReturn(admin);
        when(request.getParameter("action")).thenReturn("analytics");

        StringWriter okBuf = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(okBuf));
        servlet.doGet(request, response);
        assertTrue(okBuf.toString().contains("\"available\":true"), okBuf.toString());
        assertTrue(okBuf.toString().contains("\"dummy_data\":true"), okBuf.toString());

        when(ai.analytics(null, 20)).thenThrow(new IOException("down"));
        StringWriter fbBuf = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(fbBuf));
        servlet.doGet(request, response);
        assertTrue(fbBuf.toString().contains("\"available\":false"), fbBuf.toString());
        assertTrue(fbBuf.toString().contains("\"fallback\":true"), fbBuf.toString());
    }

    @Test
    void uploadAnalyticsValidatesSchemaAndHandlesUpstream404Softly() throws Exception {
        AiServiceClient ai = mock(AiServiceClient.class);
        when(ai.uploadAnalyticsDataset(anyString(), any(), any()))
                .thenThrow(new AiServiceClient.AiHttpException(404, "Not Found", "404"));

        AiServlet servlet = new AiServlet(ai);
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        User admin = new User();
        admin.setId(1);
        admin.setRole("admin");

        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("user")).thenReturn(admin);
        when(request.getParameter("action")).thenReturn("uploadAnalytics");
        when(request.getParameter("fileName")).thenReturn("students.csv");
        when(request.getParameter("datasetContent")).thenReturn(
                "student_id,grade_level,attendance_rate,avg_time_per_question,topic_error_rate,completed_exams,avg_score\n"
                + "1,SD-4,0.9,45,0.2,3,85\n");

        StringWriter buffer = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(buffer));

        servlet.doPost(request, response);

        String json = buffer.toString();
        assertTrue(json.contains("\"valid\":true"), json);
        assertTrue(json.contains("\"uploaded\":false"), json);
        assertTrue(json.contains("\"endpointReady\":false"), json);
    }

    @Test
    void sentimentSummaryDelegatesToServiceForAdmin() throws Exception {
        AiServiceClient ai = mock(AiServiceClient.class);
        SentimentSummaryService summaryService = mock(SentimentSummaryService.class);
        JsonObject summary = new JsonObject();
        summary.addProperty("hasData", true);
        summary.addProperty("total", 3);
        when(summaryService.getSummary(1)).thenReturn(summary);

        AiServlet servlet = new AiServlet(ai, summaryService);
        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        User admin = new User();
        admin.setId(1);
        admin.setRole("admin");

        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("user")).thenReturn(admin);
        when(request.getParameter("action")).thenReturn("sentimentSummary");

        StringWriter buffer = new StringWriter();
        when(response.getWriter()).thenReturn(new PrintWriter(buffer));
        servlet.doGet(request, response);

        assertTrue(buffer.toString().contains("\"total\":3"), buffer.toString());
    }

    @Test
    void negativeFeedbackRequiresAdminAndFallsBackToSummaryService() throws Exception {
        AiServiceClient ai = mock(AiServiceClient.class);
        when(ai.negativeFeedback(5, 0)).thenThrow(new IOException("not ready"));

        SentimentSummaryService summaryService = mock(SentimentSummaryService.class);
        JsonObject fallback = new JsonObject();
        fallback.addProperty("available", true);
        fallback.addProperty("total", 1);
        fallback.add("items", new com.google.gson.JsonArray());
        when(summaryService.getNegativeFeedback(1, 5, 0)).thenReturn(fallback);

        AiServlet servlet = new AiServlet(ai, summaryService);
        HttpServletRequest reqAdmin = mock(HttpServletRequest.class);
        HttpServletResponse resAdmin = mock(HttpServletResponse.class);
        HttpSession adminSess = mock(HttpSession.class);
        User admin = new User();
        admin.setId(1);
        admin.setRole("admin");

        when(reqAdmin.getSession()).thenReturn(adminSess);
        when(adminSess.getAttribute("user")).thenReturn(admin);
        when(reqAdmin.getParameter("action")).thenReturn("negativeFeedback");
        StringWriter adminBuf = new StringWriter();
        when(resAdmin.getWriter()).thenReturn(new PrintWriter(adminBuf));
        servlet.doGet(reqAdmin, resAdmin);
        assertTrue(adminBuf.toString().contains("\"total\":1"), adminBuf.toString());

        HttpServletRequest reqStudent = mock(HttpServletRequest.class);
        HttpServletResponse resStudent = mock(HttpServletResponse.class);
        HttpSession studentSess = mock(HttpSession.class);
        User student = new User();
        student.setId(9);
        student.setRole("peserta");
        when(reqStudent.getSession()).thenReturn(studentSess);
        when(studentSess.getAttribute("user")).thenReturn(student);
        when(reqStudent.getParameter("action")).thenReturn("negativeFeedback");
        StringWriter stuBuf = new StringWriter();
        when(resStudent.getWriter()).thenReturn(new PrintWriter(stuBuf));
        servlet.doGet(reqStudent, resStudent);
        verify(resStudent).setStatus(HttpServletResponse.SC_FORBIDDEN);
    }

    private String runChat(AiServiceClient ai, String message) throws Exception {
        AiServlet servlet = new AiServlet(ai);

        HttpServletRequest request = mock(HttpServletRequest.class);
        HttpServletResponse response = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        User user = new User();
        user.setId(7);
        user.setRole("peserta");

        when(request.getSession()).thenReturn(session);
        when(session.getAttribute("user")).thenReturn(user);
        when(request.getParameter("action")).thenReturn("chat");
        when(request.getParameter("message")).thenReturn(message);
        when(request.getParameter("gradeLevel")).thenReturn("SD-4");

        StringWriter buffer = new StringWriter();
        PrintWriter writer = new PrintWriter(buffer);
        when(response.getWriter()).thenReturn(writer);

        servlet.doPost(request, response);

        writer.flush();
        return buffer.toString();
    }
}