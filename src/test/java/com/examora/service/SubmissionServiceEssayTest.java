package com.examora.service;

import com.examora.dao.QuestionDAO;
import com.examora.dao.QuizDAO;
import com.examora.dao.SubmissionDAO;
import com.examora.model.Answer;
import com.examora.model.Question;
import com.examora.model.Quiz;
import com.examora.model.Submission;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.io.IOException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SubmissionServiceEssayTest {

    private SubmissionDAO submissionDAO;
    private QuizDAO quizDAO;
    private QuestionDAO questionDAO;
    private AchievementService achievementService;
    private AiServiceClient aiServiceClient;
    private SubmissionService service;

    @BeforeEach
    void setUp() {
        submissionDAO = mock(SubmissionDAO.class);
        quizDAO = mock(QuizDAO.class);
        questionDAO = mock(QuestionDAO.class);
        achievementService = mock(AchievementService.class);
        aiServiceClient = mock(AiServiceClient.class);
        service = new SubmissionService(submissionDAO, quizDAO, questionDAO, achievementService, aiServiceClient);
    }

    @Test
    void essayGradedByAiHighConfidenceSetsAiGradedWithoutReview() throws Exception {
        Submission sub = inProgressSubmission(10, 1, 7);
        Quiz quiz = sampleQuiz(1, "IPA", "SD-5");
        Answer essay = essayAnswer(10, 101,
                "Jelaskan proses fotosintesis!",
                "Tumbuhan membuat makanan memakai sinar matahari dan klorofil.",
                "Fotosintesis adalah proses pembuatan makanan oleh tumbuhan dengan cahaya matahari.");

        JsonObject aiResp = new JsonObject();
        aiResp.addProperty("score", 88);
        aiResp.addProperty("confidence", 0.92);
        aiResp.addProperty("reason", "Jawaban menangkap konsep utama fotosintesis.");

        when(submissionDAO.findById(10)).thenReturn(sub);
        when(quizDAO.findById(1)).thenReturn(quiz);
        when(submissionDAO.getAnswers(10)).thenReturn(List.of(essay));
        when(questionDAO.countByQuizId(1)).thenReturn(1);
        when(aiServiceClient.gradeEssay(anyString(), anyString(), anyString(), eq("IPA"), eq("SD-5")))
                .thenReturn(aiResp);
        when(submissionDAO.update(any(Submission.class))).thenReturn(true);

        Submission result = service.submitQuiz(10, 120);

        assertEquals(88.0, result.getScore());
        assertEquals(1, result.getCorrectAnswers());
        assertTrue(result.isAiGraded());
        assertFalse(result.isNeedsReview());
        assertEquals(88.0, essay.getAiScore());
        assertEquals("Jawaban menangkap konsep utama fotosintesis.", essay.getAiReason());
        assertFalse(essay.isNeedsReview());
        verify(submissionDAO).updateAnswerAiGrading(10, 101, true, 88.0,
                "Jawaban menangkap konsep utama fotosintesis.", false);
    }

    @Test
    void essayWithLowConfidenceFlagsNeedsReview() throws Exception {
        Submission sub = inProgressSubmission(11, 1, 7);
        Quiz quiz = sampleQuiz(1, "IPA", "SD-5");
        Answer essay = essayAnswer(11, 102,
                "Apa fungsi akar pada tumbuhan?",
                "Untuk menyerap air dan berdiri.",
                "Menyerap air dan unsur hara serta menopang batang tumbuhan.");

        JsonObject aiResp = new JsonObject();
        aiResp.addProperty("score", 65);
        aiResp.addProperty("confidence", 0.55);
        aiResp.addProperty("reason", "Jawaban kurang rinci pada unsur hara.");

        when(submissionDAO.findById(11)).thenReturn(sub);
        when(quizDAO.findById(1)).thenReturn(quiz);
        when(submissionDAO.getAnswers(11)).thenReturn(List.of(essay));
        when(questionDAO.countByQuizId(1)).thenReturn(1);
        when(aiServiceClient.gradeEssay(anyString(), anyString(), anyString(), any(), any()))
                .thenReturn(aiResp);
        when(submissionDAO.update(any(Submission.class))).thenReturn(true);

        Submission result = service.submitQuiz(11, 90);

        assertTrue(result.isAiGraded());
        assertTrue(result.isNeedsReview());
        assertTrue(essay.isNeedsReview());
        assertEquals(65.0, result.getScore());
        verify(submissionDAO).updateAnswerAiGrading(11, 102, true, 65.0,
                "Jawaban kurang rinci pada unsur hara.", true);
    }

    @Test
    void essayFallbackToExactMatchWhenAiUnreachable() throws Exception {
        Submission sub = inProgressSubmission(12, 1, 7);
        Quiz quiz = sampleQuiz(1, "Matematika", "SMP-7");
        Answer exactMatchEssay = essayAnswer(12, 201,
                "Sebutkan nama sudut 90 derajat!",
                "siku-siku",
                "Siku-Siku");
        Answer differentWordingEssay = essayAnswer(12, 202,
                "Jelaskan pengertian bilangan prima!",
                "Bilangan yang hanya habis dibagi 1 dan dirinya sendiri",
                "Bilangan lebih dari 1 yang faktornya hanya 1 dan bilangan itu sendiri");

        when(submissionDAO.findById(12)).thenReturn(sub);
        when(quizDAO.findById(1)).thenReturn(quiz);
        when(submissionDAO.getAnswers(12)).thenReturn(List.of(exactMatchEssay, differentWordingEssay));
        when(questionDAO.countByQuizId(1)).thenReturn(2);
        when(aiServiceClient.gradeEssay(anyString(), anyString(), anyString(), any(), any()))
                .thenThrow(new IOException("Connection refused"));
        when(submissionDAO.update(any(Submission.class))).thenReturn(true);

        Submission result = service.submitQuiz(12, 150);

        assertEquals(50.0, result.getScore());
        assertEquals(1, result.getCorrectAnswers());
        assertFalse(result.isAiGraded());
        assertTrue(result.isNeedsReview());
        assertTrue(exactMatchEssay.getIsCorrect());
        assertFalse(exactMatchEssay.isNeedsReview());
        assertFalse(differentWordingEssay.getIsCorrect());
        assertTrue(differentWordingEssay.isNeedsReview());
    }

    @Test
    void mixedMultipleChoiceAndAiEssayCalculatesCombinedScore() throws Exception {
        Submission sub = inProgressSubmission(13, 1, 7);
        Quiz quiz = sampleQuiz(1, "IPA", "SD-6");

        Answer mc = new Answer(13, 301, "A");
        mc.setOptionA("Oksigen");
        mc.setCorrectAnswer("A");
        mc.setIsCorrect(true);
        mc.setQuestionType("multiple_choice");

        Answer essay = essayAnswer(13, 302,
                "Mengapa daun berwarna hijau?",
                "Karena memiliki zat hijau daun bernama klorofil.",
                "Karena mengandung pigmen klorofil.");

        JsonObject aiResp = new JsonObject();
        aiResp.addProperty("score", 80);
        aiResp.addProperty("confidence", 0.90);
        aiResp.addProperty("reason", "Tepat menyebut klorofil.");

        when(submissionDAO.findById(13)).thenReturn(sub);
        when(quizDAO.findById(1)).thenReturn(quiz);
        when(submissionDAO.getAnswers(13)).thenReturn(List.of(mc, essay));
        when(questionDAO.countByQuizId(1)).thenReturn(2);
        when(aiServiceClient.gradeEssay(anyString(), anyString(), anyString(), any(), any()))
                .thenReturn(aiResp);
        when(submissionDAO.update(any(Submission.class))).thenReturn(true);

        Submission result = service.submitQuiz(13, 200);

        assertEquals(90.0, result.getScore());
        assertEquals(2, result.getCorrectAnswers());
        assertTrue(result.isAiGraded());
        assertFalse(result.isNeedsReview());
        verify(aiServiceClient, times(1)).gradeEssay(anyString(), anyString(), anyString(), any(), any());
    }

    @Test
    void multipleChoiceQuizNeverCallsAiService() throws Exception {
        Submission sub = inProgressSubmission(14, 1, 7);
        Quiz quiz = sampleQuiz(1, "Matematika", "SD-4");

        Answer mc = new Answer(14, 401, "B");
        mc.setOptionA("10");
        mc.setCorrectAnswer("B");
        mc.setIsCorrect(true);

        when(submissionDAO.findById(14)).thenReturn(sub);
        when(quizDAO.findById(1)).thenReturn(quiz);
        when(submissionDAO.getAnswers(14)).thenReturn(List.of(mc));
        when(questionDAO.countByQuizId(1)).thenReturn(1);
        when(submissionDAO.update(any(Submission.class))).thenReturn(true);

        Submission result = service.submitQuiz(14, 60);

        assertEquals(100.0, result.getScore());
        assertFalse(result.isAiGraded());
        assertFalse(result.isNeedsReview());
        verifyNoInteractions(aiServiceClient);
    }

    @Test
    void saveAnswerAcceptsFreeTextForEssayAndRejectsInvalidMc() throws Exception {
        Submission sub = inProgressSubmission(15, 2, 7);
        Question essayQ = new Question();
        essayQ.setId(501);
        essayQ.setQuizId(2);
        essayQ.setQuestionType("essay");
        essayQ.setCorrectAnswer("Fotosintesis");

        Question mcQ = new Question();
        mcQ.setId(502);
        mcQ.setQuizId(2);
        mcQ.setQuestionType("multiple_choice");
        mcQ.setOptionA("Ya");
        mcQ.setCorrectAnswer("A");

        when(submissionDAO.findById(15)).thenReturn(sub);
        when(questionDAO.findById(501)).thenReturn(essayQ);
        when(questionDAO.findById(502)).thenReturn(mcQ);

        service.saveAnswer(15, 501, "Proses fotosintesis tumbuhan");

        ArgumentCaptor<Answer> captor = ArgumentCaptor.forClass(Answer.class);
        verify(submissionDAO).saveAnswer(captor.capture());
        assertEquals("Proses fotosintesis tumbuhan", captor.getValue().getSelectedAnswer());

        assertThrows(SubmissionService.ServiceException.class,
                () -> service.saveAnswer(15, 502, "Bukan pilihan A-D"));
    }

    private static Submission inProgressSubmission(int id, int quizId, int userId) {
        Submission s = new Submission(quizId, userId);
        s.setId(id);
        s.setStatus("in_progress");
        return s;
    }

    private static Quiz sampleQuiz(int id, String subject, String tag) {
        Quiz q = new Quiz();
        q.setId(id);
        q.setSubject(subject);
        q.setTargetTag(tag);
        q.setDuration(30);
        return q;
    }

    private static Answer essayAnswer(int submissionId, int questionId, String questionText,
                                      String studentAnswer, String correctAnswer) {
        Answer a = new Answer(submissionId, questionId, studentAnswer);
        a.setQuestionText(questionText);
        a.setCorrectAnswer(correctAnswer);
        a.setQuestionType("essay");
        return a;
    }
}
