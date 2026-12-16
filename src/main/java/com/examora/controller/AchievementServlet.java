package com.examora.controller;

import com.examora.model.Achievement;
import com.examora.model.User;
import com.examora.model.UserAchievement;
import com.examora.service.AchievementService;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * AchievementServlet handles admin management and participant achievement views.
 */
@WebServlet("/AchievementServlet")
public class AchievementServlet extends HttpServlet {
    private AchievementService achievementService;

    public AchievementServlet() {
    }

    AchievementServlet(AchievementService achievementService) {
        this.achievementService = achievementService;
    }

    @Override
    public void init() throws ServletException {
        if (achievementService == null) {
            achievementService = new AchievementService();
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = request.getParameter("action");
        User user = request.getSession(false) != null ? (User) request.getSession(false).getAttribute("user") : null;
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/LoginServlet");
            return;
        }

        if ("mine".equals(action)) {
            try {
                showMyAchievements(request, response, user);
            } catch (AchievementService.ServiceException e) {
                request.setAttribute("error", e.getMessage());
                request.getRequestDispatcher("/user/achievements.jsp").forward(request, response);
            }
            return;
        }

        if (!user.isAdmin()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied");
            return;
        }

        try {
            if (action == null) {
                action = "list";
            }

            switch (action) {
                case "list":
                    listAchievements(request, response);
                    break;
                case "create":
                    showCreateForm(request, response);
                    break;
                case "edit":
                    showEditForm(request, response);
                    break;
                case "delete":
                    deleteAchievement(request, response);
                    break;
                case "toggle":
                    toggleAchievement(request, response);
                    break;
                case "leaderboard":
                    showLeaderboard(request, response);
                    break;
                default:
                    listAchievements(request, response);
            }
        } catch (AchievementService.ServiceException e) {
            request.setAttribute("error", e.getMessage());
            try {
                listAchievements(request, response);
            } catch (AchievementService.ServiceException ex) {
                throw new ServletException(ex);
            }
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = request.getSession(false) != null ? (User) request.getSession(false).getAttribute("user") : null;
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/LoginServlet");
            return;
        }
        if (!user.isAdmin()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "Access denied");
            return;
        }

        String action = request.getParameter("action");

