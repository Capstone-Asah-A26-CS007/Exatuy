package com.examora.controller;

import com.examora.model.User;
import com.examora.service.AiServiceClient;
import com.examora.util.ValidationUtil;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * AiServlet — pintu tunggal frontend untuk memanggil AI &amp; DS service (PRD #29).
 *
 * Semua aksi memakai {@link AiServiceClient} dan selalu mengembalikan JSON. Bila
 * service AI tidak dapat dijangkau, servlet tetap merespons dengan
 * {@code available:false} dan pesan fallback (fail-soft), bukan HTTP 500.
 *
 * Aksi:
 * <ul>
 *   <li>{@code explain} — pembahasan soal ramah anak (item #1)</li>
 *   <li>{@code chat} — chatbot intent routing (item #2)</li>
 *   <li>{@code sentiment} — label sentimen teks ulasan (item #4)</li>
 * </ul>
 */
@WebServlet("/AiServlet")
public class AiServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(AiServlet.class.getName());
    private static final Gson GSON = new Gson();
    private static final String FALLBACK_EXPLAIN =
            "Tutor AI sedang tidak dapat dihubungi. Coba lagi sebentar lagi, "
            + "atau tanyakan langsung ke pengajarmu.";
    private static final String FALLBACK_CHAT =
            "Maaf, asisten AI sedang tidak tersedia. Silakan coba lagi nanti.";

    private final AiServiceClient ai;

    public AiServlet() {
        this(new AiServiceClient());
    }

    AiServlet(AiServiceClient ai) {
        this.ai = ai;
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json");

        User user = (User) request.getSession().getAttribute("user");
        if (user == null) {
            sendError(response, HttpServletResponse.SC_UNAUTHORIZED,
                    "Silakan masuk terlebih dahulu.");
            return;
        }

        String action = request.getParameter("action");
        try {
            if ("explain".equals(action)) {
                handleExplain(request, response, user);
            } else if ("chat".equals(action)) {
                handleChat(request, response, user);
            } else if ("sentiment".equals(action)) {
                handleSentiment(request, response, user);
            } else {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                        "Aksi tidak dikenal: " + action);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.log(Level.WARNING, "Permintaan AI diinterupsi", e);
            sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Permintaan dibatalkan. Silakan coba lagi.");
        }
    }

    private void handleExplain(HttpServletRequest request, HttpServletResponse response, User user)
            throws IOException, InterruptedException {
        String question = ValidationUtil.trim(request.getParameter("question"));
        if (question == null || question.isEmpty()) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Soal tidak boleh kosong.");
            return;
        }

        List<String> options = readList(request.getParameterValues("options"));
        String studentAnswer = clean(request.getParameter("studentAnswer"));
        String correctAnswer = clean(request.getParameter("correctAnswer"));
        String subject = clean(request.getParameter("subject"));
        String gradeLevel = clean(request.getParameter("gradeLevel"));

        try {
            JsonObject result = ai.explain(question, options, studentAnswer, correctAnswer,
                    subject, gradeLevel);
            respondSuccess(response, result);
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "AI explain gagal: " + e.getMessage());
            JsonObject fallback = new JsonObject();
            fallback.addProperty("available", false);
            fallback.addProperty("fallback", true);
            fallback.addProperty("explanation", FALLBACK_EXPLAIN);
            write(response, fallback);
        }
    }

    private void handleChat(HttpServletRequest request, HttpServletResponse response, User user)
            throws IOException, InterruptedException {
        String message = ValidationUtil.trim(request.getParameter("message"));
        if (message == null || message.isEmpty()) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST, "Pesan tidak boleh kosong.");
            return;
        }
        if (message.length() > 2000) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                    "Pesan terlalu panjang (maksimal 2000 karakter).");
            return;
        }

        String gradeLevel = clean(request.getParameter("gradeLevel"));
        try {
            JsonObject result = ai.chat(message, user.getId(), user.getRole(), gradeLevel);
            respondSuccess(response, result);
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "AI chat gagal: " + e.getMessage());
            JsonObject fallback = new JsonObject();
            fallback.addProperty("available", false);
            fallback.addProperty("fallback", true);
            fallback.addProperty("reply", FALLBACK_CHAT);
            write(response, fallback);
        }
    }

    private void handleSentiment(HttpServletRequest request, HttpServletResponse response, User user)
            throws IOException, InterruptedException {
        String[] texts = request.getParameterValues("texts");
        List<String> list = readList(texts);
        if (list.isEmpty()) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                    "Teks ulasan tidak boleh kosong.");
            return;
        }

        try {
            JsonObject result = ai.sentiment(list, user.getId());
            respondSuccess(response, result);
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "AI sentiment gagal: " + e.getMessage());
            JsonObject fallback = new JsonObject();
            fallback.addProperty("available", false);
            fallback.addProperty("fallback", true);
            fallback.add("labels", new JsonArray());
            write(response, fallback);
        }
    }

    private static List<String> readList(String[] values) {
        List<String> list = new ArrayList<>();
        if (values != null) {
            for (String value : values) {
                String cleaned = clean(value);
                if (cleaned != null && !cleaned.isEmpty()) {
                    list.add(cleaned);
                }
            }
        }
        return list;
    }

    private static String clean(String value) {
        return value == null ? null : value.trim();
    }

    private void respondSuccess(HttpServletResponse response, JsonObject body)
            throws IOException {
        JsonObject wrapper = new JsonObject();
        wrapper.addProperty("available", true);
        for (String key : body.keySet()) {
            wrapper.add(key, body.get(key));
        }
        write(response, wrapper);
    }

    private static void write(HttpServletResponse response, JsonObject body)
            throws IOException {
        response.getWriter().print(GSON.toJson(body));
    }

    private static void sendError(HttpServletResponse response, int status, String message)
            throws IOException {
        response.setStatus(status);
        JsonObject body = new JsonObject();
        body.addProperty("available", false);
        body.addProperty("error", message);
        write(response, body);
    }
}