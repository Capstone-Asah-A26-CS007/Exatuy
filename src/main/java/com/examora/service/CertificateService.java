package com.examora.service;

import com.examora.dao.QuizDAO;
import com.examora.dao.SettingsDAO;
import com.examora.dao.SubmissionDAO;
import com.examora.dao.UserDAO;
import com.examora.model.Quiz;
import com.examora.model.Submission;
import com.examora.model.User;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Calculate completion certificate eligibility and metadata per participant and subject package.
 */
public class CertificateService {

    public static final String ALL_PACKAGES_LABEL = "Semua Paket Kuis";

    private final QuizDAO quizDAO;
    private final SubmissionDAO submissionDAO;
    private final UserDAO userDAO;
    private final SettingsDAO settingsDAO;

    public CertificateService() {
        this(new QuizDAO(), new SubmissionDAO(), new UserDAO(), new SettingsDAO());
    }

    public CertificateService(QuizDAO quizDAO, SubmissionDAO submissionDAO, UserDAO userDAO, SettingsDAO settingsDAO) {
        this.quizDAO = quizDAO;
        this.submissionDAO = submissionDAO;
        this.userDAO = userDAO;
        this.settingsDAO = settingsDAO;
    }

    /**
     * Evaluate whether a user completed all active quizzes for an optional subject or overall package.
     */
    public CertificateEligibility evaluateEligibility(User user, String subjectFilter) throws SQLException {
        if (user == null || user.getId() == null) {
            return CertificateEligibility.ineligible("", ALL_PACKAGES_LABEL, 0, 0);
        }

        User freshUser = userDAO.findById(user.getId());
        User effectiveUser = freshUser != null ? freshUser : user;
        String userTag = effectiveUser.getTag();
        String recipientName = effectiveUser.getName() != null ? effectiveUser.getName() : "Peserta";

        List<Quiz> assignedQuizzes = quizDAO.findActiveByTag(userTag);
        if (assignedQuizzes == null || assignedQuizzes.isEmpty()) {
            return CertificateEligibility.ineligible(recipientName, ALL_PACKAGES_LABEL, 0, 0);
        }

        List<Submission> userSubmissions = submissionDAO.findByUserId(effectiveUser.getId());
        Map<Integer, Submission> completedByQuiz = new LinkedHashMap<>();
        if (userSubmissions != null) {
            for (Submission sub : userSubmissions) {
                if (sub.getQuizId() != null && sub.isCompleted()) {
                    Submission prev = completedByQuiz.get(sub.getQuizId());
                    if (prev == null || isHigherOrNewer(sub, prev)) {
                        completedByQuiz.put(sub.getQuizId(), sub);
                    }
                }
            }
        }

        // Build per-subject completion stats while collecting matching quizzes.
        Map<String, List<Quiz>> quizzesBySubject = new LinkedHashMap<>();
        List<Quiz> targetQuizzes = new ArrayList<>();
        String normalizedFilter = subjectFilter != null && !subjectFilter.isBlank() ? subjectFilter.trim() : null;

        for (Quiz quiz : assignedQuizzes) {
            String subjectName = normalizeSubject(quiz.getSubject());
            quizzesBySubject.computeIfAbsent(subjectName, k -> new ArrayList<>()).add(quiz);
            if (normalizedFilter == null || subjectName.equalsIgnoreCase(normalizedFilter)) {
                targetQuizzes.add(quiz);
            }
        }

        List<String> eligibleSubjects = new ArrayList<>();
        for (Map.Entry<String, List<Quiz>> entry : quizzesBySubject.entrySet()) {
            if (isAllCompleted(entry.getValue(), completedByQuiz)) {
                eligibleSubjects.add(entry.getKey());
            }
        }

        String packageTitle = normalizedFilter != null ? normalizedFilter : ALL_PACKAGES_LABEL;
        if (targetQuizzes.isEmpty()) {
            CertificateEligibility none = CertificateEligibility.ineligible(recipientName, packageTitle, 0, 0);
            none.setEligibleSubjects(eligibleSubjects);
            none.setUserTag(userTag);
            return none;
        }

        int completedCount = 0;
        double scoreSum = 0.0;
        LocalDateTime latestIssuedAt = null;
        for (Quiz quiz : targetQuizzes) {
            Submission sub = completedByQuiz.get(quiz.getId());
            if (sub != null) {
                completedCount++;
                scoreSum += sub.getScore() != null ? sub.getScore() : 0.0;
                LocalDateTime candidateTime = sub.getSubmittedAt() != null ? sub.getSubmittedAt() : sub.getStartedAt();
                if (candidateTime != null && (latestIssuedAt == null || candidateTime.isAfter(latestIssuedAt))) {
                    latestIssuedAt = candidateTime;
                }
            }
        }

        boolean eligible = completedCount == targetQuizzes.size();
        double avgScore = completedCount > 0 ? Math.round((scoreSum * 100.0) / completedCount) / 100.0 : 0.0;

        CertificateEligibility result = new CertificateEligibility(
                eligible,
                recipientName,
                userTag,
                packageTitle,
                completedCount,
                targetQuizzes.size(),
                avgScore,
                latestIssuedAt != null ? latestIssuedAt : LocalDateTime.now(),
                eligibleSubjects
        );
        return result;
    }

