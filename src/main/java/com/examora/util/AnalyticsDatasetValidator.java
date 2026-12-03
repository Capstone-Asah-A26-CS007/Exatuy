package com.examora.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Validasi awal dataset analitik CSV/JSON terhadap Data Dictionary DS
 * ({@code ai-service/data/students_dummy.csv} — FR-006).
 */
public final class AnalyticsDatasetValidator {

    public static final int MAX_BYTES = 5 * 1024 * 1024;
    public static final List<String> REQUIRED_COLUMNS = List.of(
            "student_id",
            "grade_level",
            "attendance_rate",
            "avg_time_per_question",
            "topic_error_rate",
            "completed_exams",
            "avg_score"
    );

    private AnalyticsDatasetValidator() {
    }

    public static ValidationSummary validate(String fileName, byte[] bytes) {
        if (fileName == null || fileName.isBlank()) {
            return ValidationSummary.invalid("Nama berkas wajib diisi.");
        }
        if (bytes == null || bytes.length == 0) {
            return ValidationSummary.invalid("Berkas dataset kosong.");
        }
        if (bytes.length > MAX_BYTES) {
            return ValidationSummary.invalid("Ukuran berkas melebihi batas maksimal 5 MB.");
        }

        String lower = fileName.trim().toLowerCase(Locale.ROOT);
        String text = new String(bytes, StandardCharsets.UTF_8);
        if (text.startsWith("\uFEFF")) {
            text = text.substring(1);
        }

        if (lower.endsWith(".csv")) {
            return validateCsv(text);
        }
        if (lower.endsWith(".json")) {
            return validateJson(text);
        }
        return ValidationSummary.invalid("Format berkas harus .csv atau .json.");
    }

    private static ValidationSummary validateCsv(String csvText) {
        try (CSVParser parser = new CSVParser(new StringReader(csvText), CSVFormat.DEFAULT
                .builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setTrim(true)
                .setIgnoreEmptyLines(true)
                .build())) {
            Set<String> headers = new LinkedHashSet<>();
            for (String h : parser.getHeaderNames()) {
                if (h != null) {
                    headers.add(h.replace("\uFEFF", "").trim().toLowerCase(Locale.ROOT));
                }
            }
            List<String> missing = missingRequiredColumns(headers);
            if (!missing.isEmpty()) {
                return ValidationSummary.invalid(
                        "Kolom wajib tidak ditemukan pada CSV: " + String.join(", ", missing)
                        + ". Wajib sesuai Data Dictionary: " + String.join(", ", REQUIRED_COLUMNS) + ".");
            }

            int rowCount = 0;
            int atRiskPreview = 0;
            double scoreSum = 0;
            for (CSVRecord record : parser) {
                rowCount++;
                String err = validateRowValues(
                        record.get("student_id"),
                        record.get("grade_level"),
                        record.get("attendance_rate"),
                        record.get("avg_time_per_question"),
                        record.get("topic_error_rate"),
                        record.get("completed_exams"),
                        record.get("avg_score"),
                        rowCount);
                if (err != null) {
                    return ValidationSummary.invalid(err);
                }
                double avgScore = Double.parseDouble(record.get("avg_score").trim());
                scoreSum += avgScore;
                if (record.isMapped("at_risk") && "1".equals(record.get("at_risk").trim())) {
                    atRiskPreview++;
                } else if (avgScore < 70.0) {
                    atRiskPreview++;
                }
            }

            if (rowCount == 0) {
                return ValidationSummary.invalid("CSV tidak memiliki baris data siswa.");
            }
            double avgScoreAll = Math.round((scoreSum / rowCount) * 100.0) / 100.0;
            return ValidationSummary.valid("csv", rowCount, new ArrayList<>(headers), atRiskPreview, avgScoreAll);
        } catch (IOException | IllegalArgumentException e) {
            return ValidationSummary.invalid("CSV tidak valid: " + e.getMessage());
        }
    }

    private static ValidationSummary validateJson(String jsonText) {
        try {
            JsonElement root = JsonParser.parseString(jsonText);
            JsonArray arr = extractJsonArray(root);
            if (arr == null || arr.isEmpty()) {
                return ValidationSummary.invalid(
                        "JSON harus berupa array objek siswa atau objek dengan kunci \"records\"/\"students\" yang tidak kosong.");
            }

            Set<String> allKeys = new LinkedHashSet<>();
            int atRiskPreview = 0;
            double scoreSum = 0;
            int rowCount = 0;

            for (JsonElement el : arr) {
                if (!el.isJsonObject()) {
                    return ValidationSummary.invalid("Setiap item JSON pada baris " + (rowCount + 1) + " harus berupa objek.");
                }
                rowCount++;
                JsonObject obj = el.getAsJsonObject();
                Set<String> rowKeys = new LinkedHashSet<>();
                for (String k : obj.keySet()) {
                    rowKeys.add(k.trim().toLowerCase(Locale.ROOT));
                    allKeys.add(k.trim().toLowerCase(Locale.ROOT));
                }
                List<String> missing = missingRequiredColumns(rowKeys);
                if (!missing.isEmpty()) {
                    return ValidationSummary.invalid(
                            "Field wajib tidak ditemukan pada baris " + rowCount + ": " + String.join(", ", missing) + ".");
                }
                String err = validateRowValues(
                        getStr(obj, "student_id"),
                        getStr(obj, "grade_level"),
                        getStr(obj, "attendance_rate"),
                        getStr(obj, "avg_time_per_question"),
                        getStr(obj, "topic_error_rate"),
                        getStr(obj, "completed_exams"),
                        getStr(obj, "avg_score"),
                        rowCount);
                if (err != null) {
                    return ValidationSummary.invalid(err);
                }
                double avgScore = Double.parseDouble(getStr(obj, "avg_score").trim());
                scoreSum += avgScore;
                if (obj.has("at_risk") && !obj.get("at_risk").isJsonNull()) {
                    String ar = obj.get("at_risk").getAsString().trim();
                    if ("1".equals(ar) || "true".equalsIgnoreCase(ar)) atRiskPreview++;
                } else if (avgScore < 70.0) {
                    atRiskPreview++;
                }
            }

            double avgScoreAll = Math.round((scoreSum / rowCount) * 100.0) / 100.0;
            return ValidationSummary.valid("json", rowCount, new ArrayList<>(allKeys), atRiskPreview, avgScoreAll);
        } catch (JsonSyntaxException e) {
            return ValidationSummary.invalid("Format JSON tidak valid.");
        }
    }

