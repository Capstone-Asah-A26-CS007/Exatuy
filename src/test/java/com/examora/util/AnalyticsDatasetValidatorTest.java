package com.examora.util;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class AnalyticsDatasetValidatorTest {

    @Test
    void acceptsValidCsvMatchingDataDictionary() {
        String csv = "student_id,nama_anonim,grade_level,attendance_rate,avg_time_per_question,topic_error_rate,completed_exams,avg_score,at_risk\n"
                + "1,Siswa 01,SD-4,0.85,48.0,0.32,4,82.0,0\n"
                + "2,Siswa 02,SMP-8,0.60,72.5,0.68,3,58.0,1\n";

        AnalyticsDatasetValidator.ValidationSummary summary =
                AnalyticsDatasetValidator.validate("students.csv", csv.getBytes(StandardCharsets.UTF_8));

        assertTrue(summary.isValid());
        assertEquals("csv", summary.getFormat());
        assertEquals(2, summary.getRowCount());
        assertEquals(1, summary.getAtRiskPreviewCount());
        assertEquals(70.0, summary.getAvgScore());
    }

    @Test
    void rejectsCsvMissingRequiredColumns() {
        String csv = "student_id,grade_level,avg_score\n1,SD-4,80\n";

        AnalyticsDatasetValidator.ValidationSummary summary =
                AnalyticsDatasetValidator.validate("bad.csv", csv.getBytes(StandardCharsets.UTF_8));

        assertFalse(summary.isValid());
        assertTrue(summary.getError().contains("attendance_rate"));
        assertTrue(summary.getError().contains("topic_error_rate"));
    }

    @Test
    void rejectsOutOfRangeNumericValues() {
        String csv = "student_id,grade_level,attendance_rate,avg_time_per_question,topic_error_rate,completed_exams,avg_score\n"
                + "1,SD-4,1.5,45,0.2,3,80\n";

        AnalyticsDatasetValidator.ValidationSummary summary =
                AnalyticsDatasetValidator.validate("bad_range.csv", csv.getBytes(StandardCharsets.UTF_8));

        assertFalse(summary.isValid());
        assertTrue(summary.getError().contains("attendance_rate"));
    }

    @Test
    void acceptsValidJsonRecords() {
        String json = "[{\"student_id\":1,\"grade_level\":\"SD-5\",\"attendance_rate\":0.9,"
                + "\"avg_time_per_question\":40,\"topic_error_rate\":0.25,\"completed_exams\":5,\"avg_score\":88}]";

        AnalyticsDatasetValidator.ValidationSummary summary =
                AnalyticsDatasetValidator.validate("students.json", json.getBytes(StandardCharsets.UTF_8));

        assertTrue(summary.isValid());
        assertEquals("json", summary.getFormat());
        assertEquals(1, summary.getRowCount());
        assertEquals(0, summary.getAtRiskPreviewCount());
    }

    @Test
    void rejectsUnsupportedExtension() {
        AnalyticsDatasetValidator.ValidationSummary summary =
                AnalyticsDatasetValidator.validate("notes.txt", "hello".getBytes(StandardCharsets.UTF_8));

        assertFalse(summary.isValid());
        assertTrue(summary.getError().contains(".csv atau .json"));
    }
}
