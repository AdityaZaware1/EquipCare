package com.equipcare.common.report;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Phase 7: small calculations shared by the report endpoints (logistics and rental reports),
 * so every report rounds percentages and builds its month list in the same way.
 */
public final class ReportMath {

    /** Month labels are always English short names ("Jul"), like the rest of the UI text. */
    private static final Locale LABEL_LOCALE = Locale.ENGLISH;

    private static final int PERCENT = 100;

    private ReportMath() {
    }

    /** Whole-number percentage of part / total, rounded half up. 0 when total is 0 (no division by zero). */
    public static int percent(long part, long total) {
        if (total <= 0) {
            return 0;
        }
        return BigDecimal.valueOf(part * PERCENT)
                .divide(BigDecimal.valueOf(total), 0, RoundingMode.HALF_UP)
                .intValue();
    }

    /** Rounds to 1 decimal place, half up (for "average hours" and "average days"). */
    public static double roundToOneDecimal(double value) {
        return BigDecimal.valueOf(value).setScale(1, RoundingMode.HALF_UP).doubleValue();
    }

    /**
     * The last N months up to and including the current month, OLDEST first.
     * Example: current 2026-12, count 3 -> [2026-10, 2026-11, 2026-12].
     * Every month is in the list, also months without any data (the report shows them as 0).
     */
    public static List<YearMonth> lastMonths(YearMonth currentMonth, int count) {
        List<YearMonth> months = new ArrayList<>();
        for (int monthsBack = count - 1; monthsBack >= 0; monthsBack--) {
            months.add(currentMonth.minusMonths(monthsBack));
        }
        return months;
    }

    /** Short month name for a chart label, for example "Jul". */
    public static String monthLabel(YearMonth month) {
        return month.getMonth().getDisplayName(TextStyle.SHORT, LABEL_LOCALE);
    }

    /** Turns an enum value into display text: "RETURN_REQUESTED" -> "Return Requested". */
    public static String enumLabel(String enumName) {
        StringBuilder label = new StringBuilder();
        for (String word : enumName.toLowerCase(LABEL_LOCALE).split("_")) {
            if (word.isEmpty()) {
                continue;
            }
            if (label.length() > 0) {
                label.append(' ');
            }
            label.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
        }
        return label.toString();
    }
}
