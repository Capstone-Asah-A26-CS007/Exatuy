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
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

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

    /**
     * Return deduplicated negative feedback items ordered newest-first with offset pagination.
     */
    public JsonObject getNegativeFeedback(Integer adminUserId, int limit, int offset)
            throws InterruptedException {
        int safeLimit = Math.max(1, Math.min(50, limit));
        int safeOffset = Math.max(0, offset);

        LoadedSource loaded = loadPreferredFeedbacks();
        if (loaded.items.isEmpty()) {
            JsonObject empty = new JsonObject();
            empty.addProperty("available", true);
            empty.addProperty("fallback", false);
            empty.addProperty("source", loaded.tableReady ? "student_feedbacks" : "waiting_student_feedbacks");
            empty.addProperty("studentFeedbacksTableReady", loaded.tableReady);
            empty.addProperty("total", 0);
            empty.addProperty("limit", safeLimit);
            empty.addProperty("offset", safeOffset);
            empty.addProperty("hasMore", false);
            empty.add("items", new JsonArray());
            empty.addProperty("message", loaded.tableReady
                    ? "Belum ada ulasan negatif yang perlu ditindaklanjuti."
                    : "Menunggu data ulasan siswa.");
            return empty;
        }

        ClassificationOutcome outcome = classifyItems(loaded.items, adminUserId);
        List<FeedbackItem> negatives = new ArrayList<>();
        Set<String> seenKeys = new LinkedHashSet<>();

        for (FeedbackItem item : loaded.items) {
            if (!"negatif".equals(item.sentimentLabel)) {
                continue;
            }
            String normAuthor = item.author != null ? item.author.trim().toLowerCase(Locale.ROOT) : "";
            String normText = item.text != null ? item.text.trim().replaceAll("\\s+", " ").toLowerCase(Locale.ROOT) : "";
            if (!seenKeys.add(normAuthor + "|" + normText)) {
                continue;
            }
            negatives.add(item);
        }

        int totalNeg = negatives.size();
        int fromIdx = Math.min(safeOffset, totalNeg);
        int toIdx = Math.min(fromIdx + safeLimit, totalNeg);

        JsonArray pageItems = new JsonArray();
        for (int i = fromIdx; i < toIdx; i++) {
            pageItems.add(toJsonRow(negatives.get(i)));
        }

        JsonObject out = new JsonObject();
        out.addProperty("available", !outcome.aiFallback);
        out.addProperty("fallback", outcome.aiFallback);
        out.addProperty("source", loaded.source);
        out.addProperty("studentFeedbacksTableReady", loaded.tableReady);
        out.addProperty("total", totalNeg);
        out.addProperty("limit", safeLimit);
        out.addProperty("offset", safeOffset);
        out.addProperty("hasMore", toIdx < totalNeg);
        out.add("items", pageItems);
        return out;
    }

    private LoadedSource loadPreferredFeedbacks() {
        FeedbackBatch feedbackBatch = feedbackLoader.load();
        if (feedbackBatch.tableExists && !feedbackBatch.items.isEmpty()) {
            return new LoadedSource(feedbackBatch.items, "student_feedbacks", true);
        }
        List<FeedbackItem> testimonialItems = loadTestimonials();
        if (!testimonialItems.isEmpty()) {
            return new LoadedSource(testimonialItems, "testimonials", feedbackBatch.tableExists);
        }
        return new LoadedSource(new ArrayList<>(),
                feedbackBatch.tableExists ? "student_feedbacks" : "waiting_student_feedbacks",
                feedbackBatch.tableExists);
    }

    private ClassificationOutcome classifyItems(List<FeedbackItem> items, Integer adminUserId)
            throws InterruptedException {
        List<Integer> needsAiIdx = new ArrayList<>();
        List<String> needsAiTexts = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) {
            FeedbackItem item = items.get(i);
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
        } else if (needsAiTexts.isEmpty() && !items.isEmpty()) {
            aiClassified = true;
        }

        for (FeedbackItem item : items) {
            String label = normalizeLabel(item.sentimentLabel);
            if (label == null) {
                label = item.rating >= 4 ? "positif" : "negatif";
                item.sentimentLabel = label;
            }
        }
        return new ClassificationOutcome(aiClassified && !aiFallback, aiFallback);
    }

    private static JsonObject toJsonRow(FeedbackItem item) {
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
        return row;
    }

    private JsonObject buildResponse(List<FeedbackItem> items, String source,
                                     boolean feedbacksTableReady, Integer adminUserId)
            throws InterruptedException {
        int total = items.size();
        double ratingSum = 0;
        int ratingCount = 0;
        for (FeedbackItem item : items) {
            if (item.rating > 0) {
                ratingSum += item.rating;
                ratingCount++;
            }
        }

        ClassificationOutcome outcome = classifyItems(items, adminUserId);
        int positif = 0;
        int negatif = 0;
        for (FeedbackItem item : items) {
            if ("positif".equals(item.sentimentLabel)) {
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
            recent.add(toJsonRow(items.get(i)));
        }

        JsonObject out = new JsonObject();
        out.addProperty("available", !outcome.aiFallback);
        out.addProperty("fallback", outcome.aiFallback);
        out.addProperty("hasData", true);
        out.addProperty("source", source);
        out.addProperty("studentFeedbacksTableReady", feedbacksTableReady);
        out.addProperty("total", total);
        out.addProperty("positif", positif);
        out.addProperty("negatif", negatif);
        out.addProperty("positifPercent", posPct);
        out.addProperty("negatifPercent", negPct);
        out.addProperty("avgRating", avgRating);
        out.addProperty("aiClassified", outcome.aiClassified);
        out.add("recent", recent);
        return out;
    }

    private static class LoadedSource {
        final List<FeedbackItem> items;
        final String source;
        final boolean tableReady;

        LoadedSource(List<FeedbackItem> items, String source, boolean tableReady) {
            this.items = items;
            this.source = source;
            this.tableReady = tableReady;
        }
    }

    private static class ClassificationOutcome {
        final boolean aiClassified;
        final boolean aiFallback;

        ClassificationOutcome(boolean aiClassified, boolean aiFallback) {
            this.aiClassified = aiClassified;
            this.aiFallback = aiFallback;
        }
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
