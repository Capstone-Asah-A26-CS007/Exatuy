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
}
