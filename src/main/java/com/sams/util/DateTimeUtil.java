package com.sams.util;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

public final class DateTimeUtil {

    private static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter DISPLAY_DATE_TIME = DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a");

    private DateTimeUtil() {
    }

    public static LocalDate today(String timezone) {
        return LocalDate.now(ZoneId.of(timezone != null && !timezone.isBlank() ? timezone : "Asia/Kolkata"));
    }

    public static String formatDate(LocalDate date) {
        return date == null ? "-" : DISPLAY_DATE.format(date);
    }

    public static String formatInstant(Instant instant, String timezone) {
        if (instant == null) {
            return "-";
        }
        ZoneId zone = ZoneId.of(timezone != null && !timezone.isBlank() ? timezone : "Asia/Kolkata");
        return DISPLAY_DATE_TIME.format(instant.atZone(zone));
    }

    public static double roundOneDecimal(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return 0.0;
        }
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    public static double roundTwoDecimals(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return 0.0;
        }
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    public static String safeTrim(String value) {
        return value == null ? null : value.trim();
    }

    public static String safeTrimOrEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}
