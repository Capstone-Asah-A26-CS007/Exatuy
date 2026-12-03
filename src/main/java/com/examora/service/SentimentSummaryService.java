package com.examora.service;

import com.examora.dao.TestimonialDAO;
import com.examora.model.Testimonial;
import com.examora.util.DBUtil;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

/**
 * Mengagregasi ringkasan sentimen ulasan siswa untuk dashboard pengajar.
 *
 * <p>Urutan sumber data:</p>
 * <ol>
 *   <li>Tabel {@code student_feedbacks} (PRD #5/#30 dari Andrian) bila sudah
 *       tersedia dan berisi data.</li>
 *   <li>Fallback ke tabel {@code testimonials} yang sudah berjalan + klasifikasi
 *       sentimen via {@link AiServiceClient#sentiment(List, Integer)}.</li>
 * </ol>
 */
public class SentimentSummaryService {

    private final AiServiceClient ai;
    private final TestimonialDAO testimonialDAO;
    private final FeedbackLoader feedbackLoader;

    public SentimentSummaryService(AiServiceClient ai) {
        this(ai, new TestimonialDAO(), SentimentSummaryService::loadStudentFeedbacksFromDb);
    }

    SentimentSummaryService(AiServiceClient ai, TestimonialDAO testimonialDAO, FeedbackLoader feedbackLoader) {
        this.ai = ai;
        this.testimonialDAO = testimonialDAO;
        this.feedbackLoader = feedbackLoader;
    }

    public JsonObject getSummary(Integer adminUserId) throws InterruptedException {
        FeedbackBatch feedbackBatch = feedbackLoader.load();
        if (feedbackBatch.tableExists && !feedbackBatch.items.isEmpty()) {
            return buildResponse(feedbackBatch.items, "student_feedbacks", true, adminUserId);
        }

        List<FeedbackItem> testimonialItems = loadTestimonials();
        if (!testimonialItems.isEmpty()) {
            return buildResponse(testimonialItems, "testimonials", feedbackBatch.tableExists, adminUserId);
        }

        JsonObject empty = new JsonObject();
        empty.addProperty("available", true);
        empty.addProperty("hasData", false);
        empty.addProperty("source", feedbackBatch.tableExists ? "student_feedbacks" : "waiting_student_feedbacks");
        empty.addProperty("studentFeedbacksTableReady", feedbackBatch.tableExists);
        empty.addProperty("total", 0);
        empty.addProperty("positif", 0);
        empty.addProperty("negatif", 0);
        empty.addProperty("positifPercent", 0.0);
        empty.addProperty("negatifPercent", 0.0);
        empty.addProperty("avgRating", 0.0);
        empty.addProperty("aiClassified", false);
        empty.add("recent", new JsonArray());
        empty.addProperty("message", feedbackBatch.tableExists
                ? "Belum ada ulasan siswa yang masuk."
                : "Menunggu data ulasan siswa (tabel student_feedbacks / testimoni masih kosong).");
        return empty;
    }

