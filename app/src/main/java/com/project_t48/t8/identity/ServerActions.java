package com.project_t48.t8.identity;

import androidx.annotation.NonNull;
import androidx.annotation.StringRes;

import com.project_t48.t8.R;

import java.util.ArrayList;
import java.util.List;

/**
 * What touching a server of the « Serveurs » screen offers (owner, 2026-11-22), in the order shown. Pure: the screen
 * gives what it knows of the server.
 */
final class ServerActions {

    enum Action {
        /** The content of that instance (its HTTP view). */
        OPEN,
        /** A group on that server, created by the account there. */
        CREATE_GROUP,
        /** The account's ephemeral group, moved to that server when it holds none. */
        CREATE_EPHEMERAL,
        /** The ephemeral group the account holds there. */
        OPEN_EPHEMERAL,
        FAVOURITE_ADD,
        FAVOURITE_REMOVE,
        /** The points there, read again. */
        REFRESH,
        /** The move of the account to that server (IDENTITY.md §5.4). */
        MAKE_MAIN,
        /** Out of the list: its visit, its favourite, a move kept to it. */
        DELETE
    }

    private ServerActions() {
    }

    /**
     * @param main      the main server (never moved to, never taken out)
     * @param favourite chosen as a favourite
     * @param moving    a move is kept or running: no other one starts
     * @param meshHere  the account holds its ephemeral group there
     */
    @NonNull
    static List<Action> of(boolean main, boolean favourite, boolean moving, boolean meshHere) {
        final List<Action> actions = new ArrayList<>();
        if (!main) actions.add(Action.OPEN);
        actions.add(Action.CREATE_GROUP);
        actions.add(meshHere ? Action.OPEN_EPHEMERAL : Action.CREATE_EPHEMERAL);
        if (!main) actions.add(favourite ? Action.FAVOURITE_REMOVE : Action.FAVOURITE_ADD);
        actions.add(Action.REFRESH);
        if (!main && !moving) actions.add(Action.MAKE_MAIN);
        if (!main) actions.add(Action.DELETE);
        return actions;
    }

    @StringRes
    static int label(@NonNull Action action) {
        return switch (action) {
            case OPEN -> R.string.servers_action_open;
            case CREATE_GROUP -> R.string.servers_action_group;
            case CREATE_EPHEMERAL -> R.string.servers_action_ephemeral;
            case OPEN_EPHEMERAL -> R.string.servers_action_ephemeral_open;
            case FAVOURITE_ADD -> R.string.servers_action_favourite_add;
            case FAVOURITE_REMOVE -> R.string.servers_action_favourite_remove;
            case REFRESH -> R.string.servers_action_refresh;
            case MAKE_MAIN -> R.string.servers_action_make_main;
            case DELETE -> R.string.servers_action_delete;
        };
    }
}
