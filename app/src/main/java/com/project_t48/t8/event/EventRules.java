package com.project_t48.t8.event;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.project_t48.t8.R;
import com.projectt48.T6.enums.enumEventPrivate;
import com.projectt48.T6.enums.enumEventRegistration;
import com.projectt48.T6.model.modelCircleRights;
import com.projectt48.T6.model.modelGroupEvent;
import com.projectt48.T7.api.events;

import java.net.URI;
import java.net.URISyntaxException;

/**
 * What the event screens decide without the server (HiF CARTE.md §4): who may create, what a definition must be before
 * it is sent (HiF checks it again), what each reader may do with a registration, when an arrival may be sent, and the
 * sentence of each refusal.
 */
public final class EventRules {

    public static final int MAX_TITLE = 120;
    public static final int MAX_DESCRIPTION = 2000;
    public static final int MAX_PRIVATE_TEXT = 1000;
    public static final int MAX_URL = 500;
    static final long MAX_AHEAD_MS = 365L * 86_400_000L;
    /** An arrival counts from this long before the start (owner, 2026-11-14). */
    static final long ARRIVAL_BEFORE_MS = 30L * 60_000L;

    private EventRules() {
    }

    /** One purchase for every complex content (the group's creator too), in a group that allows events. */
    public static boolean canCreate(@Nullable modelCircleRights rights, boolean groupAllowsEvents) {
        return groupAllowsEvents && rights != null && rights.complexContent();
    }

    /**
     * The longest event this circle allows, in hours: its display hours read as days, as for the surveys (owner,
     * 2026-11-14); 0 when it allows none.
     */
    public static int maxHours(@Nullable modelCircleRights rights) {
        return (int) Math.min(Integer.MAX_VALUE / 24, com.project_t48.t8.survey.SurveyRules.maxDays(rights)) * 24;
    }

    /** The usual durations offered in chips, in hours (part 7, « Puces + − / + »): 1 h, 2 h, 4 h, 1 day. */
    private static final int[] USUAL_HOURS = {1, 2, 4, 24};

    /** The usual durations this circle allows, shortest first; none when it allows no event. */
    @NonNull
    public static java.util.List<Integer> durationChips(int maxHours) {
        final java.util.List<Integer> chips = new java.util.ArrayList<>();
        for (int hours : USUAL_HOURS) if (hours <= maxHours) chips.add(hours);
        return chips;
    }

    /** A duration in whole days and the hours left: {@code {days, hours}}, never negative. */
    @NonNull
    public static int[] split(int hours) {
        final int positive = Math.max(0, hours);
        return new int[]{positive / 24, positive % 24};
    }

    /** May this account delete this event: its organiser or the creator of its group (owner, 2026-11-14)? */
    public static boolean mayDelete(@Nullable String idUser, @Nullable String idAuthor, @Nullable String idGroupCreator) {
        return idUser != null && (idUser.equals(idAuthor) || idUser.equals(idGroupCreator));
    }

    /** What is wrong with a definition, as a sentence; 0 when HiF should accept it. */
    @StringRes
    public static int problemOf(@NonNull String title, @NonNull String description, boolean hasPlace, long startsAt,
                                int durationHours, int maxHours, @NonNull enumEventPrivate privateKind,
                                @Nullable String privateValue, long now) {
        if (title.isEmpty() || title.length() > maxTitle()) return R.string.event_problem_title;
        if (description.length() > maxDescription()) return R.string.event_problem_description;
        if (!hasPlace) return R.string.event_problem_place;
        if (startsAt < now || startsAt > now + maxAheadMs()) return R.string.event_problem_start;
        if (durationHours < 1 || durationHours > maxHours) return R.string.event_problem_end;
        return privateProblem(privateKind, privateValue);
    }

    /** What is wrong with the private content, as a sentence; 0 when it is one. */
    @StringRes
    static int privateProblem(@NonNull enumEventPrivate kind, @Nullable String value) {
        final String typed = value == null ? "" : value.strip();
        return switch (kind) {
            case none -> 0;
            case text -> typed.isEmpty() || typed.length() > maxPrivateText() ? R.string.event_problem_private_text : 0;
            case url -> httpsAddress(typed) ? 0 : R.string.event_problem_private_url;
            case survey -> typed.isEmpty() ? R.string.event_problem_private_survey : 0;
        };
    }

    /** Is this an https address with a host, of 500 characters at most? */
    static boolean httpsAddress(@Nullable String value) {
        if (value == null || value.isEmpty() || value.length() > maxUrl()) return false;
        try {
            final URI uri = new URI(value);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null && !uri.getHost().isEmpty();
        } catch (URISyntaxException notAnAddress) {
            return false;
        }
    }

    // ------------------------------------------------------------------ registrations

    /** May this account ask to register: a member who is not the organiser, never asked, the event not over? */
    public static boolean canRequest(@NonNull modelGroupEvent event, @Nullable String idUser, long now) {
        return idUser != null && !idUser.equals(event.getIdAuthor()) && event.getMyState() == enumEventRegistration.none
                && !event.isPast(now);
    }

    /**
     * May this account withdraw: a request or a registration (a refusal stays), the event not over? Withdrawing is final,
     * like leaving a group (owner, 2026-11-15).
     */
    public static boolean canWithdraw(@NonNull modelGroupEvent event, long now) {
        final enumEventRegistration state = event.getMyState();
        return (state == enumEventRegistration.requested || state == enumEventRegistration.accepted) && !event.isPast(now);
    }

