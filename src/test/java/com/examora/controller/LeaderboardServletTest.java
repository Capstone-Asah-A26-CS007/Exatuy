package com.examora.controller;

import com.examora.dao.QuizDAO;
import com.examora.dao.SettingsDAO;
import com.examora.dao.SubmissionDAO;
import com.examora.dao.UserDAO;
import com.examora.dao.UserPointsDAO;
import com.examora.model.Quiz;
import com.examora.model.Submission;
import com.examora.model.User;
import com.examora.model.UserPoints;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class LeaderboardServletTest {

    private SettingsDAO settingsDAO;
    private UserDAO userDAO;
    private UserPointsDAO userPointsDAO;
    private SubmissionDAO submissionDAO;
    private QuizDAO quizDAO;
    private LeaderboardServlet servlet;

    @BeforeEach
    void setUp() {
        LeaderboardServlet.clearCache();
        settingsDAO = mock(SettingsDAO.class);
        userDAO = mock(UserDAO.class);
        userPointsDAO = mock(UserPointsDAO.class);
        submissionDAO = mock(SubmissionDAO.class);
        quizDAO = mock(QuizDAO.class);
        servlet = new LeaderboardServlet(settingsDAO, userDAO, userPointsDAO, submissionDAO, quizDAO);
    }

    @Test
    void ignoresLegacyDeadGoogleSheetsUrlAndUsesLocalData() throws Exception {
        when(settingsDAO.getSetting("leaderboard_csv_url")).thenReturn(LeaderboardServlet.LEGACY_DEAD_SHEET_URL);

        User s1 = student(1, "Budi", "SD-4", 50);
        User s2 = student(2, "Ani", "SMP-8", 120);
        when(userDAO.findByRole("peserta")).thenReturn(List.of(s1, s2));

        UserPoints upAdmin = points(99, "Admin Guru", 999);
        UserPoints upS2 = points(2, "Ani", 120);
        when(userPointsDAO.getLeaderboard(200, "all_time")).thenReturn(List.of(upAdmin, upS2));
        when(quizDAO.findAll()).thenReturn(List.of());
        when(submissionDAO.findAll()).thenReturn(List.of());

        assertNull(servlet.resolveExternalCsvUrl());
        LeaderboardServlet.LeaderboardData data = servlet.loadLeaderboardData(false);

        assertTrue(data.isLocal);
        assertEquals("Database Lokal Exatuy", data.sourceLabel);
        assertNull(data.warning);
        assertEquals(2, data.rows.size());
        // Sorted descending: Ani (120) before Budi (50), admin excluded, no email/HP leaked
        assertEquals("Ani", data.rows.get(0).get("Nama"));
        assertEquals("120", data.rows.get(0).get("Total"));
        assertEquals("SMP-8", data.rows.get(0).get("_tag"));
        assertFalse(data.headers.contains("HP"));
        assertFalse(data.headers.contains("Email"));
        assertEquals("Budi", data.rows.get(1).get("Nama"));
    }

    @Test
    void includesCompletedQuizScoresAndExcludesTestQuizzes() throws Exception {
        when(settingsDAO.getSetting("leaderboard_csv_url")).thenReturn("");
        User s1 = student(1, "Budi", "SD-4", 10);
        User s2 = student(2, "Ani", "SD-4", 20);
        when(userDAO.findByRole("peserta")).thenReturn(List.of(s1, s2));
        when(userPointsDAO.getLeaderboard(200, "all_time")).thenReturn(List.of());

        Quiz realQuiz = new Quiz();
        realQuiz.setId(10);
        realQuiz.setTitle("Kuis Pecahan");
        Quiz testQuiz = new Quiz();
        testQuiz.setId(11);
        testQuiz.setTitle("Test Quiz Coba");
        when(quizDAO.findAll()).thenReturn(List.of(realQuiz, testQuiz));

        Submission sub1 = completedSub(1, 10, 95.5);
        Submission sub2 = completedSub(2, 10, 80.0);
        Submission subTest = completedSub(2, 11, 100.0);
        when(submissionDAO.findAll()).thenReturn(List.of(sub1, sub2, subTest));

        LeaderboardServlet.LeaderboardData data = servlet.loadLeaderboardData(true);

        assertEquals(List.of("Nama", "1", "Total", "Rata\u00b2"), data.headers);
        assertEquals("Kuis Pecahan", data.quizTitles.get("1"));
        assertEquals("Budi", data.rows.get(0).get("Nama"));
        assertEquals("95,50", data.rows.get(0).get("1"));
        assertEquals("95,50", data.rows.get(0).get("Total"));
        assertEquals("95,50", data.rows.get(0).get("Rata\u00b2"));
        assertEquals("Ani", data.rows.get(1).get("Nama"));
        assertEquals("80", data.rows.get(1).get("Total"));
    }

    @Test
    void fallsBackToLocalDataWhenExternalCsvFails() throws Exception {
        when(settingsDAO.getSetting("leaderboard_csv_url")).thenReturn("http://127.0.0.1:1/unreachable.csv");
        when(userDAO.findByRole("peserta")).thenReturn(List.of(student(1, "Siswa Demo", "SD-4", 100)));
        when(userPointsDAO.getLeaderboard(200, "all_time")).thenReturn(List.of(points(1, "Siswa Demo", 100)));
        when(quizDAO.findAll()).thenReturn(List.of());
        when(submissionDAO.findAll()).thenReturn(List.of());

        LeaderboardServlet.LeaderboardData studentView = servlet.loadLeaderboardData(false);
        assertTrue(studentView.isLocal);
        assertTrue(studentView.sourceLabel.contains("Fallback"));
        assertNull(studentView.warning);
        assertEquals(1, studentView.rows.size());

        LeaderboardServlet.LeaderboardData adminView = servlet.loadLeaderboardData(true);
        assertNotNull(adminView.warning);
    }

    private static User student(int id, String name, String tag, int pts) {
        User u = new User();
        u.setId(id);
        u.setName(name);
        u.setRole("peserta");
        u.setTag(tag);
        u.setTotalPoints(pts);
        return u;
    }

    private static UserPoints points(int userId, String name, int total) {
        UserPoints up = new UserPoints(userId);
        up.setUserName(name);
        up.setTotalPoints(total);
        return up;
    }

    private static Submission completedSub(int userId, int quizId, double score) {
        Submission s = new Submission();
        s.setUserId(userId);
        s.setQuizId(quizId);
        s.setScore(score);
        s.setStatus("completed");
        return s;
    }
}
