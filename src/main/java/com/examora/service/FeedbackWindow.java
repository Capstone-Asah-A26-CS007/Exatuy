package com.examora.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;

public final class FeedbackWindow {

    public static final ZoneId ZONE_ID =
            ZoneId.of("Asia/Jakarta");

    public static final int DEFAULT_START_DAY = 25;

    private FeedbackWindow() {
        // Utility class
    }

    public static LocalDate today() {
        return LocalDate.now(ZONE_ID);
    }

    public static YearMonth currentPeriod() {
        return YearMonth.from(today());
    }

    public static YearMonth currentPeriod(LocalDate date) {
        return YearMonth.from(date);
    }

    public static String currentPeriodKey() {
        return currentPeriod().toString();
    }

    public static int normalizeStartDay(int configuredStartDay) {
        if (configuredStartDay < 1 || configuredStartDay > 31) {
            return DEFAULT_START_DAY;
        }

        return configuredStartDay;
    }

    public static int getWindowStartDay(
            YearMonth period, int configuredStartDay) {

        int startDay = normalizeStartDay(configuredStartDay);

        return Math.min(startDay, period.lengthOfMonth());
    }

    public static int getWindowEndDay(YearMonth period) {
        return period.lengthOfMonth();
    }

    public static boolean isWithinWindow(
            LocalDate date, int configuredStartDay) {

        YearMonth period = YearMonth.from(date);

        int startDay = getWindowStartDay(
                period, configuredStartDay);

        return date.getDayOfMonth() >= startDay;
    }

    public static boolean isWithinWindow(int configuredStartDay) {
        return isWithinWindow(today(), configuredStartDay);
    }
}