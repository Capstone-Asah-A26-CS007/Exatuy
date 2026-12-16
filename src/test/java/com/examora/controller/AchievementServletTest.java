package com.examora.controller;

import com.examora.model.Achievement;
import com.examora.model.User;
import com.examora.model.UserAchievement;
import com.examora.service.AchievementService;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.mockito.Mockito.*;

class AchievementServletTest {

    private AchievementService achievementService;
    private AchievementServlet servlet;

    @BeforeEach
    void setUp() {
        achievementService = mock(AchievementService.class);
        servlet = new AchievementServlet(achievementService);
    }

    @Test
    void participantLoadsOwnAchievementsUsingSessionUserIdOnly() throws Exception {
        User student = new User();
        student.setId(42);
        student.setRole("peserta");
        student.setName("Siswa Demo");

        Achievement badge = new Achievement();
        badge.setId(7);
        badge.setName("Perfect Score");
        UserAchievement ua = new UserAchievement(42, 7);
        ua.setAchievement(badge);

        when(achievementService.getUserAchievements(42)).thenReturn(List.of(ua));
        when(achievementService.getActiveAchievements()).thenReturn(List.of(badge));
        when(achievementService.getUserTotalPoints(42)).thenReturn(50);
        when(achievementService.countUserAchievements(42)).thenReturn(1);

        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse res = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);

        when(req.getSession(false)).thenReturn(session);
        when(session.getAttribute("user")).thenReturn(student);
        when(req.getParameter("action")).thenReturn("mine");
        when(req.getParameter("userId")).thenReturn("999");
        when(req.getRequestDispatcher("/user/achievements.jsp")).thenReturn(dispatcher);

        servlet.doGet(req, res);

        verify(achievementService).getUserAchievements(42);
        verify(achievementService, never()).getUserAchievements(999);
        verify(req).setAttribute("totalPoints", 50);
        verify(req).setAttribute("earnedCount", 1);
        verify(dispatcher).forward(req, res);
    }

    @Test
    void participantBlockedFromAdminListAction() throws Exception {
        User student = new User();
        student.setId(42);
        student.setRole("peserta");

        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse res = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);

        when(req.getSession(false)).thenReturn(session);
        when(session.getAttribute("user")).thenReturn(student);
        when(req.getParameter("action")).thenReturn("list");

        servlet.doGet(req, res);

        verify(res).sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied");
        verifyNoInteractions(achievementService);
    }

    @Test
    void participantBlockedFromPostActions() throws Exception {
        User student = new User();
        student.setId(42);
        student.setRole("peserta");

        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse res = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);

        when(req.getSession(false)).thenReturn(session);
        when(session.getAttribute("user")).thenReturn(student);
        when(req.getParameter("action")).thenReturn("create");

        servlet.doPost(req, res);

        verify(res).sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied");
        verifyNoInteractions(achievementService);
    }
}
