package com.project_t48.t8.event;

import android.content.res.Resources;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;
import com.project_t48.t8.survey.SurveyViews;
import com.projectt48.T6.model.modelGroupEvent;

import java.util.Locale;

/** The sentences the event screens show (HiF APRES-TESTS.md §1). */
public final class EventTexts {

    private EventTexts() {
    }

    /** « Coming · date », « Ongoing, until … », « Past · ended on … ». */
    @NonNull
    public static String state(@NonNull Resources resources, @NonNull modelGroupEvent event, long now) {
        if (event.isPast(now)) return resources.getString(R.string.event_state_past, SurveyViews.date(event.getEndsAt()));
        if (event.isOngoing(now)) return resources.getString(R.string.event_state_ongoing, SurveyViews.date(event.getEndsAt()));
        return resources.getString(R.string.event_state_coming, SurveyViews.date(event.getStartsAt()));
    }

    /** « 3 coming · 1 maybe · 2 / 10 places · 1 waiting ». */
    @NonNull
    public static String counts(@NonNull Resources resources, @NonNull modelGroupEvent event) {
        final StringBuilder counts = new StringBuilder(resources.getString(R.string.event_counts, event.getComingCount(),
                event.getMaybeCount()));
        if (event.getPlaces() > 0) {
            counts.append(" · ").append(resources.getString(R.string.event_places, event.getComingCount(), event.getPlaces()));
        }
        if (event.getWaitingCount() > 0) {
            counts.append(" · ").append(resources.getString(R.string.event_waiting_count, event.getWaitingCount()));
        }
        if (!event.getPresent().isEmpty() || event.isPresenceProof()) {
            counts.append(" · ").append(resources.getString(R.string.event_present_count, event.getPresent().size()));
        }
        return counts.toString();
    }

    /** A position as « 48.85660, 2.35220 ». */
    @NonNull
    public static String position(double latitude, double longitude) {
        return String.format(Locale.ROOT, "%.5f, %.5f", latitude, longitude);
    }
}