    /**
     * May this account tell HiF it arrived: an accepted registrant, from 30 minutes before the start until the end. It
     * may tell it again: HiF hands the private content back each time it is on the spot.
     */
    public static boolean canArrive(@NonNull modelGroupEvent event, long now) {
        return event.getMyState() == enumEventRegistration.accepted && now >= event.getStartsAt() - ARRIVAL_BEFORE_MS
                && now < event.getEndsAt();
    }

    /** The sentence of this account's registration; 0 for none. */
    @StringRes
    public static int stateOf(@NonNull modelGroupEvent event) {
        return switch (event.getMyState()) {
            case none -> 0;
            case requested -> R.string.event_my_requested;
            case accepted -> event.isMyArrived() ? R.string.event_my_arrived : R.string.event_my_accepted;
            case refused -> R.string.event_my_refused;
            case withdrawn -> R.string.event_my_withdrawn;
        };
    }

    /** Where an event stands at an instant: not started, under way, over. */
    public enum Phase {
        coming, ongoing, past
    }

    /** The phase of {@code event} at {@code now}, as {@link EventTexts#state} tells it. */
    @NonNull
    public static Phase phase(@NonNull modelGroupEvent event, long now) {
        if (event.isPast(now)) return Phase.past;
        return now >= event.getStartsAt() ? Phase.ongoing : Phase.coming;
    }

    /** The chip of a phase (part 7, « Cartes avec la date »): « À venir », « En cours », « Passé ». */
    @StringRes
    public static int phaseChip(@NonNull Phase phase) {
        return switch (phase) {
            case coming -> R.string.event_chip_coming;
            case ongoing -> R.string.event_chip_ongoing;
            case past -> R.string.event_chip_past;
        };
    }

    /** This account's registration in a chip (the short form of {@link #stateOf}); 0 when it has none. */
    @StringRes
    public static int chipOf(@NonNull modelGroupEvent event) {
        return switch (event.getMyState()) {
            case none -> 0;
            case requested -> R.string.event_chip_requested;
            case accepted -> event.isMyArrived() ? R.string.event_chip_arrived : R.string.event_chip_accepted;
            case refused -> R.string.event_chip_refused;
            case withdrawn -> R.string.event_chip_withdrawn;
        };
    }

    // ------------------------------------------------------------------ refusals

    /** The sentence of a refusal of HiF; 0 when it is not one of the events. */
    @StringRes
    public static int refusalOf(@Nullable String reason) {
        if (reason == null) return 0;
        return switch (reason) {
            case events.REASON_DISABLED -> R.string.map_disabled;
            case events.REASON_FORBIDDEN -> R.string.event_refused_forbidden;
            case events.REASON_COMPLEX -> R.string.event_needs_complex;
            case events.REASON_RIGHTS -> R.string.event_refused_rights;
            case events.REASON_POINTS -> R.string.event_refused_points;
            case events.REASON_TOO_MANY -> R.string.event_refused_too_many;
            case events.REASON_TITLE -> R.string.event_problem_title;
            case events.REASON_DESCRIPTION -> R.string.event_problem_description;
            case events.REASON_PLACE -> R.string.event_problem_place;
            case events.REASON_ZONE -> R.string.event_refused_zone;
            case events.REASON_START -> R.string.event_problem_start;
            case events.REASON_END -> R.string.event_problem_end;
            case events.REASON_PRIVATE -> R.string.event_refused_private;
            case events.REASON_ACCESS -> R.string.event_refused_access;
            case events.REASON_CIRCLE13 -> R.string.circle13_refused;
            case events.REASON_GROUP_FROZEN -> R.string.group_frozen_refused;
            case events.REASON_CONVERSATION_LOCKED -> R.string.conversation_locked_refused;
            case events.REASON_PAST -> R.string.event_refused_past;
            case events.REASON_REFUSED -> R.string.event_refused_refused;
            case events.REASON_AUTHOR -> R.string.event_refused_author;
            case events.REASON_EXIST -> R.string.event_refused_exist;
            case events.REASON_WITHDRAWN -> R.string.event_refused_withdrawn;
            case events.REASON_STATE -> R.string.event_refused_state;
            case events.REASON_REGISTERED -> R.string.event_refused_registered;
            case events.REASON_TIME -> R.string.event_refused_time;
            case events.REASON_FAR -> R.string.event_refused_far;
            default -> 0;
        };
    }

    // ---- the limits the main server applies (HiF beta-136); the constants above are their former values
    public static int maxTitle() {
        return com.project_t48.t8.fonction.ServerLimits.current().eventTitle();
    }
    public static int maxDescription() {
        return com.project_t48.t8.fonction.ServerLimits.current().eventDescription();
    }
    public static int maxPrivateText() {
        return com.project_t48.t8.fonction.ServerLimits.current().eventPrivateText();
    }
    public static int maxUrl() {
        return com.project_t48.t8.fonction.ServerLimits.current().eventUrl();
    }

    /** How far ahead an event may start, in milliseconds. */
    public static long maxAheadMs() {
        return com.project_t48.t8.fonction.ServerLimits.current().eventAheadDays() * 86_400_000L;
    }
}
