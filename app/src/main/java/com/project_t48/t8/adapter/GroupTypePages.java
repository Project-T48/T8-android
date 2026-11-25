package com.project_t48.t8.adapter;

import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.enums.enumTypeGroup;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T7.records.groupsPage;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Every group of the « Public », « Protected » and « Private » tabs, page by page (defect D14 of the tests of
 * 2026-11-25, owner's choice): the tabs only showed the 10 most followed groups read once at startup, and a group
 * just created never came in. Each tab is read again from its first page when the groups screen opens, and its next
 * page comes while the list is scrolled to its end (HiF {@code selectGroupPage}, T7 {@code groups().page}).
 *
 * <p>Pages only add groups and refresh the ones shown (their member count); a group deleted leaves through the stream,
 * as before. A group the account follows stays in « Suivi » only (G7).
 */
public final class GroupTypePages {

    private static final String TAG = "GroupTypePages";

    /** How many groups one page reads. */
    public static final int PAGE = 20;
    /** The groups screen reopened within this time does not read the tabs again. */
    static final long REFRESH_MIN_MS = 10_000;
    /** The next page is asked for when this few rows are left below the last one shown. */
    public static final int AHEAD = 4;

    /** The three tabs read page by page. */
    public static final enumRefKeyCommon[] TYPES = {enumRefKeyCommon.Public, enumRefKeyCommon.Protected,
            enumRefKeyCommon.Private};

    /** Where one tab stands. */
    static final class State {
        int next = 0;
        boolean more = true;
        boolean loading = false;
        /** Bumped by each refresh: the answer of a page asked before it is dropped. */
        int generation = 0;
    }

    private final Map<enumRefKeyCommon, State> states = new EnumMap<>(enumRefKeyCommon.class);
    private final Function<enumRefKeyCommon, GroupListAdapter> tabs;
    private long refreshedAt = 0;

    /** @param tabs the list of a tab, or null when the tab does not exist */
    GroupTypePages(@NonNull Function<enumRefKeyCommon, GroupListAdapter> tabs) {
        this.tabs = tabs;
        for (enumRefKeyCommon type : TYPES) states.put(type, new State());
    }

    /** True for the tabs read page by page. */
    public static boolean paged(@Nullable enumRefKeyCommon tag) {
        for (enumRefKeyCommon type : TYPES) {
            if (type == tag) return true;
        }
        return false;
    }

    /** The groups screen opened: each tab is read again from its first page, unless it just was. */
    public synchronized void refresh(long now) {
        if (now - refreshedAt < REFRESH_MIN_MS) return;
        refreshedAt = now;
        for (enumRefKeyCommon type : TYPES) {
            final State state = states.get(type);
            state.generation++;
            state.next = 0;
            state.more = true;
            state.loading = false;
            load(type, state);
        }
    }

    /** The list of this tab was scrolled near its end: its next page, if there is one and none is on its way. */
    public synchronized void more(@NonNull enumRefKeyCommon type) {
        final State state = states.get(type);
        if (state == null || !state.more || state.loading) return;
        load(type, state);
    }

    private void load(@NonNull enumRefKeyCommon type, @NonNull State state) {
        state.loading = true;
        final int from = state.next;
        final int generation = state.generation;
        final enumTypeGroup kind = enumTypeGroup.valueOf(type.name());
        t8Call.run(() -> t8Client.get(T8Context.getAppContext()).groups().page(kind, from, PAGE),
                new t8Call.onResult<groupsPage>() {
                    @Override
                    public void onSuccess(groupsPage page) {
                        received(type, generation, from, page);
                    }

                    @Override
                    public void onFailure(@Nullable String reason) {
                        failed(type, generation, from, reason);
                    }
                });
    }

    private void received(@NonNull enumRefKeyCommon type, int generation, int from, @NonNull groupsPage page) {
        final List<modelGroup> shown;
        synchronized (this) {
            final State state = states.get(type);
            if (state == null || state.generation != generation) return;
            state.loading = false;
            state.next = page.next();
            state.more = page.more() && page.next() > from;
            shown = notFollowed(page.groups());
        }
        Log.i(TAG, "groupes " + type + " : page de " + from + ", " + page.groups().size() + " reçu(s), "
                + shown.size() + " montré(s), suite à " + page.next() + (page.more() ? "" : ", fin de la liste"));
        final GroupListAdapter tab = tabs.apply(type);
        if (tab == null || shown.isEmpty()) return;
        // the rows shown take the member count read now; the new groups come in after them
        for (modelGroup group : shown) tab.updateItem(group);
        tab.addGroup(new ArrayList<>(shown));
    }

    private synchronized void failed(@NonNull enumRefKeyCommon type, int generation, int from, @Nullable String reason) {
        final State state = states.get(type);
        if (state == null || state.generation != generation) return;
        state.loading = false;
        Log.w(TAG, "groupes " + type + " : page de " + from + " refusée (" + reason + ") ; le défilement réessaiera");
    }

    /** The groups the account does not follow: a followed group is shown in « Suivi » only (G7). */
    @NonNull
    static List<modelGroup> notFollowed(@Nullable List<modelGroup> groups) {
        final List<modelGroup> kept = new ArrayList<>();
        if (groups == null) return kept;
        final Set<String> followed = new HashSet<>();
        for (modelGroup group : fonctionUserPreferences.getListModelGroupByRequest(enumRefActionGroupSuivi.suivi)) {
            if (group != null && group.getIdGroup() != null) followed.add(group.getIdGroup());
        }
        for (modelGroup group : groups) {
            if (group != null && group.getIdGroup() != null && !followed.contains(group.getIdGroup())) kept.add(group);
        }
        return kept;
    }
}