    private JsonObject buildResponse(List<FeedbackItem> items, String source,
                                     boolean feedbacksTableReady, Integer adminUserId)
            throws InterruptedException {
        int total = items.size();
        double ratingSum = 0;
        int ratingCount = 0;
        List<Integer> needsAiIdx = new ArrayList<>();
        List<String> needsAiTexts = new ArrayList<>();

        for (int i = 0; i < items.size(); i++) {
            FeedbackItem item = items.get(i);
            if (item.rating > 0) {
                ratingSum += item.rating;
                ratingCount++;
            }
            if ((item.sentimentLabel == null || item.sentimentLabel.isBlank())
                    && item.text != null && !item.text.isBlank()
                    && needsAiTexts.size() < 50) {
                needsAiIdx.add(i);
                needsAiTexts.add(item.text);
            }
        }

        boolean aiClassified = false;
        boolean aiFallback = false;
        if (!needsAiTexts.isEmpty() && ai != null) {
            try {
                JsonObject aiRes = ai.sentiment(needsAiTexts, adminUserId);
                if (aiRes != null && aiRes.has("results") && aiRes.get("results").isJsonArray()) {
                    JsonArray results = aiRes.getAsJsonArray("results");
                    int count = Math.min(results.size(), needsAiIdx.size());
                    for (int j = 0; j < count; j++) {
                        JsonObject r = results.get(j).getAsJsonObject();
                        FeedbackItem target = items.get(needsAiIdx.get(j));
                        if (r.has("label")) {
                            target.sentimentLabel = normalizeLabel(r.get("label").getAsString());
                        }
                        if (r.has("confidence")) {
                            target.confidence = r.get("confidence").getAsDouble();
                        }
                    }
                    aiClassified = true;
                }
            } catch (IOException e) {
                aiFallback = true;
            }
        } else if (needsAiTexts.isEmpty() && total > 0) {
            aiClassified = true;
        }

        int positif = 0;
        int negatif = 0;
        for (FeedbackItem item : items) {
            String label = normalizeLabel(item.sentimentLabel);
            if (label == null) {
                // Fallback deterministik berdasarkan rating bintang bila AI offline
                label = item.rating >= 4 ? "positif" : "negatif";
                item.sentimentLabel = label;
            }
            if ("positif".equals(label)) {
                positif++;
            } else {
                negatif++;
            }
        }

        double posPct = total > 0 ? Math.round((positif * 1000.0) / total) / 10.0 : 0.0;
        double negPct = total > 0 ? Math.round((negatif * 1000.0) / total) / 10.0 : 0.0;
        double avgRating = ratingCount > 0 ? Math.round((ratingSum * 100.0) / ratingCount) / 100.0 : 0.0;

        JsonArray recent = new JsonArray();
        int limit = Math.min(items.size(), 8);
        for (int i = 0; i < limit; i++) {
            FeedbackItem item = items.get(i);
            JsonObject row = new JsonObject();
            row.addProperty("rating", item.rating);
            row.addProperty("text", item.text != null ? item.text : "");
            row.addProperty("label", item.sentimentLabel);
            if (item.confidence != null) {
                row.addProperty("confidence", item.confidence);
            }
            if (item.author != null) {
                row.addProperty("author", item.author);
            }
            if (item.createdAt != null) {
                row.addProperty("createdAt", item.createdAt);
            }
            recent.add(row);
        }

        JsonObject out = new JsonObject();
        out.addProperty("available", !aiFallback);
        out.addProperty("fallback", aiFallback);
        out.addProperty("hasData", true);
        out.addProperty("source", source);
        out.addProperty("studentFeedbacksTableReady", feedbacksTableReady);
        out.addProperty("total", total);
        out.addProperty("positif", positif);
        out.addProperty("negatif", negatif);
        out.addProperty("positifPercent", posPct);
        out.addProperty("negatifPercent", negPct);
        out.addProperty("avgRating", avgRating);
        out.addProperty("aiClassified", aiClassified && !aiFallback);
        out.add("recent", recent);
        return out;
    }

    private List<FeedbackItem> loadTestimonials() {
        List<FeedbackItem> list = new ArrayList<>();
        try {
            List<Testimonial> testimonials = testimonialDAO.findAll();
            if (testimonials != null) {
                for (Testimonial t : testimonials) {
                    FeedbackItem item = new FeedbackItem();
                    item.rating = t.getRating();
                    item.text = t.getContent();
                    item.author = t.getUserName();
                    item.createdAt = t.getCreatedAt() != null ? t.getCreatedAt().toString() : null;
                    list.add(item);
                }
            }
        } catch (SQLException ignored) {
            // Abaikan bila DB/tabel belum tersedia
        }
        return list;
    }

    private static FeedbackBatch loadStudentFeedbacksFromDb() {
        FeedbackBatch batch = new FeedbackBatch();
        String sql = "SELECT sf.star_rating, sf.feedback_text, sf.sentiment_label, sf.created_at, u.name AS student_name "
                + "FROM student_feedbacks sf "
                + "LEFT JOIN users u ON sf.student_id = u.id "
                + "ORDER BY sf.created_at DESC LIMIT 100";
        try (Connection conn = DBUtil.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
            batch.tableExists = true;
            while (rs.next()) {
                FeedbackItem item = new FeedbackItem();
                item.rating = rs.getInt("star_rating");
                item.text = rs.getString("feedback_text");
                item.sentimentLabel = normalizeLabel(rs.getString("sentiment_label"));
                item.author = rs.getString("student_name");
                Timestamp ts = rs.getTimestamp("created_at");
                item.createdAt = ts != null ? ts.toString() : null;
                batch.items.add(item);
            }
        } catch (SQLException e) {
            // Tabel student_feedbacks milik Andrian (#23) belum dimigrasi — fallback halus
            batch.tableExists = false;
        }
        return batch;
    }

    private static String normalizeLabel(String raw) {
        if (raw == null) return null;
        String low = raw.trim().toLowerCase();
        if ("positif".equals(low) || "positive".equals(low)) return "positif";
        if ("negatif".equals(low) || "negative".equals(low)) return "negatif";
        return null;
    }

    @FunctionalInterface
    interface FeedbackLoader {
        FeedbackBatch load();
    }

    static class FeedbackBatch {
        boolean tableExists = false;
        List<FeedbackItem> items = new ArrayList<>();
    }

    static class FeedbackItem {
        int rating;
        String text;
        String sentimentLabel;
        Double confidence;
        String author;
        String createdAt;
    }
}
