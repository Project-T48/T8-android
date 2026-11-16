package com.project_t48.t8.alerts;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumAlertType;

import java.util.List;
import java.util.Set;

/**
 * Which kinds of alert the Alerts section shows, in the order of its pages, and which ones a person may decline.
 *
 * <p>The section shows the kinds a person reads (HiF keeps the same ones, {@code ws/AlertHistory.KEPT}); the technical
 * ones ({@code circleChange}, {@code rightsChange}) only refresh what T8 holds and get no page. A page appears the first
 * time an alert of its kind is filed: a new kind gets its page when it is added here and its first alert arrives.
 */
public final class AlertCatalogue {

    /** The kinds shown, in the order of their pages. */
    public static final List<enumAlertType> SHOWN = List.of(
            enumAlertType.eventRequest, enumAlertType.eventDecision, enumAlertType.eventReminder,
            enumAlertType.maintenance);

    private AlertCatalogue() {
    }

    public static boolean shown(@Nullable enumAlertType type) {
        return type != null && SHOWN.contains(type);
    }

    /** The kind of this name, {@code null} for a name this T8 does not know. */
    @Nullable
    public static enumAlertType kind(@Nullable String name) {
        if (name == null) return null;
        for (enumAlertType type : enumAlertType.values()) if (type.name().equals(name)) return type;
        return null;
    }

    /** A weak kind can be declined, page by page; a strong one always comes. */
    public static boolean declinable(@NonNull enumAlertType type) {
        return type.level() == enumAlertType.Level.weak;
    }

    /**
     * Whether this session receives the kind: a strong one always; a weak one when the global setting « Recevoir les
     * alertes faibles » is on and its page did not decline it.
     */
    public static boolean receives(@NonNull enumAlertType type, boolean weakAlerts, @NonNull Set<String> declined) {
        if (!declinable(type)) return true;
        return weakAlerts && !declined.contains(type.name());
    }
}
