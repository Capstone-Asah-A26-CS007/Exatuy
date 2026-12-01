package com.examora.controller;

import com.examora.model.User;
import com.examora.service.AiServiceClient;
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