    /**
     * Load branding settings matching TranscriptServlet keys.
     */
    public Map<String, String> loadBrandingSettings() {
        Map<String, String> all = settingsDAO.getAllSettings();
        return all != null ? all : Collections.emptyMap();
    }

    private static boolean isAllCompleted(List<Quiz> quizzes, Map<Integer, Submission> completedByQuiz) {
        if (quizzes == null || quizzes.isEmpty()) {
            return false;
        }
        for (Quiz q : quizzes) {
            if (!completedByQuiz.containsKey(q.getId())) {
                return false;
            }
        }
        return true;
    }

    private static boolean isHigherOrNewer(Submission a, Submission b) {
        double sa = a.getScore() != null ? a.getScore() : 0.0;
        double sb = b.getScore() != null ? b.getScore() : 0.0;
        if (Double.compare(sa, sb) != 0) {
            return sa > sb;
        }
        LocalDateTime ta = a.getSubmittedAt();
        LocalDateTime tb = b.getSubmittedAt();
        return ta != null && (tb == null || ta.isAfter(tb));
    }

    private static String normalizeSubject(String raw) {
        return raw == null || raw.isBlank() ? "Umum" : raw.trim();
    }

    public static class CertificateEligibility {
        private final boolean eligible;
        private final String recipientName;
        private String userTag;
        private final String packageName;
        private final int completedQuizzes;
        private final int totalQuizzes;
        private final double averageScore;
        private final LocalDateTime issuedAt;
        private List<String> eligibleSubjects;

        public CertificateEligibility(boolean eligible, String recipientName, String userTag, String packageName,
                                      int completedQuizzes, int totalQuizzes, double averageScore,
                                      LocalDateTime issuedAt, List<String> eligibleSubjects) {
            this.eligible = eligible;
            this.recipientName = recipientName;
            this.userTag = userTag;
            this.packageName = packageName;
            this.completedQuizzes = completedQuizzes;
            this.totalQuizzes = totalQuizzes;
            this.averageScore = averageScore;
            this.issuedAt = issuedAt;
            this.eligibleSubjects = eligibleSubjects != null ? eligibleSubjects : Collections.emptyList();
        }

        public static CertificateEligibility ineligible(String recipientName, String packageName,
                                                        int completedQuizzes, int totalQuizzes) {
            return new CertificateEligibility(false, recipientName, null, packageName,
                    completedQuizzes, totalQuizzes, 0.0, null, Collections.emptyList());
        }

        public boolean isEligible() { return eligible; }
        public String getRecipientName() { return recipientName; }
        public String getUserTag() { return userTag; }
        public void setUserTag(String userTag) { this.userTag = userTag; }
        public String getPackageName() { return packageName; }
        public int getCompletedQuizzes() { return completedQuizzes; }
        public int getTotalQuizzes() { return totalQuizzes; }
        public double getAverageScore() { return averageScore; }
        public LocalDateTime getIssuedAt() { return issuedAt; }
        public List<String> getEligibleSubjects() { return eligibleSubjects; }
        public void setEligibleSubjects(List<String> eligibleSubjects) { this.eligibleSubjects = eligibleSubjects; }
    }
}