    private static JsonArray extractJsonArray(JsonElement root) {
        if (root == null || root.isJsonNull()) return null;
        if (root.isJsonArray()) return root.getAsJsonArray();
        if (root.isJsonObject()) {
            JsonObject obj = root.getAsJsonObject();
            for (String key : List.of("records", "students", "data", "rows")) {
                if (obj.has(key) && obj.get(key).isJsonArray()) {
                    return obj.getAsJsonArray(key);
                }
            }
        }
        return null;
    }

    private static String getStr(JsonObject obj, String key) {
        if (!obj.has(key) || obj.get(key).isJsonNull()) return null;
        return obj.get(key).getAsString();
    }

    private static List<String> missingRequiredColumns(Set<String> present) {
        List<String> missing = new ArrayList<>();
        for (String req : REQUIRED_COLUMNS) {
            if (!present.contains(req)) {
                missing.add(req);
            }
        }
        return missing;
    }

    private static String validateRowValues(String studentId, String gradeLevel, String attendanceRate,
                                            String avgTime, String topicErrorRate, String completedExams,
                                            String avgScore, int rowNum) {
        if (isBlank(studentId)) {
            return "Baris " + rowNum + ": student_id tidak boleh kosong.";
        }
        if (isBlank(gradeLevel)) {
            return "Baris " + rowNum + ": grade_level tidak boleh kosong.";
        }
        Double att = parseRange(attendanceRate, 0.0, 1.0);
        if (att == null) {
            return "Baris " + rowNum + ": attendance_rate harus angka antara 0 dan 1.";
        }
        Double time = parseRange(avgTime, 0.0001, 3600.0);
        if (time == null) {
            return "Baris " + rowNum + ": avg_time_per_question harus angka positif.";
        }
        Double errRate = parseRange(topicErrorRate, 0.0, 1.0);
        if (errRate == null) {
            return "Baris " + rowNum + ": topic_error_rate harus angka antara 0 dan 1.";
        }
        Double exams = parseRange(completedExams, 0.0, 10000.0);
        if (exams == null) {
            return "Baris " + rowNum + ": completed_exams harus angka >= 0.";
        }
        Double score = parseRange(avgScore, 0.0, 100.0);
        if (score == null) {
            return "Baris " + rowNum + ": avg_score harus angka antara 0 dan 100.";
        }
        return null;
    }

    private static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private static Double parseRange(String raw, double min, double max) {
        if (isBlank(raw)) return null;
        try {
            double v = Double.parseDouble(raw.trim());
            if (Double.isNaN(v) || Double.isInfinite(v) || v < min || v > max) {
                return null;
            }
            return v;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static class ValidationSummary {
        private final boolean valid;
        private final String error;
        private final String format;
        private final int rowCount;
        private final List<String> columns;
        private final int atRiskPreviewCount;
        private final double avgScore;

        private ValidationSummary(boolean valid, String error, String format, int rowCount,
                                  List<String> columns, int atRiskPreviewCount, double avgScore) {
            this.valid = valid;
            this.error = error;
            this.format = format;
            this.rowCount = rowCount;
            this.columns = columns;
            this.atRiskPreviewCount = atRiskPreviewCount;
            this.avgScore = avgScore;
        }

        static ValidationSummary invalid(String error) {
            return new ValidationSummary(false, error, null, 0, List.of(), 0, 0.0);
        }

        static ValidationSummary valid(String format, int rowCount, List<String> columns,
                                       int atRiskPreviewCount, double avgScore) {
            return new ValidationSummary(true, null, format, rowCount, columns, atRiskPreviewCount, avgScore);
        }

        public boolean isValid() { return valid; }
        public String getError() { return error; }
        public String getFormat() { return format; }
        public int getRowCount() { return rowCount; }
        public List<String> getColumns() { return columns; }
        public int getAtRiskPreviewCount() { return atRiskPreviewCount; }
        public double getAvgScore() { return avgScore; }

        public JsonObject toJson() {
            JsonObject obj = new JsonObject();
            obj.addProperty("valid", valid);
            if (format != null) obj.addProperty("format", format);
            obj.addProperty("rows", rowCount);
            obj.addProperty("atRiskPreview", atRiskPreviewCount);
            obj.addProperty("avgScore", avgScore);
            JsonArray cols = new JsonArray();
            for (String c : columns) cols.add(c);
            obj.add("columns", cols);
            return obj;
        }
    }
}
