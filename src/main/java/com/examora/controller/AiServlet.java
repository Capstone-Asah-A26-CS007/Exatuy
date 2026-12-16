package com.examora.controller;

import com.examora.model.User;
import com.examora.service.AiServiceClient;
import com.examora.service.SentimentSummaryService;
import com.examora.util.AnalyticsDatasetValidator;
import com.examora.util.ValidationUtil;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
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
 * Aksi POST:
 * <ul>
 *   <li>{@code explain} — pembahasan soal ramah anak (item #1)</li>
 *   <li>{@code chat} — chatbot intent routing (item #2)</li>
 *   <li>{@code sentiment} — label sentimen teks ulasan (item #4)</li>
 *   <li>{@code uploadAnalytics} — validasi &amp; unggah dataset CSV/JSON ke DS (khusus admin)</li>
 *   <li>{@code analytics} / {@code sentimentSummary} — (GET atau POST, khusus admin)</li>
 * </ul>
 */
@WebServlet("/AiServlet")
@MultipartConfig(
        fileSizeThreshold = 1024 * 1024,
        maxFileSize = 5 * 1024 * 1024,
        maxRequestSize = 6 * 1024 * 1024
)
public class AiServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(AiServlet.class.getName());
    private static final Gson GSON = new Gson();
    private static final String FALLBACK_EXPLAIN =
            "Tutor AI sedang tidak dapat dihubungi. Coba lagi sebentar lagi, "
            + "atau tanyakan langsung ke pengajarmu.";
    private static final String FALLBACK_CHAT =
            "Maaf, asisten AI sedang tidak tersedia. Silakan coba lagi nanti.";
    private static final String FALLBACK_ANALYTICS =
            "Layanan analitik DS sedang tidak dapat dihubungi. Pastikan container ai-service aktif.";

    private final AiServiceClient ai;
    private final SentimentSummaryService sentimentSummaryService;

    public AiServlet() {
        this(new AiServiceClient());
    }

    AiServlet(AiServiceClient ai) {
        this(ai, new SentimentSummaryService(ai));
    }

    AiServlet(AiServiceClient ai, SentimentSummaryService sentimentSummaryService) {
        this.ai = ai;
        this.sentimentSummaryService = sentimentSummaryService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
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
            if ("analytics".equals(action)) {
                if (!requireAdmin(user, response)) return;
                handleAnalytics(request, response);
            } else if ("sentimentSummary".equals(action)) {
                if (!requireAdmin(user, response)) return;
                handleSentimentSummary(response, user);
            } else if ("negativeFeedback".equals(action)) {
                if (!requireAdmin(user, response)) return;
                handleNegativeFeedback(request, response, user);
            } else {
                sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                        "Aksi GET tidak dikenal: " + action);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.log(Level.WARNING, "Permintaan AI GET diinterupsi", e);
            sendError(response, HttpServletResponse.SC_INTERNAL_SERVER_ERROR,
                    "Permintaan dibatalkan. Silakan coba lagi.");
        }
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
            } else if ("analytics".equals(action)) {
                if (!requireAdmin(user, response)) return;
                handleAnalytics(request, response);
            } else if ("sentimentSummary".equals(action)) {
                if (!requireAdmin(user, response)) return;
                handleSentimentSummary(response, user);
            } else if ("negativeFeedback".equals(action)) {
                if (!requireAdmin(user, response)) return;
                handleNegativeFeedback(request, response, user);
            } else if ("uploadAnalytics".equals(action)) {
                if (!requireAdmin(user, response)) return;
                handleUploadAnalytics(request, response);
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

    private boolean requireAdmin(User user, HttpServletResponse response) throws IOException {
        if (!user.isAdmin()) {
            sendError(response, HttpServletResponse.SC_FORBIDDEN,
                    "Akses khusus pengajar/admin.");
            return false;
        }
        return true;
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
        if (gradeLevel == null || gradeLevel.isEmpty()) {
            gradeLevel = clean(user.getGradeLevel());
        }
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

    private void handleAnalytics(HttpServletRequest request, HttpServletResponse response)
            throws IOException, InterruptedException {
        String gradeLevel = clean(request.getParameter("gradeLevel"));
        Integer topNParam = ValidationUtil.parseIntegerSafe(request.getParameter("topN"), 20);
        int topN = Math.max(1, Math.min(50, topNParam != null ? topNParam : 20));

        try {
            JsonObject result = ai.analytics(gradeLevel, topN);
            respondSuccess(response, result);
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "DS analytics gagal: " + e.getMessage());
            JsonObject fallback = new JsonObject();
            fallback.addProperty("available", false);
            fallback.addProperty("fallback", true);
            fallback.addProperty("message", FALLBACK_ANALYTICS);
            fallback.add("hardest_topics", new JsonArray());
            fallback.add("at_risk_students", new JsonArray());
            fallback.add("model_comparison", new JsonArray());
            fallback.add("recommendations", new JsonArray());
            write(response, fallback);
        }
    }

    private void handleSentimentSummary(HttpServletResponse response, User user)
            throws IOException, InterruptedException {
        JsonObject summary = sentimentSummaryService.getSummary(user.getId());
        write(response, summary);
    }

    // Call upstream negative-feedback endpoint first, then fall back to SentimentSummaryService.
    private void handleNegativeFeedback(HttpServletRequest request, HttpServletResponse response, User user)
            throws IOException, InterruptedException {
        Integer limitParam = ValidationUtil.parseIntegerSafe(request.getParameter("limit"), 5);
        Integer offsetParam = ValidationUtil.parseIntegerSafe(request.getParameter("offset"), 0);
        int limit = Math.max(1, Math.min(50, limitParam != null ? limitParam : 5));
        int offset = Math.max(0, offsetParam != null ? offsetParam : 0);

        try {
            JsonObject upstream = ai.negativeFeedback(limit, offset);
            if (upstream != null && upstream.has("items") && upstream.get("items").isJsonArray()) {
                respondSuccess(response, upstream);
                return;
            }
        } catch (IOException e) {
            LOGGER.log(Level.FINE, "Upstream negative-feedback unreachable, using DB fallback: " + e.getMessage());
        }

        JsonObject fallback = sentimentSummaryService.getNegativeFeedback(user.getId(), limit, offset);
        write(response, fallback);
    }

    private void handleUploadAnalytics(HttpServletRequest request, HttpServletResponse response)
            throws IOException, ServletException, InterruptedException {
        String fileName = null;
        String contentType = null;
        byte[] bytes = null;

        Part filePart = null;
        try {
            if (request.getContentType() != null
                    && request.getContentType().toLowerCase().startsWith("multipart/")) {
                filePart = request.getPart("datasetFile");
                if (filePart == null) {
                    filePart = request.getPart("file");
                }
            }
        } catch (IllegalStateException e) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                    "Ukuran berkas melebihi batas maksimal 5 MB.");
            return;
        }

        if (filePart != null && filePart.getSize() > 0) {
            fileName = extractFileName(filePart);
            contentType = filePart.getContentType();
            try (InputStream in = filePart.getInputStream()) {
                bytes = in.readAllBytes();
            }
        } else {
            String rawContent = request.getParameter("datasetContent");
            String rawName = clean(request.getParameter("fileName"));
            if (rawContent != null && !rawContent.isBlank()) {
                fileName = (rawName != null && !rawName.isEmpty()) ? rawName : "dataset.csv";
                bytes = rawContent.getBytes(StandardCharsets.UTF_8);
            }
        }

        if (bytes == null || bytes.length == 0) {
            sendError(response, HttpServletResponse.SC_BAD_REQUEST,
                    "Pilih berkas CSV atau JSON terlebih dahulu.");
            return;
        }

        AnalyticsDatasetValidator.ValidationSummary validation =
                AnalyticsDatasetValidator.validate(fileName, bytes);
        if (!validation.isValid()) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            JsonObject err = new JsonObject();
            err.addProperty("available", true);
            err.addProperty("valid", false);
            err.addProperty("uploaded", false);
            err.addProperty("error", validation.getError());
            write(response, err);
            return;
        }

        try {
            JsonObject upstream = ai.uploadAnalyticsDataset(fileName, bytes, contentType);
            JsonObject out = new JsonObject();
            out.addProperty("available", true);
            out.addProperty("fallback", false);
            out.addProperty("valid", true);
            out.addProperty("uploaded", true);
            out.add("localSummary", validation.toJson());
            if (upstream != null) {
                for (String key : upstream.keySet()) {
                    out.add(key, upstream.get(key));
                }
            }
            if (!out.has("message")) {
                out.addProperty("message", "Dataset berhasil divalidasi dan diunggah ke layanan DS ("
                        + validation.getRowCount() + " baris).");
            }
            write(response, out);
        } catch (AiServiceClient.AiHttpException e) {
            int code = e.getStatusCode();
            if (code == 400 || code == 422) {
                String detail = extractErrorMessage(e.getResponseBody(), e.getMessage());
                response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                JsonObject err = new JsonObject();
                err.addProperty("available", true);
                err.addProperty("valid", false);
                err.addProperty("uploaded", false);
                err.addProperty("error", detail);
                write(response, err);
                return;
            }
            LOGGER.log(Level.WARNING, "DS upload HTTP " + code + ": " + e.getMessage());
            JsonObject fallback = new JsonObject();
            fallback.addProperty("available", false);
            fallback.addProperty("fallback", true);
            fallback.addProperty("valid", true);
            fallback.addProperty("uploaded", false);
            fallback.addProperty("endpointReady", !(code == 404 || code == 405 || code == 501));
            fallback.add("localSummary", validation.toJson());
            fallback.addProperty("message",
                    (code == 404 || code == 405 || code == 501)
                            ? "Endpoint POST /api/ds/upload di layanan DS belum aktif. "
                            + "Validasi skema lokal lulus (" + validation.getRowCount() + " baris siap diunggah)."
                            : "Layanan DS sedang mengalami gangguan sementara. Validasi skema lokal lulus ("
                            + validation.getRowCount() + " baris).");
            write(response, fallback);
        } catch (IOException e) {
            LOGGER.log(Level.WARNING, "DS upload gagal dihubungi: " + e.getMessage());
            JsonObject fallback = new JsonObject();
            fallback.addProperty("available", false);
            fallback.addProperty("fallback", true);
            fallback.addProperty("valid", true);
            fallback.addProperty("uploaded", false);
            fallback.addProperty("endpointReady", false);
            fallback.add("localSummary", validation.toJson());
            fallback.addProperty("message",
                    "Layanan DS sedang tidak dapat dihubungi. Validasi skema lokal lulus ("
                    + validation.getRowCount() + " baris siap diunggah saat layanan aktif).");
            write(response, fallback);
        }
    }

    private static String extractFileName(Part part) {
        String submitted = part.getSubmittedFileName();
        if (submitted != null && !submitted.isBlank()) {
            int slash = Math.max(submitted.lastIndexOf('/'), submitted.lastIndexOf('\\'));
            return slash >= 0 ? submitted.substring(slash + 1) : submitted;
        }
        return "dataset.csv";
    }

    private static String extractErrorMessage(String rawBody, String fallbackMsg) {
        if (rawBody != null && !rawBody.isBlank()) {
            try {
                JsonObject obj = JsonParser.parseString(rawBody).getAsJsonObject();
                if (obj.has("detail") && obj.get("detail").isJsonPrimitive()) {
                    return obj.get("detail").getAsString();
                }
                if (obj.has("error") && obj.get("error").isJsonPrimitive()) {
                    return obj.get("error").getAsString();
                }
                if (obj.has("message") && obj.get("message").isJsonPrimitive()) {
                    return obj.get("message").getAsString();
                }
            } catch (Exception ignored) {
                // bukan JSON -> pakai fallback
            }
        }
        return fallbackMsg != null ? fallbackMsg : "Format dataset ditolak layanan DS.";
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
        if (body != null) {
            if (!body.has("fallback")) {
                wrapper.addProperty("fallback", false);
            }
            for (String key : body.keySet()) {
                wrapper.add(key, body.get(key));
            }
        } else {
            wrapper.addProperty("fallback", false);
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
