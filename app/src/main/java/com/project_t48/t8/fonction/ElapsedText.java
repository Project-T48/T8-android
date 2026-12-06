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
 * <p>Le découpage en années, jours, heures, minutes et secondes, l'ordre des morceaux et leurs
 * espaces sont ceux de l'ancien code, volontairement : seuls les mots ont changé de place.
 */
public final class ElapsedText {

    private static final long SECONDS_PER_YEAR = 31536000L;
    private static final long SECONDS_PER_DAY = 86400L;

    private ElapsedText() {
    }

    /**
     * Le temps entre {@code millis} et {@code nowMillis}, par exemple « 2 h 05 min 03 sec ».
     *
     * @param countdown {@code true} : {@code millis} est dans le futur et on compte ce qui reste ;
     *                  {@code false} : on compte ce qui s'est écoulé, quel que soit le sens
     */
    @NonNull
    public static String elapsed(@NonNull StringSource texts, long millis, boolean countdown, long nowMillis) {
        long seconds = millis;
        if (countdown) {
            seconds = (seconds / 1000) - (nowMillis / 1000);
        } else {
            seconds = Math.abs(nowMillis / 1000 - seconds / 1000);
        }
        final long years = seconds / SECONDS_PER_YEAR;
        final long day = (seconds % SECONDS_PER_YEAR) / SECONDS_PER_DAY;
        final long hours = ((seconds % SECONDS_PER_YEAR) % SECONDS_PER_DAY) / 3600;
        final long minute = (((seconds % SECONDS_PER_YEAR) % SECONDS_PER_DAY) % 3600) / 60;
        final long second = ((((seconds % SECONDS_PER_YEAR) % SECONDS_PER_DAY) % 3600) % 60);

        final String sy = years > 0 ? texts.quantity(R.plurals.time_years, (int) years, years) : "";
        String ss = "";
        final String sd;
        String sh = "";
        String sm = "";
        if (day < 1 && hours >= 23) {
            sd = texts.string(R.string.time_less_than_day) + " ";
        } else {
            sd = day > 0 ? texts.quantity(R.plurals.time_days, (int) day, day) : "";
            if (hours < 1 && minute >= 55) {
                sh = texts.string(R.string.time_less_than_hour) + " ";
            } else {
                sh = hours > 0 ? texts.string(R.string.time_hours_short, hours) : "";
                if (minute < 1 && second >= 55) {
                    sm = texts.string(R.string.time_about_minute);
                } else {
                    sm = (minute < 10 && minute > 0 && hours > 0 ? "0" : "")
                            + (minute > 0 ? (hours > 0 && second == 0 ? String.valueOf(minute)
                            : texts.string(R.string.time_minutes_short, minute)) : "");
                    if (second < 30 && minute == 0 && hours == 0 && day == 0 && years == 0) {
                        ss = texts.string(R.string.time_few_seconds);
                    } else {
                        ss = second == 0 && (hours > 0 || minute > 0) ? ""
                                : (second < 10 && (hours > 0 || minute > 0) ? "0" : "")
                                + texts.string(R.string.time_seconds_short, second);
                    }
                }
            }
        }
        return sy + sd + sh + (hours > 0 ? " " : "") + sm + (minute > 0 ? " " : "") + ss;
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
