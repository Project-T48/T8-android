package com.project_t48.t8.notify;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.project_t48.t8.R;
import com.project_t48.t8.shell.ServiceUiState;

import java.util.ArrayList;
import java.util.List;

/**
 * What the single permanent notification says and offers (HiF INTERFACE-V2-PARTIES.md §16; owner, 2026-12-06:
 * « Une seule »): the state of the pill of the main screen, the line of the bubble when it runs, and their buttons.
 * Pure.
 */
public final class PresenceRules {

    /** A button of the permanent notification. */
    public enum Action {
        /** The bubble runs: show it again. */
        SHOW_BUBBLE,
        /**
         * The stream runs, the bubble was closed: open it again (owner, 2026-12-06: « rien ne permet de réouvrir la
         * popup une fois fermée hormis le fait de redémarrer une connexion »).
         */
        OPEN_BUBBLE,
        /** The connection is too slow: open it again. */
        RETRY,
        /** The stream is down (failed, keys refused, stopped): start it again. */
        RESTART,
        /** Stop the stream and the bubble. */
        STOP
    }

    /** What the notification shows. */
    public record Shown(@StringRes int title, @StringRes int detail, @Nullable String bubbleLine,
                        @NonNull List<Action> actions) {
    }

    private PresenceRules() {
    }

    /**
     * @param state      the state of the stream, as the pill reads it
     * @param bubble     the bubble's service runs
     * @param bubbleLine what the bubble said last (its groups, a refusal), {@code null} for nothing
     */
    @NonNull
    public static Shown of(@NonNull ServiceUiState state, boolean bubble, @Nullable String bubbleLine) {
        return new Shown(title(state), detail(state), bubble && bubbleLine != null && !bubbleLine.isEmpty()
                ? bubbleLine : null, actions(state, bubble));
    }

    /**
     * At most three buttons, the bubble first: what is shown, what repairs, what stops. Without the bubble, the
     * notification only stands for the stream: it offers to open the bubble while the stream lives (connected, awaited,
     * slow), not when it is down.
     */
    @NonNull
    public static List<Action> actions(@NonNull ServiceUiState state, boolean bubble) {
        final List<Action> actions = new ArrayList<>(3);
        if (bubble) actions.add(Action.SHOW_BUBBLE);
        else if (opensBubble(state)) actions.add(Action.OPEN_BUBBLE);
        if (state == ServiceUiState.STALLED) actions.add(Action.RETRY);
        else if (state.offersRestart()) actions.add(Action.RESTART);
        actions.add(Action.STOP);
        return actions;
    }

    /** The stream lives (connected, awaited or slow): a closed bubble can be opened again. */
    public static boolean opensBubble(@NonNull ServiceUiState state) {
        return state == ServiceUiState.STALLED || !state.offersRestart();
    }

    /**
     * True while the stream is awaited: the notification reads the state again soon, so that « Connexion lente »
     * shows after {@link ServiceUiState#STALL_MS} even with no screen of T8 open.
     */
    public static boolean readAgainSoon(@NonNull ServiceUiState state) {
        return state == ServiceUiState.CONNECTING || state == ServiceUiState.RECONNECTING;
    }

    @StringRes
    public static int label(@NonNull Action action) {
        return switch (action) {
            case SHOW_BUBBLE -> R.string.notification_group_show_bubble;
            case OPEN_BUBBLE -> R.string.notification_open_bubble;
            case RETRY -> R.string.state_action_retry;
            case RESTART -> R.string.state_action_restart;
            case STOP -> R.string.state_action_stop;
        };
    }

    /** The word of the pill. */
    @StringRes
    public static int title(@NonNull ServiceUiState state) {
        return switch (state) {
            case CONNECTED -> R.string.state_pill_connected;
            case CONNECTING -> R.string.state_pill_connecting;
            case RECONNECTING -> R.string.state_pill_reconnecting;
            case STALLED -> R.string.state_pill_stalled;
            case KEYS_UNAVAILABLE -> R.string.state_pill_keys;
            case FAILED -> R.string.state_pill_failed;
            case STOPPED -> R.string.state_pill_stopped;
        };
    }

    /** What the state means, as the panel of the pill says it. */
    @StringRes
    public static int detail(@NonNull ServiceUiState state) {
        return switch (state) {
            case CONNECTED -> R.string.state_detail_connected;
            case CONNECTING -> R.string.state_detail_connecting;
            case RECONNECTING -> R.string.state_detail_reconnecting;
            case STALLED -> R.string.state_detail_stalled;
            case KEYS_UNAVAILABLE -> R.string.state_detail_keys;
            case FAILED -> R.string.state_detail_failed;
            case STOPPED -> R.string.state_detail_stopped;
        };
    }
}
