package com.project_t48.t8.event;

import android.content.res.Resources;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;
import com.project_t48.t8.survey.SurveyViews;
import com.projectt48.T6.model.modelGroupEvent;

import java.util.Locale;

/** The sentences the event screens show (HiF CARTE.md §4). */
public final class EventTexts {

    private EventTexts() {
    }

    /** « Coming · date », « Ongoing, until … », « Past · ended on … ». */
    @NonNull
    public static String state(@NonNull Resources resources, @NonNull modelGroupEvent event, long now) {
        if (event.isPast(now)) return resources.getString(R.string.event_state_past, SurveyViews.date(event.getEndsAt()));
        if (now >= event.getStartsAt()) return resources.getString(R.string.event_state_ongoing, SurveyViews.date(event.getEndsAt()));
        return resources.getString(R.string.event_state_coming, SurveyViews.date(event.getStartsAt()));
    }

    /** « 3 registered ». */
    @NonNull
    public static String counts(@NonNull Resources resources, @NonNull modelGroupEvent event) {
        return resources.getQuantityString(R.plurals.event_registered, event.getRegistered(), event.getRegistered());
    }

    /** « Place: 48.85660, 2.35220 », or the zone when the place is hidden from this reader. */
    @NonNull
    public static String place(@NonNull Resources resources, @NonNull modelGroupEvent event) {
        if (event.isPlaceShown()) {
            return resources.getString(R.string.event_where, position(event.getLatitude(), event.getLongitude()));
        }
        return event.getZone().isEmpty() ? resources.getString(R.string.event_place_hidden)
                : resources.getString(R.string.event_place_hidden_zone, event.getZone());
    }

    /** A position as « 48.85660, 2.35220 ». */
    @NonNull
    public static String position(double latitude, double longitude) {
        return String.format(Locale.ROOT, "%.5f, %.5f", latitude, longitude);
    }
}
