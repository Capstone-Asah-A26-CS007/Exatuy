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
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * LeaderboardServlet - Displays participant ranking from local Exatuy database
 * ({@link UserPointsDAO#getLeaderboard(int, String)} + completed quiz {@link Submission}s).
 *
 * <p>Optional external CSV URL (via {@code app_settings.leaderboard_csv_url} or
 * {@code LEADERBOARD_CSV_URL} env var) is still supported when explicitly configured
 * to a working endpoint, with automatic fallback to local database data if the
 * external fetch fails (F15).</p>
 */
@WebServlet("/LeaderboardServlet")
public class LeaderboardServlet extends HttpServlet {

    private static final Logger LOGGER = Logger.getLogger(LeaderboardServlet.class.getName());
    private static final Locale ID_LOCALE = new Locale("id", "ID");
    private static final int LOCAL_LIMIT = 200;
    private static final int MAX_QUIZ_COLUMNS = 15;

    /** Legacy Google Sheets URL that now returns HTTP 401; never call it again. */
    static final String LEGACY_DEAD_SHEET_URL =
            "https://docs.google.com/spreadsheets/d/1hnEJS2rQFudsxc0QWAdcPtzDE7I2ZI3mz0OYHSxmoLQ/export?format=csv&gid=278631504";

    private SettingsDAO settingsDAO;
    private UserDAO userDAO;
    private UserPointsDAO userPointsDAO;
    private SubmissionDAO submissionDAO;
    private QuizDAO quizDAO;

    // In-memory cache only for optional external CSV fetches
    private static volatile List<Map<String, String>> cachedExternalRows = null;
    private static volatile List<String> cachedExternalHeaders = null;
    private static volatile long externalCacheTime = 0;
    private static volatile String cachedExternalUrl = null;
    private static final long CACHE_TTL = 5 * 60 * 1000; // 5 minutes

    public LeaderboardServlet() {
    }

    LeaderboardServlet(SettingsDAO settingsDAO, UserDAO userDAO, UserPointsDAO userPointsDAO,
                       SubmissionDAO submissionDAO, QuizDAO quizDAO) {
        this.settingsDAO = settingsDAO;
        this.userDAO = userDAO;
        this.userPointsDAO = userPointsDAO;
        this.submissionDAO = submissionDAO;
        this.quizDAO = quizDAO;
    }

    @Override
    public void init() throws ServletException {
        if (settingsDAO == null) settingsDAO = new SettingsDAO();
        if (userDAO == null) userDAO = new UserDAO();
        if (userPointsDAO == null) userPointsDAO = new UserPointsDAO();
        if (submissionDAO == null) submissionDAO = new SubmissionDAO();
        if (quizDAO == null) quizDAO = new QuizDAO();
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        User user = (User) session.getAttribute("user");
        if (user == null) {
            response.sendRedirect("LoginServlet");
            return;
        }

        boolean isAdmin = user.isAdmin();
        request.setAttribute("isAdmin", isAdmin);

        boolean published = settingsDAO.isLeaderboardPublished();
        getServletContext().setAttribute("leaderboardPublished", published);
        if (!published && !isAdmin) {
            request.setAttribute("unpublished", true);
            request.getRequestDispatcher("/common/leaderboard.jsp").forward(request, response);
            return;
        }
        request.setAttribute("published", published);

        try {
            LeaderboardData data = loadLeaderboardData(isAdmin);

            String tagFilter = request.getParameter("tag");
            String defaultTag = settingsDAO.getSetting("leaderboard_default_tag");
            boolean hasExplicitFilter = tagFilter != null && !tagFilter.isEmpty();
            boolean filterFromDefault = false;
            if (!hasExplicitFilter && defaultTag != null && !defaultTag.isEmpty()
                    && !"all".equalsIgnoreCase(defaultTag)) {
                tagFilter = defaultTag;
                filterFromDefault = true;
            }
            if (tagFilter == null) tagFilter = "";

            // Filter pencarian (nama/email) — digabung dengan filter tag.
            String searchQuery = request.getParameter("q");
            searchQuery = searchQuery == null ? "" : searchQuery.trim();

            List<Map<String, String>> displayRows = filterRows(data.rows, tagFilter, searchQuery);

            TreeSet<String> tags = new TreeSet<>();
            int unmatchedCount = 0;
            for (Map<String, String> row : data.rows) {
                String t = row.get("_tag");
                if (t != null && !t.isEmpty()) {
                    tags.add(t);
                } else {
                    unmatchedCount++;
                }
            }

            request.setAttribute("rows", displayRows);
            request.setAttribute("totalRows", data.rows.size());
            request.setAttribute("unmatchedCount", unmatchedCount);
            request.setAttribute("headers", data.headers);
            request.setAttribute("quizTitles", data.quizTitles);
            request.setAttribute("fetchedAt", data.fetchedAt);
            request.setAttribute("cacheTtlMin", (int) (CACHE_TTL / 60000));
            request.setAttribute("isLocalSource", data.isLocal);
            request.setAttribute("dataSourceLabel", data.sourceLabel);
            if (data.warning != null) {
                request.setAttribute("warning", data.warning);
            }
            request.setAttribute("tags", new ArrayList<>(tags));
            request.setAttribute("tagFilter", tagFilter);
            request.setAttribute("searchQuery", searchQuery);
            request.setAttribute("filterFromDefault", filterFromDefault);
            request.setAttribute("defaultTag", defaultTag == null ? "" : defaultTag);
            request.getRequestDispatcher("/common/leaderboard.jsp").forward(request, response);

        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Leaderboard: gagal memuat data -> "
                    + e.getClass().getSimpleName() + ": " + e.getMessage(), e);
            request.setAttribute("error",
                    "Data peringkat belum dapat dimuat saat ini. Silakan coba beberapa saat lagi, "
                    + "atau minta pengajar memeriksa sumber data.");
            request.setAttribute("rows", new ArrayList<Map<String, String>>());
            request.setAttribute("headers", new ArrayList<String>());
            request.setAttribute("quizTitles", Collections.emptyMap());
            request.setAttribute("totalRows", 0);
            request.setAttribute("unmatchedCount", 0);
            request.setAttribute("fetchedAt", new Date());
            request.setAttribute("cacheTtlMin", (int) (CACHE_TTL / 60000));
            request.setAttribute("isLocalSource", true);
            request.setAttribute("dataSourceLabel", "Database Lokal Exatuy");
            request.setAttribute("tags", new ArrayList<String>());
            request.getRequestDispatcher("/common/leaderboard.jsp").forward(request, response);
        }
    }

    LeaderboardData loadLeaderboardData(boolean isAdmin) throws SQLException {
        String configuredUrl = resolveExternalCsvUrl();
        if (configuredUrl != null) {
            try {
                return loadExternalCsv(configuredUrl);
            } catch (Exception e) {
                LOGGER.log(Level.WARNING, "Leaderboard: gagal memuat CSV eksternal, fallback ke data lokal -> "
                        + e.getClass().getSimpleName() + ": " + e.getMessage());
                LeaderboardData local = buildLocalLeaderboardData();
                local.sourceLabel = "Database Lokal Exatuy (Fallback)";
                if (isAdmin) {
                    local.warning = "Sumber CSV eksternal tidak dapat dimuat saat ini; menampilkan data peringkat lokal Exatuy.";
                }
                return local;
            }
        }
        return buildLocalLeaderboardData();
    }

    String resolveExternalCsvUrl() {
        String csvUrl = settingsDAO.getSetting("leaderboard_csv_url");
        if (csvUrl == null || csvUrl.trim().isEmpty()) {
            csvUrl = System.getenv("LEADERBOARD_CSV_URL");
        }
        if (csvUrl == null) {
            return null;
        }
        String trimmed = csvUrl.trim();
        if (trimmed.isEmpty() || LEGACY_DEAD_SHEET_URL.equals(trimmed)) {
            return null;
        }
        if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) {
            return null;
        }
        return trimmed;
    }

    private LeaderboardData loadExternalCsv(String csvUrl) throws IOException {
        List<Map<String, String>> rows;
        List<String> headers;
        long fetchedAt;

        long now = System.currentTimeMillis();
        if (cachedExternalRows != null && csvUrl.equals(cachedExternalUrl) && (now - externalCacheTime) < CACHE_TTL) {
            rows = cachedExternalRows;
            headers = cachedExternalHeaders;
            fetchedAt = externalCacheTime;
        } else {
            synchronized (LeaderboardServlet.class) {
                if (cachedExternalRows != null && csvUrl.equals(cachedExternalUrl)
                        && (System.currentTimeMillis() - externalCacheTime) < CACHE_TTL) {
                    rows = cachedExternalRows;
                    headers = cachedExternalHeaders;
                    fetchedAt = externalCacheTime;
                } else {
                    URL url = new URL(csvUrl);
                    URLConnection conn = url.openConnection();
                    conn.setConnectTimeout(5000);
                    conn.setReadTimeout(8000);
                    conn.setRequestProperty("User-Agent", "Examora/1.0");

                    CSVFormat format = CSVFormat.DEFAULT.builder()
                            .setHeader()
                            .setSkipHeaderRecord(true)
                            .setTrim(true)
                            .build();

                    try (Reader reader = new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8);
                         CSVParser parser = format.parse(reader)) {
                        headers = new ArrayList<>(parser.getHeaderNames());
                        rows = new ArrayList<>();
                        for (CSVRecord record : parser) {
                            Map<String, String> row = new LinkedHashMap<>();
                            for (String h : headers) {
                                row.put(h, record.isSet(h) ? record.get(h) : "");
                            }
                            rows.add(row);
                        }
                    }

                    attachTags(rows, headers);
                    cachedExternalRows = rows;
                    cachedExternalHeaders = headers;
                    cachedExternalUrl = csvUrl;
                    externalCacheTime = System.currentTimeMillis();
                    fetchedAt = externalCacheTime;
                }
            }
        }

        LeaderboardData data = new LeaderboardData();
        data.headers = headers;
        data.rows = rows;
        data.quizTitles = Collections.emptyMap();
        data.fetchedAt = new Date(fetchedAt);
        data.isLocal = false;
        data.sourceLabel = "Google Sheets (CSV)";
        return data;
    }

    /**
     * Build leaderboard strictly from local MySQL data:
     * {@link UserPointsDAO#getLeaderboard(int, String)} + peserta users + completed quiz submissions.
     */
    LeaderboardData buildLocalLeaderboardData() throws SQLException {
        List<User> peserta = safeList(userDAO.findByRole("peserta"));
        Map<Integer, User> pesertaById = new LinkedHashMap<>();
        for (User u : peserta) {
            if (u != null && u.getId() != null) {
                pesertaById.put(u.getId(), u);
            }
        }

        List<UserPoints> leaderboardPoints = safeList(userPointsDAO.getLeaderboard(LOCAL_LIMIT, "all_time"));
        Map<Integer, Integer> pointsByUserId = new HashMap<>();
        for (UserPoints up : leaderboardPoints) {
            if (up == null || up.getUserId() == null) continue;
            // Only keep peserta (or all entries if no peserta list was present, e.g. minimal mocks)
            if (!pesertaById.isEmpty() && !pesertaById.containsKey(up.getUserId())) {
                continue;
            }
            int pts = up.getTotalPoints() != null ? up.getTotalPoints() : 0;
            pointsByUserId.merge(up.getUserId(), pts, Math::max);
            if (!pesertaById.containsKey(up.getUserId())) {
                User synthetic = new User();
                synthetic.setId(up.getUserId());
                synthetic.setName(up.getUserName() != null ? up.getUserName() : "Peserta #" + up.getUserId());
                pesertaById.put(up.getUserId(), synthetic);
            }
        }

        // Include achievement points cached on users table if higher
        for (User u : pesertaById.values()) {
            int userTblPts = u.getTotalPoints() != null ? u.getTotalPoints() : 0;
            if (userTblPts > 0) {
                pointsByUserId.merge(u.getId(), userTblPts, Math::max);
            }
        }

        // Gather completed submissions & non-test quizzes
        Map<Integer, Quiz> quizById = new LinkedHashMap<>();
        if (quizDAO != null) {
            for (Quiz q : safeList(quizDAO.findAll())) {
                if (q != null && q.getId() != null && !isTestQuiz(q.getTitle())) {
                    quizById.put(q.getId(), q);
                }
            }
        }

        Map<Integer, Map<Integer, Double>> scoresByUserAndQuiz = new HashMap<>();
        List<Integer> activeQuizOrder = new ArrayList<>();
        if (submissionDAO != null) {
            for (Submission sub : safeList(submissionDAO.findAll())) {
                if (sub == null || !sub.isCompleted()) continue;
                Integer uid = sub.getUserId();
                Integer qid = sub.getQuizId();
                if (uid == null || qid == null) continue;
                if (!pesertaById.isEmpty() && !pesertaById.containsKey(uid)) continue;
                if (!quizById.isEmpty() && !quizById.containsKey(qid)) continue;

                double score = sub.getScore() != null ? sub.getScore() : 0.0;
                scoresByUserAndQuiz
                        .computeIfAbsent(uid, k -> new HashMap<>())
                        .merge(qid, score, Math::max);
                if (!activeQuizOrder.contains(qid) && activeQuizOrder.size() < MAX_QUIZ_COLUMNS) {
                    activeQuizOrder.add(qid);
                }
            }
        }

        List<String> headers = new ArrayList<>();
        headers.add("Nama");
        Map<String, String> quizTitles = new LinkedHashMap<>();
        Map<Integer, String> quizColByQuizId = new LinkedHashMap<>();
        for (int i = 0; i < activeQuizOrder.size(); i++) {
            String col = String.valueOf(i + 1);
            Integer qid = activeQuizOrder.get(i);
            headers.add(col);
            quizColByQuizId.put(qid, col);
            Quiz q = quizById.get(qid);
            quizTitles.put(col, q != null && q.getTitle() != null ? q.getTitle() : "Quiz #" + qid);
        }
        headers.add("Total");
        if (!activeQuizOrder.isEmpty()) {
            headers.add("Rata\u00b2");
        }

        List<LocalEntry> entries = new ArrayList<>();
        for (User student : pesertaById.values()) {
            Integer uid = student.getId();
            Map<Integer, Double> qScores = scoresByUserAndQuiz.getOrDefault(uid, Collections.emptyMap());
            double quizSum = 0.0;
            int quizCount = 0;
            for (Integer qid : activeQuizOrder) {
                Double s = qScores.get(qid);
                if (s != null) {
                    quizSum += s;
                    quizCount++;
                }
            }
            double quizAvg = quizCount > 0 ? (quizSum / quizCount) : 0.0;
            int gamificationPts = pointsByUserId.getOrDefault(uid, 0);
            // Peringkat murni dari NILAI QUIZ yang dikerjakan (bukan poin gamifikasi).
            double displayTotal = quizSum;

            LocalEntry entry = new LocalEntry();
            entry.user = student;
            entry.qScores = qScores;
            entry.quizSum = quizSum;
            entry.quizCount = quizCount;
            entry.quizAvg = quizAvg;
            entry.gamificationPts = gamificationPts;
            entry.displayTotal = displayTotal;
            entries.add(entry);
        }

        entries.sort((a, b) -> {
            int cmp = Double.compare(b.displayTotal, a.displayTotal);
            if (cmp != 0) return cmp;
            cmp = Double.compare(b.quizAvg, a.quizAvg);
            if (cmp != 0) return cmp;
            cmp = Integer.compare(b.gamificationPts, a.gamificationPts);
            if (cmp != 0) return cmp;
            String na = a.user.getName() != null ? a.user.getName() : "";
            String nb = b.user.getName() != null ? b.user.getName() : "";
            return na.compareToIgnoreCase(nb);
        });

        List<Map<String, String>> rows = new ArrayList<>();
        for (LocalEntry e : entries) {
            Map<String, String> row = new LinkedHashMap<>();
            row.put("Nama", e.user.getName() != null ? e.user.getName() : "Peserta #" + e.user.getId());
            for (Map.Entry<Integer, String> qc : quizColByQuizId.entrySet()) {
                Double s = e.qScores.get(qc.getKey());
                row.put(qc.getValue(), s != null ? formatScoreForJsp(s) : "");
            }
            row.put("Total", formatScoreForJsp(e.displayTotal));
            if (!activeQuizOrder.isEmpty()) {
                row.put("Rata\u00b2", e.quizCount > 0 ? formatScoreForJsp(e.quizAvg) : "");
            }
            row.put("_tag", e.user.getTag() != null ? e.user.getTag().trim() : "");
            row.put("_email", e.user.getEmail() != null ? e.user.getEmail() : "");
            rows.add(row);
        }

        LeaderboardData data = new LeaderboardData();
        data.headers = headers;
        data.rows = rows;
        data.quizTitles = quizTitles;
        data.fetchedAt = new Date();
        data.isLocal = true;
        data.sourceLabel = "Database Lokal Exatuy";
        return data;
    }

    /**
     * Filter baris leaderboard: per tag ("" / "all" / "unmatched" / nama tag) lalu
     * pencarian nama/email (mengandung, abaikan huruf besar-kecil). Dipakai {@code doGet}
     * dan diuji terpisah.
     */
    static List<Map<String, String>> filterRows(List<Map<String, String>> rows,
                                                String tagFilter, String searchQuery) {
        List<Map<String, String>> result = new ArrayList<>();
        if (rows == null) return result;

        String fTag = tagFilter == null ? "" : tagFilter;
        boolean filterByTag = !fTag.isEmpty() && !"all".equalsIgnoreCase(fTag);
        boolean unmatchedOnly = "unmatched".equalsIgnoreCase(fTag);
        String needle = searchQuery == null ? "" : searchQuery.trim().toLowerCase(ID_LOCALE);

        for (Map<String, String> row : rows) {
            String t = row.get("_tag");
            if (unmatchedOnly) {
                if (t != null && !t.isEmpty()) continue;
            } else if (filterByTag) {
                if (!fTag.equals(t)) continue;
            }

            if (!needle.isEmpty()) {
                String name = row.get("Nama");
                String email = row.get("_email");
                boolean match = (name != null && name.toLowerCase(ID_LOCALE).contains(needle))
                        || (email != null && email.toLowerCase(ID_LOCALE).contains(needle));
                if (!match) continue;
            }
            result.add(row);
        }
        return result;
    }

    /** Format score using comma decimal so common/leaderboard.jsp parseScore/fmtNum parses accurately. */
    static String formatScoreForJsp(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.005) {
            return String.valueOf((int) Math.rint(value));
        }
        return String.format(ID_LOCALE, "%.2f", value);
    }

    private static boolean isTestQuiz(String title) {
        return title != null && title.trim().toLowerCase(Locale.ROOT).startsWith("test quiz");
    }

    private static <T> List<T> safeList(List<T> list) {
        return list != null ? list : Collections.emptyList();
    }

    private void attachTags(List<Map<String, String>> rows, List<String> headers) {
        String nameCol = null, emailCol = null;
        for (String h : headers) {
            String hl = h.toLowerCase().trim();
            if (emailCol == null && (hl.equals("email") || hl.contains("email"))) emailCol = h;
            else if (nameCol == null && (hl.contains("nama") || hl.contains("name"))) nameCol = h;
        }
        if (nameCol == null && !headers.isEmpty()) nameCol = headers.get(0);

        Map<String, String> emailToTag = new HashMap<>();
        Map<String, String> nameToTag = new HashMap<>();
        try {
            List<User> peserta = userDAO.findByRole("peserta");
            for (User u : peserta) {
                if (u.getEmail() != null && !u.getEmail().isEmpty()) {
                    emailToTag.put(u.getEmail().trim().toLowerCase(), u.getTag());
                }
                String n = normalizeName(u.getName());
                if (!n.isEmpty()) {
                    nameToTag.put(n, u.getTag());
                }
            }
        } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Gagal mencocokkan tag leaderboard", e);
        }

        for (Map<String, String> row : rows) {
            String tag = "";
            String email = emailCol != null ? row.get(emailCol) : null;
            if (email != null && !email.isEmpty()) {
                tag = emailToTag.get(email.trim().toLowerCase());
            }
            if ((tag == null || tag.isEmpty()) && nameCol != null) {
                String nm = normalizeName(row.get(nameCol));
                if (!nm.isEmpty()) {
                    tag = nameToTag.get(nm);
                }
            }
            row.put("_tag", tag == null ? "" : tag);
        }
    }

    private static String normalizeName(String s) {
        if (s == null) return "";
        return s.toLowerCase()
                .replaceAll("[\\u200b-\\u200f\\u2028\\u2029\\ufeff]", "")
                .replaceAll("[^a-z0-9 ]", " ")
                .replaceAll("\\s+", " ")
                .trim();
    }

    public static void clearCache() {
        synchronized (LeaderboardServlet.class) {
            cachedExternalRows = null;
            cachedExternalHeaders = null;
            cachedExternalUrl = null;
            externalCacheTime = 0;
        }
    }

    static class LeaderboardData {
        List<String> headers = new ArrayList<>();
        List<Map<String, String>> rows = new ArrayList<>();
        Map<String, String> quizTitles = new LinkedHashMap<>();
        Date fetchedAt = new Date();
        boolean isLocal = true;
        String sourceLabel = "Database Lokal Exatuy";
        String warning = null;
    }

    private static class LocalEntry {
        User user;
        Map<Integer, Double> qScores;
        double quizSum;
        int quizCount;
        double quizAvg;
        int gamificationPts;
        double displayTotal;
    }
}
