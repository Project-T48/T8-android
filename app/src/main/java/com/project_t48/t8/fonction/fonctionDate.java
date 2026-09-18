package com.project_t48.t8.fonction;

import android.content.Context;
import android.os.Handler;
import android.widget.TextView;

import androidx.annotation.NonNull;

import java.sql.Timestamp;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * The type Fonction date.
 */
public class fonctionDate {
    /**
     * The Context.
     */
    private final Context context;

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
        long second = milseconds / 1000;
        if (fonctionUserPreferences.getAutoTime()) {
            final Handler someHandler = new Handler(context.getMainLooper());
            someHandler.postDelayed(new Runnable() {
                @Override
                public void run() {
                    textView.setText(convertMilisecond(second, TimeIs));
                    someHandler.postDelayed(this, 1000);
                }
            }, 1000);

        } else {
            textView.setText(new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()).format(new Date(second)));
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
