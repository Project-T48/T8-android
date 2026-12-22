package com.project_t48.t8.fonction;

import android.content.Context;
import android.text.format.DateFormat;
import android.widget.TextView;

import androidx.annotation.NonNull;

import java.util.Date;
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
     * The rank of the last display request of each view: the old timer of a view being bound again notices it and
     * stops, instead of restarting endlessly beside the new one. The keys are weak; a value that does not retain the
     * view does not prevent it from disappearing.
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
     * Shows the time since {@code milseconds} (or until it, {@code TimeIs}) in {@code textView}, kept current while the
     * view is on screen when the dynamic time is on (« Il y a 2 h 05 min »); the date of the phone otherwise.
     */
    public void DateDynamiqueForTexView(final long milseconds, @NonNull TextView textView, boolean TimeIs) {
        DateDynamiqueForTexView(milseconds, textView, TimeIs, true);
    }

    /**
     * The same; {@code sentence} false shows the bare duration (« 24 ans 120 jours », an age), without « Il y a ».
     * Owner, 2026-12-06 (« le système de dynamique time est extrêmement buggé »): the text was read again every
     * second whatever it showed, and a view bound again kept the timer of its earlier binding until its rank was read.
     */
    public void DateDynamiqueForTexView(final long milseconds, @NonNull TextView textView, boolean TimeIs,
                                        boolean sentence) {
        // The rank changes at each request: the timers of a previous binding of this view stop.
        final int rank = TICKERS.merge(textView, 1, Integer::sum);

        if (!fonctionUserPreferences.getAutoTime() || milseconds <= 0) {
            textView.setText(text(milseconds, TimeIs, sentence));
            return;
        }
        textView.setText(text(milseconds, TimeIs, sentence));
        textView.postDelayed(new Runnable() {
            @Override
            public void run() {
                // a timer that restarted endlessly retained the view, hence the screen, after its closing
                final Integer current = TICKERS.get(textView);
                if (current == null || current != rank || !textView.isAttachedToWindow()) return;

                textView.setText(text(milseconds, TimeIs, sentence));
                textView.postDelayed(this, ElapsedText.refreshMs(milseconds, TimeIs, System.currentTimeMillis()));
            }
        }, ElapsedText.refreshMs(milseconds, TimeIs, System.currentTimeMillis()));
    }

    /**
     * The text of a date as the setting wants it, once: the dynamic time (« Il y a 2 h 05 min ») when it is on, the
     * date of the phone (its language, its order of day and month) otherwise. For a text built into a longer one, which
     * is not kept current.
     */
    @NonNull
    public final String text(final long milseconds, final boolean countdown) {
        return text(milseconds, countdown, true);
    }

    @NonNull
    private String text(final long milseconds, final boolean countdown, final boolean sentence) {
        if (milseconds <= 0) return context.getString(com.project_t48.t8.R.string.time_unspecified);
        if (!fonctionUserPreferences.getAutoTime()) {
            // the date in the phone's own way (language, day/month order), no longer an imposed « dd.MM.yyyy »
            return DateFormat.getMediumDateFormat(context).format(new Date(milseconds));
        }
        if (!sentence) {
            final long seconds = Math.abs(System.currentTimeMillis() - milseconds) / 1000;
            return ElapsedText.duration(StringSource.of(context), seconds);
        }
        return convertMilisecond(milseconds, countdown);
    }

    /**
     * The time elapsed (or, if {@code timeIs}, remaining) since {@code milseconds}, see {@link ElapsedText#elapsed}.
     *
     * @param milseconds the milseconds
     * @param timeIs     {@code true}: countdown towards the future
     * @return the string
     */
    @NonNull
    public final String convertMilisecond(final long milseconds, final boolean timeIs) {
        return ElapsedText.elapsed(StringSource.of(context), milseconds, timeIs, System.currentTimeMillis());
    }

    /**
     * The time bracket of {@code miliseconds}, see {@link ElapsedText#bucket}.
     */
    @NonNull
    public final String displayTimeString(final long miliseconds) {
        return ElapsedText.bucket(StringSource.of(context), miliseconds, System.currentTimeMillis());
    }
}
