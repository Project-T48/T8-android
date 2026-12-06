package com.project_t48.t8.fonction;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;

/**
 * Le temps écoulé (ou restant), écrit en toutes lettres : « 2 h 05 min », « Il y a quelques secondes ».
 *
 * <p>Ces phrases étaient écrites en français dans {@code fonctionDate} (F-05) : « an(s) »,
 * « jour(s) », et deux fautes (« une heures », « mimute »). Elles viennent maintenant de
 * {@code strings.xml} par un {@link StringSource}, ce qui rend le calcul vérifiable sur la JVM : l'heure
 * courante est un paramètre.
 *
 * <p>Owner, 2026-12-06: the cutting of the old code (its glued pieces and its approximate phrases inside an exact
 * duration) is gone, see {@link #elapsed}.
 */
public final class ElapsedText {

    private static final long SECONDS_PER_YEAR = 31536000L;
    private static final long SECONDS_PER_DAY = 86400L;
    /** Below this, the time is « quelques secondes ». */
    private static final long FEW_SECONDS = 30;

    private ElapsedText() {
    }

    /**
     * The time since {@code millis}, or until it ({@code countdown}), as a sentence: « Il y a 2 h 05 min », « Dans
     * 3 jours 4 h », « Il y a quelques secondes ». Owner, 2026-12-06: « le système de dynamique time est extrêmement
     * buggé » — the pieces were glued (« 3 jours4 h »), a trailing space stayed (« 2 h 05 »), « Il y a moins d'un
     * jour » came inside a countdown or after the years, a countdown already passed gave negative numbers, an unknown
     * date (0) gave « 56 ans ». Now: the two largest units only, spaced, the second left out when nil; « Il y a » for the
     * past, « Dans » for a countdown; an unknown date says so.
     *
     * @param countdown {@code true}: {@code millis} is ahead, what is left is told (« Maintenant » once passed);
     *                  {@code false}: what has passed is told (a date a little ahead, two clocks apart, is « now »)
     */
    @NonNull
    public static String elapsed(@NonNull StringSource texts, long millis, boolean countdown, long nowMillis) {
        if (millis <= 0) return texts.string(R.string.time_unspecified);
        final long seconds = countdown ? (millis - nowMillis) / 1000 : Math.max(0, (nowMillis - millis) / 1000);
        if (countdown && seconds <= 0) return texts.string(R.string.time_now);
        if (seconds < FEW_SECONDS) {
            return texts.string(countdown ? R.string.time_in_few_seconds : R.string.time_few_seconds);
        }
        return texts.string(countdown ? R.string.time_in : R.string.time_ago, duration(texts, seconds));
    }

    /** {@code seconds} as its two largest units: « 2 h 05 min », « 3 jours 4 h », « 1 an », « 40 sec ». */
    @NonNull
    public static String duration(@NonNull StringSource texts, long seconds) {
        final long s = Math.max(0, seconds);
        final long years = s / SECONDS_PER_YEAR;
        final long days = (s % SECONDS_PER_YEAR) / SECONDS_PER_DAY;
        final long hours = (s % SECONDS_PER_DAY) / 3600;
        final long minutes = (s % 3600) / 60;
        final long secs = s % 60;
        if (years > 0) return join(texts.quantity(R.plurals.time_years, (int) years, years),
                days > 0 ? texts.quantity(R.plurals.time_days, (int) days, days) : null);
        if (days > 0) return join(texts.quantity(R.plurals.time_days, (int) days, days),
                hours > 0 ? texts.string(R.string.time_hours_short, hours) : null);
        if (hours > 0) return join(texts.string(R.string.time_hours_short, hours),
                minutes > 0 ? texts.string(R.string.time_minutes_padded, minutes) : null);
        if (minutes > 0) return join(texts.string(R.string.time_minutes_short, minutes),
                secs > 0 ? texts.string(R.string.time_seconds_padded, secs) : null);
        return texts.string(R.string.time_seconds_short, secs);
    }

    /**
     * How often a text of {@link #elapsed} changes, for a screen that keeps it current: every second while seconds
     * show, every minute with the hours, every ten minutes beyond a day.
     */
    public static long refreshMs(long millis, boolean countdown, long nowMillis) {
        final long seconds = Math.abs(countdown ? millis - nowMillis : nowMillis - millis) / 1000;
        if (seconds < 3600) return 1000;
        if (seconds < SECONDS_PER_DAY) return 60_000;
        return 600_000;
    }

    private static String join(@NonNull String first, @androidx.annotation.Nullable String second) {
        return second == null ? first : first + " " + second;
    }

    /**
     * La tranche de temps où tombe {@code millis} : « Il y a moins d'un jour », « Il y a quelques
     * secondes »… Le texte sert aussi de clé de regroupement des lignes d'une conversation (voir
     * {@code MessageRowHolder}) : deux instants de la même tranche donnent exactement le même texte.
     */
    @NonNull
    public static String bucket(@NonNull StringSource texts, long millis, long nowMillis) {
        // bug of 2026-12-01 (« l'erreur temps inconnu »): the slices left holes, where « Temps non spécifié » showed as
        // a separator of the feed — exactly one day (24 to 48 h), one hour (60 to 120 min), one minute (60 to 120 s),
        // 55 s, and past 30 days. Each instant now falls in a slice; only a date not known (0) stays unspecified.
        if (millis <= 0) return texts.string(R.string.time_unspecified);
        final long seconds = Math.abs(nowMillis / 1000 - millis / 1000);
        final long minutes = seconds / 60;
        final long hours = minutes / 60;
        final long days = hours / 24;

        if (days >= 30) {
            return texts.string(R.string.time_more_than_month);
        } else if (days >= 1) {
            return texts.string(R.string.time_less_than_month);
        } else if (hours >= 1) {
            return texts.string(R.string.time_less_than_day);
        } else if (minutes >= 1) {
            return texts.string(R.string.time_less_than_hour);
        } else if (seconds >= 55) {
            return texts.string(R.string.time_about_minute);
        } else {
            return texts.string(R.string.time_few_seconds);
        }
    }
}
