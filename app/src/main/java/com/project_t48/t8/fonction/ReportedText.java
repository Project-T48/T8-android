package com.project_t48.t8.fonction;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;
import com.projectt48.T6.model.modelReportedUser;

/**
 * The sentences seen by a user placed in the 13th circle: what is happening to them, and for how long.
 *
 * <h2>Why</h2>
 * These texts were elements of the {@code value_reported} and {@code value_reported_finish} arrays, read by index and
 * glued to one another in {@code fonctionUser} and {@code serviceStartWebSocket} (RS-40). Each message is now a
 * resource, and the choice of the sentence is here, outside the classes that talk to the server, hence checkable.
 *
 * <p>HiF decides on the banishment (HiF APRES-TESTS.md §11): reports of the account weighted by the circle of their
 * author, level 1 for 24 h, 2 for 72 h, 3 for a week, 4 forever. The account keeps its connection; it now only reads
 * and writes with the banished and with those who chose to see the 13th circle. T8 only says so.
 */
public final class ReportedText {

    /**
     * The level from which the 13th circle is permanent.
     */
    static final int PERMANENT_FROM = 4;

    /**
     * At level 3 the banishment still lasts a week, but the text reminds that level 4 will be permanent.
     */
    static final int LAST_WARNING = 3;

    private static final long HOUR_MS = 3_600_000L;

    private ReportedText() {
    }

    /**
     * What a banished account is told: the reason, its level and the time it has left, or the permanent entry, then
     * what the 13th circle changes.
     *
     * @param level the level HiF gave (1 to 4)
     * @param until the end of the banishment, {@link modelReportedUser#FOREVER} for ever
     * @param now   the time of display
     */
    @NonNull
    public static String banned(@NonNull StringSource texts, int level, long until, long now) {
        final String reason = texts.string(R.string.reported_reason) + "\n";
        final String scope = "\n" + texts.string(R.string.reported_scope);
        if (until == modelReportedUser.FOREVER || level >= PERMANENT_FROM) {
            return reason + texts.string(R.string.reported_permanent) + scope;
        }
        final String left = hoursLeft(texts, (until - now) / HOUR_MS);
        return reason + texts.string(level >= LAST_WARNING ? R.string.reported_long_ban : R.string.reported_short_ban,
                level, left) + scope;
    }

    /** The short line told while the application is running: the level, and where the details are. */
    @NonNull
    public static String bannedShort(@NonNull StringSource texts, int level) {
        return texts.string(R.string.reported_banned_short, level);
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
