package com.project_t48.t8.instances;

import com.projectt48.T7.temple.ShrineRules;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T7.identity.NarthexVisit;

import java.util.ArrayList;
import java.util.List;
import com.projectt48.T7.chat.TempleKey;

/**
 * The header select of the instances view (owner, 2026-11-17: one view, a select per instance): the main server first,
 * then the favourites in the order chosen, then the other instances visited. Pure.
 */
public final class InstanceChoices {

    /**
     * One line of the select.
     *
     * @param server    the public address; {@code null} for the main server
     * @param label     what the select shows (the host, and its port when not the default)
     * @param favourite followed in real time
     */
    public record Choice(@Nullable String server, @NonNull String label, boolean favourite) {
        public boolean main() {
            return server == null;
        }
    }

    private InstanceChoices() {
    }

    /**
     * @param live the favourites that have their WebSocket ({@link Favourites#live}), in the order chosen
     */
    @NonNull
    public static List<Choice> of(@NonNull String mainAddress, @NonNull List<NarthexVisit> instances,
                                  @Nullable List<String> live) {
        final List<Choice> choices = new ArrayList<>();
        choices.add(new Choice(null, label(mainAddress), false));
        final String main = TempleKey.server(mainAddress);
        final List<Choice> favourites = new ArrayList<>();
        final List<Choice> others = new ArrayList<>();
        for (NarthexVisit instance : instances) {
            final String server = TempleKey.server(instance.server());
            if (server.equals(main)) continue;
            final boolean favourite = ShrineRules.chosen(live, server);
            (favourite ? favourites : others).add(new Choice(instance.server(), label(instance.server()), favourite));
        }
        if (live != null) {
            favourites.sort((a, b) -> Integer.compare(position(live, a.server()), position(live, b.server())));
        }
        choices.addAll(favourites);
        choices.addAll(others);
        return choices;
    }

    /**
     * The choices of the HTTP view (owner, 2026-11-17: « Oui, HTTP seul »): a favourite with its stream lives in its
     * pane of the bubble (HiF DISCUSSION.md phase 3), not here. The main server stays first.
     */
    @NonNull
    public static List<Choice> httpOnly(@NonNull List<Choice> choices) {
        final List<Choice> kept = new ArrayList<>();
        for (Choice choice : choices) if (!choice.favourite()) kept.add(choice);
        return kept;
    }

    /** Is {@code server} one of the favourites of {@code choices} (a pane of the bubble)? */
    public static boolean isFavourite(@NonNull List<Choice> choices, @Nullable String server) {
        if (server == null) return false;
        final String id = TempleKey.server(server);
        for (Choice choice : choices) {
            if (choice.favourite() && choice.server() != null && TempleKey.server(choice.server()).equals(id)) return true;
        }
        return false;
    }

    /** The index of {@code server} in {@code choices}; 0 (the main server) when absent. */
    public static int indexOf(@NonNull List<Choice> choices, @Nullable String server) {
        if (server == null) return 0;
        final String id = TempleKey.server(server);
        for (int i = 1; i < choices.size(); i++) {
            final String other = choices.get(i).server();
            if (other != null && TempleKey.server(other).equals(id)) return i;
        }
        return 0;
    }

    /** The position of {@code server} in the list of favourites. */
    private static int position(@NonNull List<String> live, @Nullable String server) {
        if (server == null) return -1;
        final String id = TempleKey.server(server);
        for (int i = 0; i < live.size(); i++) if (TempleKey.server(live.get(i)).equals(id)) return i;
        return live.size();
    }

    /** The host of an address, with its port when it is not 443. */
    @NonNull
    public static String label(@NonNull String address) {
        String host = TempleKey.server(address);
        if (host.startsWith("https://")) host = host.substring("https://".length());
        return host;
    }
}
