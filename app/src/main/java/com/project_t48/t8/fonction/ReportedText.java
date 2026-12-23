package com.project_t48.t8.fonction;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;
import com.projectt48.T6.model.modelReportedUser;

/**
 * The sentences seen by a user whose reports made them fall: the tier HiF gave, for how long, and what it changes. The
 * choice of the sentence is here, outside the classes that talk to the server, hence checkable.
 *
 * <p>HiF decides (HiF UNDERGROUND.md §6.2): each fall leads to a tier, among 3, 4 or 5. A temporary tier keeps the
 * account among « Les déchus », where it reads and writes everywhere; the last one is the 13th circle, where it only
 * reads and writes with the banished and with those who chose to see it. T8 only says so.
 */
public final class ReportedText {

    private static final long HOUR_MS = 3_600_000L;
    private static final long HOURS_IN_DAY = 24;
    /** From two days on, the time left is said in days. */
    private static final long DAYS_FROM_HOURS = 2 * HOURS_IN_DAY;

    private ReportedText() {
    }

    /**
     * What an account in a tier is told: the reason, its tier and the time it has left, then what the tier changes.
     *
     * @param now the time of display
     */
    @NonNull
    public static String tier(@NonNull StringSource texts, @NonNull modelReportedUser report, long now) {
        final int tier = report.getTier();
        final int count = report.getTierCount();
        final String left = timeLeft(texts, (report.getTierUntil() - now) / HOUR_MS);
        final StringBuilder text = new StringBuilder(texts.string(R.string.reported_reason)).append('\n');
        if (tier >= count) {
            return text.append(texts.string(R.string.reported_last_tier, tier, count, left)).append('\n')
                    .append(texts.string(R.string.reported_scope)).toString();
        }
        text.append(texts.string(R.string.reported_tier, tier, count, left)).append('\n');
        if (tier == count - 1) text.append(texts.string(R.string.reported_tier_before_last)).append('\n');
        return text.append(texts.string(R.string.reported_tier_scope)).toString();
    }

    /** The short line told while the application is running: the tier, and where the details are. */
    @NonNull
    public static String tierShort(@NonNull StringSource texts, @NonNull modelReportedUser report) {
        final int tier = report.getTier();
        final int count = report.getTierCount();
        return texts.string(tier >= count ? R.string.reported_banned_short : R.string.reported_tier_short, tier, count);
    }

    /** The time left: « 180 jours », « 23 heures », « moins d'une heure ». */
    @NonNull
    static String timeLeft(@NonNull StringSource texts, long hours) {
        if (hours < DAYS_FROM_HOURS) return hoursLeft(texts, hours);
        final int days = (int) Math.min(hours / HOURS_IN_DAY, Integer.MAX_VALUE);
        return texts.quantity(R.plurals.reported_days, days, days);
    }

    /**
     * The time left, in hours made to agree: « 23 heures », « 1 heure », « moins d'une heure ».
     */
    @NonNull
    static String hoursLeft(@NonNull StringSource texts, long hours) {
        if (hours <= 0) return texts.string(R.string.reported_hours_under_one);
        final int count = (int) Math.min(hours, Integer.MAX_VALUE);
        return texts.quantity(R.plurals.reported_hours, count, count);
    }

}
