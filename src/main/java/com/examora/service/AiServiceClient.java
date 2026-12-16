package com.examora.service;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Klien HTTP dari aplikasi Java Exatuy ke AI &amp; DS microservice (FastAPI).
 *
 * PRD #29 (arsitektur hybrid) &amp; #28 (pemetaan role): satu-satunya pintu resmi
 * untuk memanggil endpoint AI dari sisi Java, sehingga konektor tidak tersebar
 * di banyak servlet.
 *
 * Konfigurasi (environment variable):
 * <ul>
 *   <li>{@code AI_SERVICE_BASE_URL} — default {@code http://localhost:8000}</li>
 *   <li>{@code AI_SERVICE_TIMEOUT_SECONDS} — default 10 detik</li>
 * </ul>
 *
 * Klien ini sengaja "fail-soft": kegagalan jaringan dilempar sebagai IOException
 * agar pemanggil dapat menampilkan fallback, bukan membuat halaman 500.
 */
public class AiServiceClient {

    private static final String DEFAULT_BASE_URL = "http://localhost:8000";
    private static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(
            Long.parseLong(System.getenv().getOrDefault("AI_SERVICE_TIMEOUT_SECONDS", "10")));
    private static final Duration HEALTH_TIMEOUT = Duration.ofSeconds(3);

    private final String baseUrl;
    private final Duration timeout;
    private final HttpClient http;
    private final Gson gson;

    public AiServiceClient() {
        this(defaultBaseUrl());
    }

    public AiServiceClient(String baseUrl) {
        this(baseUrl, DEFAULT_TIMEOUT);
    }

    public AiServiceClient(String baseUrl, Duration timeout) {
        this.baseUrl = normalizeBaseUrl(baseUrl);
        this.timeout = timeout;
        // WAJIB HTTP/1.1 untuk panggilan cleartext ke AI service (uvicorn/httptools).
        // Dengan versi default (HTTP/2 / h2c upgrade) uvicorn menerima request
        // POST tanpa body sehingga FastAPI menjawab 422 "Field required: body".
        // Terbukti lewat probe di dalam container: default -> 422, HTTP_1_1 -> 200.
        this.http = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(3))
                .build();
        this.gson = new Gson();
    }

    /** URL service AI dari environment (fallback ke localhost untuk dev). */
    public static String defaultBaseUrl() {
        return System.getenv().getOrDefault("AI_SERVICE_BASE_URL", DEFAULT_BASE_URL);
    }

    /** Buang garis miring di akhir agar penggabungan path konsisten. */
    public static String normalizeBaseUrl(String url) {
        if (url == null || url.isBlank()) {
            return DEFAULT_BASE_URL;
        }
        String trimmed = url.trim();
        while (trimmed.endsWith("/")) {
            trimmed = trimmed.substring(0, trimmed.length() - 1);
        }
        return trimmed;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    /**
     * Health-check service AI (dipakai HealthServlet).
     * Mengembalikan null bila service tidak dapat dihubungi.
     */
    public JsonObject health() {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/health"))
                    .timeout(HEALTH_TIMEOUT)
                    .GET()
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return null;
            }
            return JsonParser.parseString(response.body()).getAsJsonObject();
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * POST /api/ai/chat — klasifikasi intent + routing (item #2).
     *
     * @param exatuyRole role internal aplikasi; dikonversi lewat {@link com.examora.util.RoleMapper}
     */
    public JsonObject chat(String message, Integer userId, String exatuyRole, String gradeLevel)
            throws IOException, InterruptedException {
        JsonObject body = new JsonObject();
        body.addProperty("message", message);
        body.addProperty("role", com.examora.util.RoleMapper.toAiRole(exatuyRole));
        if (userId != null) {
            body.addProperty("user_id", userId);
        }
        if (gradeLevel != null && !gradeLevel.isBlank()) {
            body.addProperty("grade_level", gradeLevel);
        }
        return post("/api/ai/chat", body);
    }

    /**
     * POST /api/ai/explain — pembahasan soal ramah anak (item #1).
     */
    public JsonObject explain(String question, List<String> options, String studentAnswer,
                              String correctAnswer, String subject, String gradeLevel)
            throws IOException, InterruptedException {
        JsonObject body = new JsonObject();
        body.addProperty("question", question);
        if (options != null && !options.isEmpty()) {
            var arr = new com.google.gson.JsonArray();
            options.forEach(arr::add);
            body.add("options", arr);
        }
        if (studentAnswer != null) {
            body.addProperty("student_answer", studentAnswer);
        }
        if (correctAnswer != null) {
            body.addProperty("correct_answer", correctAnswer);
        }
        if (subject != null) {
            body.addProperty("subject", subject);
        }
        if (gradeLevel != null) {
            body.addProperty("grade_level", gradeLevel);
        }
        return post("/api/ai/explain", body);
    }

    /**
     * POST /api/ai/grade-essay — penilaian jawaban esai berbasis AI.
     */
    public JsonObject gradeEssay(String question, String studentAnswer, String correctAnswer,
                                 String subject, String gradeLevel)
            throws IOException, InterruptedException {
        JsonObject body = new JsonObject();
        if (question != null) {
            body.addProperty("question", question);
        }
        body.addProperty("student_answer", studentAnswer != null ? studentAnswer : "");
        body.addProperty("correct_answer", correctAnswer != null ? correctAnswer : "");
        if (subject != null && !subject.isBlank()) {
            body.addProperty("subject", subject);
        }
        if (gradeLevel != null && !gradeLevel.isBlank()) {
            body.addProperty("grade_level", gradeLevel);
        }
        return post("/api/ai/grade-essay", body);
    }

    /**
     * POST /api/ai/sentiment — label sentimen ulasan siswa (item #4).
     */
    public JsonObject sentiment(List<String> texts, Integer studentId)
            throws IOException, InterruptedException {
        JsonObject body = new JsonObject();
        var arr = new com.google.gson.JsonArray();
        List<String> safe = texts != null ? texts : new ArrayList<>();
        safe.forEach(arr::add);
        body.add("texts", arr);
        if (studentId != null) {
            body.addProperty("student_id", studentId);
        }
        return post("/api/ai/sentiment", body);
    }

    /**
     * GET /api/ds/analytics — analitik &amp; prediksi siswa berisiko (item #7).
     */
    public JsonObject analytics(String gradeLevel, int topN) throws IOException, InterruptedException {
        StringBuilder path = new StringBuilder("/api/ds/analytics?top_n=").append(Math.max(1, topN));
        if (gradeLevel != null && !gradeLevel.isBlank()) {
            path.append("&grade_level=").append(java.net.URLEncoder.encode(gradeLevel,
                    java.nio.charset.StandardCharsets.UTF_8));
        }
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .timeout(timeout)
                .GET()
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        return parseBody(response);
    }

    /**
     * GET /api/ai/sentiment/negative-feedback returns newest negative reviews for follow-up.
     */
    public JsonObject negativeFeedback(int limit, int offset) throws IOException, InterruptedException {
        int safeLimit = Math.max(1, Math.min(100, limit));
        int safeOffset = Math.max(0, offset);
        String path = "/api/ai/sentiment/negative-feedback?limit=" + safeLimit + "&offset=" + safeOffset;
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .timeout(timeout)
                .GET()
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        return parseBody(response);
    }

    /**
     * POST /api/ds/upload — unggah pembaruan dataset CSV/JSON analitik DS (FR-006).
     */
    public JsonObject uploadAnalyticsDataset(String fileName, byte[] fileBytes, String contentType)
            throws IOException, InterruptedException {
        String safeName = (fileName == null || fileName.isBlank()) ? "dataset.csv"
                : fileName.replaceAll("[^a-zA-Z0-9._-]", "_");
        String safeType = (contentType == null || contentType.isBlank())
                ? (safeName.toLowerCase().endsWith(".json") ? "application/json" : "text/csv")
                : contentType;

        String boundary = "----ExatuyBoundary" + UUID.randomUUID().toString().replace("-", "");
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        String partHeader = "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"file\"; filename=\"" + safeName + "\"\r\n"
                + "Content-Type: " + safeType + "\r\n\r\n";
        baos.write(partHeader.getBytes(StandardCharsets.UTF_8));
        baos.write(fileBytes != null ? fileBytes : new byte[0]);
        baos.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + "/api/ds/upload"))
                .timeout(timeout)
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofByteArray(baos.toByteArray()))
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        return parseBody(response);
    }

    private JsonObject post(String path, JsonObject body) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .timeout(timeout)
                .header("Content-Type", "application/json; charset=UTF-8")
                .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(body)))
                .build();
        HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
        return parseBody(response);
    }

    private JsonObject parseBody(HttpResponse<String> response) throws IOException {
        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new AiHttpException(response.statusCode(), truncate(response.body()),
                    "AI service menjawab HTTP " + response.statusCode()
                    + ": " + truncate(response.body()));
        }
        return JsonParser.parseString(response.body()).getAsJsonObject();
    }

    /**
     * Exception ketika AI service menjawab status non-2xx (subkelas IOException
     * agar pemanggil fail-soft yang sudah ada tetap kompatibel).
     */
    public static class AiHttpException extends IOException {
        private final int statusCode;
        private final String responseBody;

        public AiHttpException(int statusCode, String responseBody, String message) {
            super(message);
            this.statusCode = statusCode;
            this.responseBody = responseBody;
        }

        public int getStatusCode() {
            return statusCode;
        }

        public String getResponseBody() {
            return responseBody;
        }
    }

    private static String truncate(String value) {
        if (value == null) {
            return "";
        }
        return value.length() <= 300 ? value : value.substring(0, 300) + "...";
    }
}
