package com.examora.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CsvUtilTest {

    @Test
    void handlesNullEmptyAndPlainStrings() {
        assertEquals("", CsvUtil.escape(null));
        assertEquals("", CsvUtil.escape(""));
        assertEquals("Budi Santoso", CsvUtil.escape("Budi Santoso"));
    }

    @Test
    void neutralizesFormulaInjectionPrefixes() {
        assertEquals("'=SUM(A1:A2)", CsvUtil.escape("=SUM(A1:A2)"));
        assertEquals("'+cmd|'/C calc'!A0", CsvUtil.escape("+cmd|'/C calc'!A0"));
        assertEquals("'-1+1", CsvUtil.escape("-1+1"));
        assertEquals("'@SUM(1+1)", CsvUtil.escape("@SUM(1+1)"));
        assertEquals("'\t=1+1", CsvUtil.escape("\t=1+1"));
        assertEquals("\"'\r=1+1\"", CsvUtil.escape("\r=1+1"));
        assertEquals("' =HYPERLINK(\"\"http://evil\"\",\"\"klik\"\")",
                quoteWrapped(" =HYPERLINK(\"http://evil\",\"klik\")"));
    }

    @Test
    void escapesCommasQuotesNewlinesAndFormulaTogether() {
        assertEquals("\"'=HYPERLINK(\"\"http://evil.example\"\",\"\"klik\"\")\"",
                CsvUtil.escape("=HYPERLINK(\"http://evil.example\",\"klik\")"));
        assertEquals("\"Halo, \"\"Exatuy\"\"\"", CsvUtil.escape("Halo, \"Exatuy\""));
        assertEquals("\"Baris 1\nBaris 2\"", CsvUtil.escape("Baris 1\nBaris 2"));
        assertEquals("\"Baris 1\rBaris 2\"", CsvUtil.escape("Baris 1\rBaris 2"));
    }

    private static String quoteWrapped(String raw) {
        String escaped = CsvUtil.escape(raw);
        if (escaped.startsWith("\"") && escaped.endsWith("\"")) {
            return escaped.substring(1, escaped.length() - 1);
        }
        return escaped;
    }
}
