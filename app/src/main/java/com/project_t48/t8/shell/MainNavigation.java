package com.project_t48.t8.shell;

import androidx.annotation.NonNull;

/**
 * Where the main screen is (HiF INTERFACE-V2-PARTIES.md, part 3; owner, 2026-11-30: four tabs at the bottom instead of
 * the drawer): one of the four tabs, at its root or on a page opened from it (a new group from Groupes, the account or
 * the settings from Moi). The back key brings a page back to the root of its tab; at a root, the rule of the two
 * presses to leave applies ({@link BackPressRule}). Pure: the screen keeps it and saves it across a rotation.
 */
public final class MainNavigation {

    /** The four tabs, in their order on the bar. */
    public enum Tab {
        /** The groups (Suivi, Public, Protected, Private, the favourites mixed in); « + » creates. */
        GROUPS,
        /** The news of T8 and of the server. */
        NEWS,
        /** The Alerts section, the errors of T8 with them (owner, 2026-11-30). */
        ALERTS,
        /** The account, the instances, the servers, the settings, the logout. */
        ME
    }

    @NonNull
    private Tab tab = Tab.GROUPS;
    private boolean atRoot = true;

    /** The root of {@code tab} is shown. */
    public void root(@NonNull Tab tab) {
        this.tab = tab;
        atRoot = true;
    }

    /** A page of {@code tab} is shown, above its root. */
    public void page(@NonNull Tab tab) {
        this.tab = tab;
        atRoot = false;
    }

    @NonNull
    public Tab tab() {
        return tab;
    }

    public boolean atRoot() {
        return atRoot;
    }

    /** True when the back key brings the screen back to the root of its tab (instead of the rule to leave). */
    public boolean backToRoot() {
        return !atRoot;
    }

    /** What a rotation keeps: the tab and whether a page is open, in one number. */
    public int save() {
        return tab.ordinal() * 2 + (atRoot ? 0 : 1);
    }

    /** Takes back what {@link #save} kept; an unknown number leaves the groups at their root. */
    public void restore(int saved) {
        final Tab[] tabs = Tab.values();
        if (saved < 0 || saved / 2 >= tabs.length) {
            root(Tab.GROUPS);
            return;
        }
        tab = tabs[saved / 2];
        atRoot = saved % 2 == 0;
    }
}
