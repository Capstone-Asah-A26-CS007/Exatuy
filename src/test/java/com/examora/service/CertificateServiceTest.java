package com.examora.service;

import com.examora.dao.QuizDAO;
import com.examora.dao.SettingsDAO;
import com.examora.dao.SubmissionDAO;
import com.examora.dao.UserDAO;
import com.examora.model.Quiz;
import com.examora.model.Submission;
import com.examora.model.User;
import com.examora.service.CertificateService.CertificateEligibility;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CertificateServiceTest {

    private QuizDAO quizDAO;
    private SubmissionDAO submissionDAO;
    private UserDAO userDAO;
    private SettingsDAO settingsDAO;
    private CertificateService service;

    @BeforeEach
    void setUp() {
        quizDAO = mock(QuizDAO.class);
        submissionDAO = mock(SubmissionDAO.class);
        userDAO = mock(UserDAO.class);
        settingsDAO = mock(SettingsDAO.class);
        service = new CertificateService(quizDAO, submissionDAO, userDAO, settingsDAO);
    }

    @Test
    void eligibleOnlyWhenAllAssignedQuizzesCompleted() throws Exception {
        User student = new User();
        student.setId(5);
        student.setName("Siswa Demo");
        student.setTag("SD-4");

        Quiz q1 = quiz(1, "Kuis Pecahan", "Matematika");
        Quiz q2 = quiz(2, "Kuis Fotosintesis", "IPA");
        when(userDAO.findById(5)).thenReturn(student);
        when(quizDAO.findActiveByTag("SD-4")).thenReturn(List.of(q1, q2));

        // Only Matematika is completed; IPA is still pending.
        Submission s1 = completedSub(1, 90.0);
        when(submissionDAO.findByUserId(5)).thenReturn(List.of(s1));

        CertificateEligibility overall = service.evaluateEligibility(student, null);
        assertFalse(overall.isEligible());
        assertEquals(1, overall.getCompletedQuizzes());
        assertEquals(2, overall.getTotalQuizzes());
        assertEquals(List.of("Matematika"), overall.getEligibleSubjects());

        // Complete the second quiz to unlock the full package certificate.
        Submission s2 = completedSub(2, 80.0);
        when(submissionDAO.findByUserId(5)).thenReturn(List.of(s1, s2));

        CertificateEligibility unlocked = service.evaluateEligibility(student, null);
        assertTrue(unlocked.isEligible());
        assertEquals(2, unlocked.getCompletedQuizzes());
        assertEquals(85.0, unlocked.getAverageScore());
        assertEquals(List.of("Matematika", "IPA"), unlocked.getEligibleSubjects());
    }

    private static Quiz quiz(int id, String title, String subject) {
        Quiz q = new Quiz();
        q.setId(id);
        q.setTitle(title);
        q.setSubject(subject);
        q.setIsActive(true);
        return q;
    }

    private static Submission completedSub(int quizId, double score) {
        Submission s = new Submission();
        s.setQuizId(quizId);
        s.setScore(score);
        s.setStatus("completed");
        s.setSubmittedAt(LocalDateTime.of(2026, 12, 16, 8, 30));
        return s;
    }
}
