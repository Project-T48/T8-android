package com.project_t48.t8.fonction;

import android.content.Context;
import android.widget.TextView;

import androidx.annotation.NonNull;

import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.WeakHashMap;

/**
 * The type Fonction date.
 */
public class fonctionDate {
    /**
     * The Context.
     */
    private final Context context;

    /**
     * Le rang de la dernière demande d'affichage de chaque vue : l'ancien minuteur d'une vue qu'on
     * relie le constate et s'arrête, au lieu de se relancer sans fin à côté du nouveau. Les clés sont
     * faibles ; une valeur qui ne retient pas la vue ne l'empêche pas de disparaître.
     */
    private static final WeakHashMap<TextView, Integer> TICKERS = new WeakHashMap<>();

    /**
     * Instantiates a new Fonction date.
     *
     * @param context the context
     */
    public fonctionDate(Context context) {
        this.context = context;
    }

    /**
     * Date dynamique for tex view.
     *
     * @param milseconds the milseconds
     * @param textView   the text view
     * @param TimeIs     the time is
     */
    public void DateDynamiqueForTexView(final long milseconds, @NonNull TextView textView, boolean TimeIs) {
        // Le rang change à chaque demande : les minuteurs d'une liaison précédente de cette vue s'arrêtent.
        final int rank = TICKERS.merge(textView, 1, Integer::sum);

        // Les millisecondes passent telles quelles : elles étaient divisées par 1000 ici, puis encore
        // dans convertMilisecond (un âge de 1970, « 56 ans »), et new Date(secondes) donnait janvier 1970.
        if (fonctionUserPreferences.getAutoTime()) {
            textView.setText(convertMilisecond(milseconds, TimeIs));
            textView.postDelayed(new Runnable() {
                @Override
                public void run() {
                    // un minuteur qui se relançait sans fin retenait la vue, donc l'écran, après sa fermeture
                    final Integer current = TICKERS.get(textView);
                    if (current == null || current != rank || !textView.isAttachedToWindow()) return;

                    textView.setText(convertMilisecond(milseconds, TimeIs));
                    textView.postDelayed(this, 1000);
                }
            }, 1000);

        } else {
            textView.setText(new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(new Date(milseconds)));
        }

    }

    /**
     * Convert seconds string.
     *
     * @param milseconds the milseconds
     * @param timeIs     the time is
     * @return the string
     */
    @NonNull
    public final String convertMilisecond(final long milseconds, final boolean timeIs) {
        long seconds = milseconds;
        if (timeIs) {
            seconds = (seconds / 1000) - (new Timestamp(System.currentTimeMillis()).getTime() / 1000);
        } else {
            seconds = Math.abs(new Timestamp(System.currentTimeMillis()).getTime() / 1000 - seconds / 1000);
        }
        long years = seconds / 31536000;
        long day = (seconds % 31536000) / 86400;
        long hours = ((seconds % 31536000) % 86400) / 3600;
        long minute = (((seconds % 31536000) % 86400) % 3600) / 60;
        long second = ((((seconds % 31536000) % 86400) % 3600) % 60);
        String sy = (years > 0 ? years + " " + "an(s)" : "");
        String ss = "";
        String sd;
        String sh = "";
        String sm = "";
        if (day < 1 && hours >= 23) {
            sd = "Il y a moins d'un jour ";
        } else {
            sd = (day > 0 ? day + " " + "jour(s)" : "");
            if (hours < 1 && minute >= 55) {
                sh = "Il y a moins d'une heures ";
            } else {
                sh = (hours > 0 ? hours + " " + "h" : "");
                if (minute < 1 && second >= 55) {
                    sm = "Il y a 1 mimute environ";
                } else {
                    sm = (minute < 10 && minute > 0 && hours > 0 ? "0" : "") + (minute > 0 ? (hours > 0 && second == 0 ? String.valueOf(minute) : minute + " " + "min") : "");
                    if (second < 30 && minute == 0 && hours == 0 && day == 0 && years == 0) {
                        ss = "Il y a quelques secondes";
                    } else {
                        ss = (second == 0 && (hours > 0 || minute > 0) ? "" : (second < 10 && (hours > 0 || minute > 0) ? "0" : "") + second + " " + "sec");
                    }
                }
            }
        }
        return sy + sd + sh + (hours > 0 ? " " : "") + sm + (minute > 0 ? " " : "") + ss;
    }

    @NonNull
    public final String displayTimeString(final long miliseconds) {

        long seconds = Math.abs(System.currentTimeMillis() / 1000 - miliseconds / 1000);
        long minutes = seconds / 60;
        long hours = minutes / 60;
        long days = hours / 24;

        if (days < 30 && days > 1) {
            return "Il y a moins d'un mois";
        } else  if (days < 1 && hours > 1) {
            return "Il y a moins d'un jour";
        } else if (hours < 1 && minutes > 1) {
            return "Il y a moins d'une heure";
        } else if (minutes < 1 && seconds > 55) {
            return "Il y a 1 minute environ";
        } else if (seconds < 55) {
            return "Il y a quelques secondes";
        } else {
            return "Temps non spécifié";
        }
    }
}
