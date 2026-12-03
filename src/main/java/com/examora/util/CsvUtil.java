package com.examora.util;

/**
 * Shared CSV utility with formula injection protection (F4).
 *
 * <p>Prevents spreadsheet applications (Excel, Google Sheets, LibreOffice Calc)
 * from interpreting cell values beginning with formula triggers
 * ({@code =}, {@code +}, {@code -}, {@code @}, tab, or carriage return) as formulas.</p>
 */
public final class CsvUtil {

    private static final String FORMULA_PREFIXES = "=+-@\t\r";

    private CsvUtil() {
    }

    /**
     * Escapes a single CSV cell value: prefixes dangerous leading formula characters
     * with an apostrophe ({@code '}) and quotes values containing commas, quotes, or newlines.
     */
    public static String escape(String value) {
        if (value == null) {
            return "";
        }
        String v = value;
        if (!v.isEmpty()) {
            String trimmedLeading = stripLeadingSpaces(v);
            if (FORMULA_PREFIXES.indexOf(v.charAt(0)) >= 0
                    || (!trimmedLeading.isEmpty() && FORMULA_PREFIXES.indexOf(trimmedLeading.charAt(0)) >= 0)) {
                v = "'" + v;
            }
        }
        if (v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r")) {
            return "\"" + v.replace("\"", "\"\"") + "\"";
        }
        return v;
    }

    private static String stripLeadingSpaces(String s) {
        int i = 0;
        while (i < s.length() && s.charAt(i) == ' ') {
            i++;
        }
        return s.substring(i);
    }
}
