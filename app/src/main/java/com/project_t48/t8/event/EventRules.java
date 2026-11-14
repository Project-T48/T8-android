package com.project_t48.t8.event;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.project_t48.t8.R;
import com.projectt48.T6.model.modelCircleRights;
import com.projectt48.T6.model.modelEventPresence;
import com.projectt48.T6.model.modelGroupEvent;
import com.projectt48.T7.api.events;

/**
 * What the event screens decide without the server (HiF APRES-TESTS.md §1): who may create, what a definition must be
 * before it is sent (HiF checks it again), the presence code shown by the author and the one typed by a participant,
 * and the sentence of each refusal.
 */
public final class EventRules {

    public static final int MAX_TITLE = 120;
    public static final int MAX_DESCRIPTION = 2000;
    public static final int MAX_PLACES = 10_000;
    static final long MAX_AHEAD_MS = 365L * 86_400_000L;
    /** Presence can be proven from this long before the start (owner, 2026-11-14). */
    static final long PRESENCE_BEFORE_MS = 30L * 60_000L;
    static final int CODE_DIGITS = 6;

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

    /** May this account delete this event: its author or the creator of its group (owner, 2026-11-14)? */
    public static boolean mayDelete(@Nullable String idUser, @Nullable String idAuthor, @Nullable String idGroupCreator) {
        return idUser != null && (idUser.equals(idAuthor) || idUser.equals(idGroupCreator));
    }

    /** What is wrong with a definition, as a sentence; 0 when HiF should accept it. */
    @StringRes
    public static int problemOf(@NonNull String title, @NonNull String description, boolean hasPlace, long startsAt,
                                int durationHours, int maxHours, int places, long now) {
        if (title.isEmpty() || title.length() > MAX_TITLE) return R.string.event_problem_title;
        if (description.length() > MAX_DESCRIPTION) return R.string.event_problem_description;
        if (!hasPlace) return R.string.event_problem_place;
        if (startsAt < now || startsAt > now + MAX_AHEAD_MS) return R.string.event_problem_start;
        if (durationHours < 1 || durationHours > maxHours) return R.string.event_problem_end;
        if (places < 0 || places > MAX_PLACES) return R.string.event_problem_places;
        return 0;
    }

    /** The places typed: 0 (no limit) when empty, -1 when not a number. */
    public static int placesOf(@Nullable CharSequence typed) {
        if (typed == null || typed.toString().strip().isEmpty()) return 0;
        try {
            return Integer.parseInt(typed.toString().strip());
        } catch (NumberFormatException notANumber) {
            return -1;
        }
    }

    // ------------------------------------------------------------------ presence

    /** May this account prove its presence now: a proof asked, the right time, not proven yet? */
    public static boolean canProvePresence(@NonNull modelGroupEvent event, long now) {
        return event.isPresenceProof() && !event.isMyPresent() && now >= event.getStartsAt() - PRESENCE_BEFORE_MS
                && now < event.getEndsAt();
    }

    /** The code the author shows now, on the server's clock; empty without the secret. */
    @NonNull
    public static String codeNow(@NonNull modelGroupEvent event, long deviceNow, long clockOffset) {
        if (event.getPresenceSecret().isEmpty()) return "";
        return modelEventPresence.code(event.getPresenceSecret(), modelEventPresence.step(deviceNow + clockOffset));
    }

    /** The seconds before the code changes. */
    public static int secondsLeft(long deviceNow, long clockOffset) {
        final long now = deviceNow + clockOffset;
        final long next = (modelEventPresence.step(now) + 1) * modelEventPresence.STEP_MS;
        return (int) Math.max(1, (next - now + 999) / 1000);
    }

    /** Is this six digits? */
    public static boolean isCode(@Nullable CharSequence typed) {
        if (typed == null) return false;
        final String code = typed.toString().strip();
        if (code.length() != CODE_DIGITS) return false;
        for (int i = 0; i < code.length(); i++) {
            if (code.charAt(i) < '0' || code.charAt(i) > '9') return false;
        }
        return true;
    }

    /**
     * What a typed code is sent as: the code of a QR at this device's step on the server's clock (HiF beta-29 accepts the
     * code of any step close to its clock, whatever step is announced).
     */
    @NonNull
    public static String typedPayload(@NonNull String idEvent, @NonNull CharSequence typed, long deviceNow, long clockOffset) {
        return modelEventPresence.PREFIX + idEvent + ':' + modelEventPresence.step(deviceNow + clockOffset) + ':'
                + typed.toString().strip();
    }

    // ------------------------------------------------------------------ refusals

    /** The sentence of a refusal of HiF; 0 when it is not one of the events. */
    @StringRes
    public static int refusalOf(@Nullable String reason) {
        if (reason == null) return 0;
        return switch (reason) {
            case events.REASON_FORBIDDEN -> R.string.event_refused_forbidden;
            case events.REASON_COMPLEX -> R.string.event_needs_complex;
            case events.REASON_RIGHTS -> R.string.event_refused_rights;
            case events.REASON_POINTS -> R.string.event_refused_points;
            case events.REASON_TOO_MANY -> R.string.event_refused_too_many;
            case events.REASON_TITLE -> R.string.event_problem_title;
            case events.REASON_DESCRIPTION -> R.string.event_problem_description;
            case events.REASON_PLACE -> R.string.event_problem_place;
            case events.REASON_START -> R.string.event_problem_start;
            case events.REASON_END -> R.string.event_problem_end;
            case events.REASON_PLACES -> R.string.event_problem_places;
            case events.REASON_ACCESS -> R.string.event_refused_access;
            case events.REASON_CIRCLE13 -> R.string.circle13_refused;
            case events.REASON_PAST -> R.string.event_refused_past;
            case events.REASON_REFUSED -> R.string.event_refused_delete;
            case events.REASON_PROOF -> R.string.event_refused_proof;
            case events.REASON_TIME -> R.string.event_refused_time;
            case events.REASON_CODE -> R.string.event_refused_code;
            case events.REASON_FAR -> R.string.event_refused_far;
            case events.REASON_PRESENT -> R.string.event_presence_mine;
            default -> 0;
        };
    }
}