        try {
            switch (action != null ? action : "") {
                case "create":
                    createAchievement(request, response);
                    break;
                case "update":
                    updateAchievement(request, response);
                    break;
                default:
                    listAchievements(request, response);
            }
        } catch (AchievementService.ServiceException e) {
            request.setAttribute("error", e.getMessage());
            try {
                if ("create".equals(action)) {
                    showCreateForm(request, response);
                } else {
                    showEditForm(request, response);
                }
            } catch (AchievementService.ServiceException ex) {
                throw new ServletException(ex);
            }
        }
    }

    private void listAchievements(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, AchievementService.ServiceException {
        User user = (User) request.getSession().getAttribute("user");
        if (!user.isAdmin()) {
            response.sendRedirect(request.getContextPath() + "/ExamServlet?action=dashboard");
            return;
        }

        List<Achievement> achievements = achievementService.getAllAchievements();
        request.setAttribute("achievements", achievements);
        request.getRequestDispatcher("/admin/achievements.jsp").forward(request, response);
    }

    // Load achievement badges only for the authenticated session user.
    private void showMyAchievements(HttpServletRequest request, HttpServletResponse response, User user)
            throws ServletException, IOException, AchievementService.ServiceException {
        if (user.isAdmin()) {
            response.sendRedirect(request.getContextPath() + "/AchievementServlet?action=list");
            return;
        }
        AchievementService service = getService();
        List<UserAchievement> earnedAchievements = service.getUserAchievements(user.getId());
        List<Achievement> activeAchievements = service.getActiveAchievements();
        int totalPoints = service.getUserTotalPoints(user.getId());
        int earnedCount = service.countUserAchievements(user.getId());

        Set<Integer> earnedIds = new HashSet<>();
        if (earnedAchievements != null) {
            for (UserAchievement ua : earnedAchievements) {
                if (ua.getAchievementId() != null) {
                    earnedIds.add(ua.getAchievementId());
                }
            }
        }

        request.setAttribute("earnedAchievements", earnedAchievements);
        request.setAttribute("activeAchievements", activeAchievements);
        request.setAttribute("earnedIds", earnedIds);
        request.setAttribute("totalPoints", totalPoints);
        request.setAttribute("earnedCount", earnedCount);
        request.getRequestDispatcher("/user/achievements.jsp").forward(request, response);
    }

    private AchievementService getService() {
        if (achievementService == null) {
            achievementService = new AchievementService();
        }
        return achievementService;
    }

    private void redirectToDashboard(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        response.sendRedirect(request.getContextPath() + "/ExamServlet?action=dashboard");
    }

    private void showCreateForm(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, AchievementService.ServiceException {
        User user = (User) request.getSession().getAttribute("user");
        if (!user.isAdmin()) {
            response.sendRedirect(request.getContextPath() + "/ExamServlet?action=dashboard");
            return;
        }

        request.getRequestDispatcher("/admin/achievement-form.jsp").forward(request, response);
    }

    private void showEditForm(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, AchievementService.ServiceException {
        User user = (User) request.getSession().getAttribute("user");
        if (!user.isAdmin()) {
            response.sendRedirect(request.getContextPath() + "/ExamServlet?action=dashboard");
            return;
        }

        String idStr = request.getParameter("id");
        if (idStr == null || idStr.isEmpty()) {
            response.sendRedirect(request.getContextPath() + "/AchievementServlet?action=list");
            return;
        }

        Integer id = Integer.parseInt(idStr);
        Achievement achievement = achievementService.getAllAchievements().stream()
                .filter(a -> a.getId().equals(id))
                .findFirst()
                .orElse(null);

        if (achievement == null) {
            request.setAttribute("error", "Achievement tidak ditemukan");
            response.sendRedirect(request.getContextPath() + "/AchievementServlet?action=list");
            return;
        }

        request.setAttribute("achievement", achievement);
        request.getRequestDispatcher("/admin/achievement-form.jsp").forward(request, response);
    }

    private void createAchievement(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, AchievementService.ServiceException {
        String name = request.getParameter("name");
        String description = request.getParameter("description");
        String icon = request.getParameter("icon");
        String color = request.getParameter("color");
        String category = request.getParameter("category");
        String conditionType = request.getParameter("conditionType");
        String conditionValueStr = request.getParameter("conditionValue");
        String pointsStr = request.getParameter("points");

        Integer conditionValue = conditionValueStr != null ? Integer.parseInt(conditionValueStr) : 0;
        Integer points = pointsStr != null ? Integer.parseInt(pointsStr) : 10;

        achievementService.createAchievement(name, description, icon, color, category,
                conditionType, conditionValue, points);
        request.setAttribute("success", "Achievement berhasil dibuat");
        response.sendRedirect(request.getContextPath() + "/AchievementServlet?action=list");
    }

    private void updateAchievement(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, AchievementService.ServiceException {
        String idStr = request.getParameter("id");
        String name = request.getParameter("name");
        String description = request.getParameter("description");
        String icon = request.getParameter("icon");
        String color = request.getParameter("color");
        String category = request.getParameter("category");
        String conditionType = request.getParameter("conditionType");
        String conditionValueStr = request.getParameter("conditionValue");
        String pointsStr = request.getParameter("points");
        String isActiveStr = request.getParameter("isActive");

        Integer id = Integer.parseInt(idStr);
        Integer conditionValue = conditionValueStr != null ? Integer.parseInt(conditionValueStr) : 0;
        Integer points = pointsStr != null ? Integer.parseInt(pointsStr) : 10;
        Boolean isActive = "on".equals(isActiveStr) || "true".equals(isActiveStr);

        achievementService.updateAchievement(id, name, description, icon, color, category,
                conditionType, conditionValue, points, isActive);
        request.setAttribute("success", "Achievement berhasil diupdate");
        response.sendRedirect(request.getContextPath() + "/AchievementServlet?action=list");
    }

    private void deleteAchievement(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, AchievementService.ServiceException {
        String idStr = request.getParameter("id");
        if (idStr != null && !idStr.isEmpty()) {
            Integer id = Integer.parseInt(idStr);
            achievementService.deleteAchievement(id);
            request.setAttribute("success", "Achievement berhasil dihapus");
        }
        response.sendRedirect(request.getContextPath() + "/AchievementServlet?action=list");
    }

    private void toggleAchievement(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, AchievementService.ServiceException {
        String idStr = request.getParameter("id");
        if (idStr != null && !idStr.isEmpty()) {
            Integer id = Integer.parseInt(idStr);
            achievementService.toggleAchievementStatus(id);
            request.setAttribute("success", "Status achievement berhasil diubah");
        }
        response.sendRedirect(request.getContextPath() + "/AchievementServlet?action=list");
    }

    private void showLeaderboard(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException, AchievementService.ServiceException {
        List<Map<String, Object>> leaderboard = achievementService.getLeaderboard(50);
        request.setAttribute("leaderboard", leaderboard);
        request.getRequestDispatcher("/user/leaderboard.jsp").forward(request, response);
    }
}
