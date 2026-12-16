package com.examora.service;

import com.examora.dao.TestimonialDAO;
import com.examora.model.Testimonial;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.*;

class SentimentSummaryServiceTest {

    @Test
    void usesStudentFeedbacksTableWhenPresent() throws Exception {
        AiServiceClient ai = mock(AiServiceClient.class);
        TestimonialDAO testimonialDAO = mock(TestimonialDAO.class);

        SentimentSummaryService.FeedbackBatch batch = new SentimentSummaryService.FeedbackBatch();
        batch.tableExists = true;
        SentimentSummaryService.FeedbackItem item1 = new SentimentSummaryService.FeedbackItem();
        item1.rating = 5;
        item1.text = "Pembahasan mudah dipahami";
        item1.sentimentLabel = "positif";
        SentimentSummaryService.FeedbackItem item2 = new SentimentSummaryService.FeedbackItem();
        item2.rating = 2;
        item2.text = "Soalnya terlalu sulit";
        item2.sentimentLabel = "negatif";
        batch.items.addAll(List.of(item1, item2));

        SentimentSummaryService service = new SentimentSummaryService(ai, testimonialDAO, () -> batch);
        JsonObject out = service.getSummary(1);

        assertTrue(out.get("hasData").getAsBoolean());
        assertEquals("student_feedbacks", out.get("source").getAsString());
        assertEquals(2, out.get("total").getAsInt());
        assertEquals(1, out.get("positif").getAsInt());
        assertEquals(1, out.get("negatif").getAsInt());
        assertEquals(3.5, out.get("avgRating").getAsDouble());
        verifyNoInteractions(ai);
    }

    @Test
    void fallsBackToTestimonialsAndAiSentimentWhenStudentFeedbacksMissing() throws Exception {
        AiServiceClient ai = mock(AiServiceClient.class);
        TestimonialDAO testimonialDAO = mock(TestimonialDAO.class);

        Testimonial t = new Testimonial();
        t.setUserName("Siswa Demo");
        t.setRating(5);
        t.setContent("Kakak tutor sangat ramah");
        when(testimonialDAO.findAll()).thenReturn(List.of(t));

        JsonObject aiResult = new JsonObject();
        JsonArray results = new JsonArray();
        JsonObject row = new JsonObject();
        row.addProperty("label", "positif");
        row.addProperty("confidence", 0.94);
        results.add(row);
        aiResult.add("results", results);
        when(ai.sentiment(anyList(), anyInt())).thenReturn(aiResult);

        SentimentSummaryService.FeedbackBatch missing = new SentimentSummaryService.FeedbackBatch();
        missing.tableExists = false;

        SentimentSummaryService service = new SentimentSummaryService(ai, testimonialDAO, () -> missing);
        JsonObject out = service.getSummary(1);

        assertTrue(out.get("hasData").getAsBoolean());
        assertEquals("testimonials", out.get("source").getAsString());
        assertFalse(out.get("studentFeedbacksTableReady").getAsBoolean());
        assertTrue(out.get("aiClassified").getAsBoolean());
        assertEquals(100.0, out.get("positifPercent").getAsDouble());
    }

    @Test
    void fallsBackGracefullyWhenAiServiceDown() throws Exception {
        AiServiceClient ai = mock(AiServiceClient.class);
        TestimonialDAO testimonialDAO = mock(TestimonialDAO.class);

        Testimonial t = new Testimonial();
        t.setUserName("Siswa Demo");
        t.setRating(2);
        t.setContent("Masih bingung");
        when(testimonialDAO.findAll()).thenReturn(List.of(t));
        when(ai.sentiment(anyList(), anyInt())).thenThrow(new IOException("offline"));

        SentimentSummaryService.FeedbackBatch missing = new SentimentSummaryService.FeedbackBatch();
        SentimentSummaryService service = new SentimentSummaryService(ai, testimonialDAO, () -> missing);
        JsonObject out = service.getSummary(1);

        assertTrue(out.get("hasData").getAsBoolean());
        assertTrue(out.get("fallback").getAsBoolean());
        assertEquals(1, out.get("negatif").getAsInt());
    }

    @Test
    void returnsWaitingStateWhenNoReviewsExist() throws Exception {
        AiServiceClient ai = mock(AiServiceClient.class);
        TestimonialDAO testimonialDAO = mock(TestimonialDAO.class);
        when(testimonialDAO.findAll()).thenReturn(List.of());

        SentimentSummaryService.FeedbackBatch missing = new SentimentSummaryService.FeedbackBatch();
        SentimentSummaryService service = new SentimentSummaryService(ai, testimonialDAO, () -> missing);
        JsonObject out = service.getSummary(1);

        assertFalse(out.get("hasData").getAsBoolean());
        assertEquals(0, out.get("total").getAsInt());
        assertEquals("waiting_student_feedbacks", out.get("source").getAsString());
    }

    @Test
    void returnsDeduplicatedPaginatedNegativeFeedback() throws Exception {
        AiServiceClient ai = mock(AiServiceClient.class);
        TestimonialDAO testimonialDAO = mock(TestimonialDAO.class);

        SentimentSummaryService.FeedbackItem neg1 = new SentimentSummaryService.FeedbackItem();
        neg1.rating = 2;
        neg1.author = "Budi";
        neg1.text = "Audio mentor putus-putus.";
        neg1.sentimentLabel = "negatif";
        neg1.createdAt = "2026-12-15 10:00:00";

        SentimentSummaryService.FeedbackItem dup = new SentimentSummaryService.FeedbackItem();
        dup.rating = 2;
        dup.author = "Budi";
        dup.text = "Audio  mentor   putus-putus.";
        dup.sentimentLabel = "negatif";
        dup.createdAt = "2026-12-15 09:00:00";

        SentimentSummaryService.FeedbackItem neg2 = new SentimentSummaryService.FeedbackItem();
        neg2.rating = 1;
        neg2.author = "Sari";
        neg2.text = "Soal kurang jelas.";
        neg2.sentimentLabel = "negatif";
        neg2.createdAt = "2026-12-14 08:00:00";

        SentimentSummaryService.FeedbackItem pos = new SentimentSummaryService.FeedbackItem();
        pos.rating = 5;
        pos.author = "Ani";
        pos.text = "Materi bagus.";
        pos.sentimentLabel = "positif";

        SentimentSummaryService.FeedbackBatch batch = new SentimentSummaryService.FeedbackBatch();
        batch.tableExists = true;
        batch.items = List.of(neg1, dup, neg2, pos);

        SentimentSummaryService service = new SentimentSummaryService(ai, testimonialDAO, () -> batch);
        JsonObject page1 = service.getNegativeFeedback(1, 1, 0);

        assertEquals(2, page1.get("total").getAsInt());
        assertTrue(page1.get("hasMore").getAsBoolean());
        assertEquals(1, page1.getAsJsonArray("items").size());
        assertEquals("Budi", page1.getAsJsonArray("items").get(0).getAsJsonObject().get("author").getAsString());

        JsonObject page2 = service.getNegativeFeedback(1, 1, 1);
        assertFalse(page2.get("hasMore").getAsBoolean());
        assertEquals("Sari", page2.getAsJsonArray("items").get(0).getAsJsonObject().get("author").getAsString());
    }
}
