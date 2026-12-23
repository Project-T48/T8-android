package com.project_t48.t8.fonction;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;

import java.util.concurrent.TimeUnit;

/**
 * The sentences of the profile's « Cercle » screen: the 13th circle warning and the list of benefits (what the
 * current circle, then the former one, allows to send).
 *
 * <h2>Why</h2>
 * These lines were assembled by fourteen « start + number + end » concatenations in {@code
 * adapterInflaterFragmentResumeUser} (RS-40): the word order was frozen in the code, nothing agreed in number (« 1
 * minutes », « 4.0 signalement ») and a text could not be translated. Each sentence is now a resource with parameters
 * or a {@code <plurals>} (a noun following a number agrees with it), and the choice of the lines to write is here,
 * outside the adapter, hence checkable.
 *
 * <p>Each line ends with a line break: the caller concatenates the warning and the benefits, and knows there is
 * nothing to show when the result is empty.
 */
public final class CircleRulesText {

    /**
     * An account's rights, as HiF computed them ({@code fonctionCompilCircleRule}). A rule at zero is not granted:
     * its line is not written.
     *
     * @param sizeMb        the size of an image, in megabytes
     * @param timeDisplayMs the duration of a media and that of the display of messages, in milliseconds
     * @param number        the number of media per message
     * @param usersConvers  the number of people in a private group
     */
    public record Rule(int sizeMb, long timeDisplayMs, int number, int usersConvers) {
    }

    /**
     * The tier of the last fall, while it lasts (HiF UNDERGROUND.md §6.2).
     *
     * @param tier  the tier reached, from 1 to {@code count}
     * @param count the number of tiers of this HiF; the last one is the 13th circle
     */
    public record Tier(int tier, int count) {
    }

    private CircleRulesText() {
    }

    /**
     * The warning of an account in a tier: among the fallen, or in the 13th circle for the last one.
     */
    @NonNull
    public static String warning(@NonNull StringSource texts, @NonNull Tier tier) {
        return texts.string(tier.tier() >= tier.count() ? R.string.circle_warning_13th : R.string.circle_warning_tier,
                tier.tier(), tier.count()) + "\n";
    }

    /**
     * One line per benefit granted, in order: images, videos, sounds, media per message, people per private group,
     * display time. Empty if the rule grants nothing.
     *
     * @param images this circle allows sending images
     * @param videos this circle allows sending videos
     * @param sounds this circle allows sending sounds
     */
    @NonNull
    public static String advantages(@NonNull StringSource texts, boolean images, boolean videos, boolean sounds,
                                    @NonNull Rule rule) {
        final StringBuilder lines = new StringBuilder();
        if (images && rule.sizeMb() != 0) {
            line(lines, texts.string(R.string.circle_advantage_image, rule.sizeMb()));
        }
        // a media's duration is in minutes (the text announces it) whereas the rule is in milliseconds
        final int mediaMinutes = clamp(TimeUnit.MILLISECONDS.toMinutes(rule.timeDisplayMs()));
        if (videos && rule.timeDisplayMs() != 0) {
            line(lines, texts.quantity(R.plurals.circle_advantage_video, mediaMinutes, mediaMinutes));
        }
        if (sounds && rule.timeDisplayMs() != 0) {
            line(lines, texts.quantity(R.plurals.circle_advantage_sound, mediaMinutes, mediaMinutes));
        }
        if (rule.number() != 0) {
            line(lines, texts.quantity(R.plurals.circle_advantage_number, rule.number(), rule.number()));
        }
        if (rule.usersConvers() != 0) {
            line(lines, texts.quantity(R.plurals.circle_advantage_users, rule.usersConvers(), rule.usersConvers()));
        }
        if (rule.timeDisplayMs() != 0) {
            final int hours = clamp(TimeUnit.MILLISECONDS.toHours(rule.timeDisplayMs()));
            line(lines, texts.quantity(R.plurals.circle_advantage_hours, hours, hours));
        }
        return lines.toString();
    }

    private static void line(@NonNull StringBuilder lines, @NonNull String text) {
        lines.append(text).append('\n');
    }

    /**
     * A {@code <plurals>} quantity is an integer: an absurd duration does not overflow into a negative.
     */
    private static int clamp(long value) {
        return (int) Math.max(Integer.MIN_VALUE, Math.min(Integer.MAX_VALUE, value));
    }
}
