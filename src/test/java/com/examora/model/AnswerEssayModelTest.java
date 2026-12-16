package com.examora.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AnswerEssayModelTest {

    @Test
    void identifiesEssayByQuestionTypeOrAiReasonWithoutOptions() {
        Answer mc = new Answer();
        mc.setOptionA("Pilihan A");
        mc.setQuestionType("multiple_choice");
        assertFalse(mc.isEssay());

        Answer typedEssay = new Answer();
        typedEssay.setQuestionType("ESSAY");
        typedEssay.setAiReason("Menyebutkan 2 dari 3 poin kunci.");
        typedEssay.setAiScore(80.0);
        typedEssay.setNeedsReview(true);
        assertTrue(typedEssay.isEssay());
        assertTrue(typedEssay.isNeedsReview());
        assertEquals(80.0, typedEssay.getAiScore());

        Answer inferredEssay = new Answer();
        inferredEssay.setOptionA(null);
        inferredEssay.setAiReason("Jawaban sudah lengkap.");
        assertTrue(inferredEssay.isEssay());
    }
}
