package com.examora.service;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * PRD #29 — konektor Java ke AI &amp; DS service (bagian yang tidak butuh jaringan).
 */
class AiServiceClientTest {

    @Test
    @DisplayName("URL dasar dinormalkan (spasi & garis miring berlebih)")
    void urlDasarDinormalkan() {
        assertEquals("http://ai-service:8000", AiServiceClient.normalizeBaseUrl("http://ai-service:8000"));
        assertEquals("http://ai-service:8000", AiServiceClient.normalizeBaseUrl("http://ai-service:8000/"));
        assertEquals("http://ai-service:8000", AiServiceClient.normalizeBaseUrl("  http://ai-service:8000//  "));
        assertEquals("http://localhost:8000", AiServiceClient.normalizeBaseUrl(null));
        assertEquals("http://localhost:8000", AiServiceClient.normalizeBaseUrl("   "));
    }

    @Test
    @DisplayName("base URL terbaca dari environment/fallback dev")
    void baseUrlTerbaca() {
        String url = AiServiceClient.defaultBaseUrl();
        assertTrue(url.startsWith("http"), "URL harus absolut: " + url);
        assertEquals(AiServiceClient.normalizeBaseUrl(url), url);
    }

    @Test
    @DisplayName("klien dibuat dengan base URL yang diminta")
    void klienMemakaiBaseUrl() {
        AiServiceClient client = new AiServiceClient("http://ai-service:8000/");
        assertEquals("http://ai-service:8000", client.getBaseUrl());
    }

    @Test
    @DisplayName("gradeEssay mengirim POST /api/ai/grade-essay dengan payload yang benar")
    void gradeEssayKirimPayloadSesuaiKontrak() throws Exception {
        AtomicReference<String> capturedBody = new AtomicReference<>();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/api/ai/grade-essay", exchange -> {
            capturedBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] resp = "{\"score\":85,\"confidence\":0.91,\"reason\":\"Jawaban sesuai konsep.\"}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().set("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, resp.length);
            exchange.getResponseBody().write(resp);
            exchange.close();
        });
        server.start();
        try {
            String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
            AiServiceClient client = new AiServiceClient(baseUrl);
            JsonObject result = client.gradeEssay(
                    "Apa itu fotosintesis?",
                    "Proses tumbuhan membuat makanan dengan cahaya matahari.",
                    "Proses pembuatan makanan pada tumbuhan berklorofil.",
                    "IPA",
                    "SD-5"
            );

            assertEquals(85, result.get("score").getAsInt());
            assertEquals("Jawaban sesuai konsep.", result.get("reason").getAsString());

            JsonObject sent = JsonParser.parseString(capturedBody.get()).getAsJsonObject();
            assertEquals("Apa itu fotosintesis?", sent.get("question").getAsString());
            assertEquals("Proses tumbuhan membuat makanan dengan cahaya matahari.", sent.get("student_answer").getAsString());
            assertEquals("Proses pembuatan makanan pada tumbuhan berklorofil.", sent.get("correct_answer").getAsString());
            assertEquals("IPA", sent.get("subject").getAsString());
            assertEquals("SD-5", sent.get("grade_level").getAsString());
        } finally {
            server.stop(0);
        }
    }
}
