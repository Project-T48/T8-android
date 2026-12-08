package com.project_t48.t8.mesh;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.List;

/**
 * Which pills the ephemeral section shows and which page it opens (owner, 2026-12-08: « une vraie section dédiée à 4
 * pages », « Pastille masquée »). Pure.
 */
public final class MeshPages {

    /** The pages of the section, in the order of their pills. */
    public enum Page {
        GROUP, CREATE, REQUESTS, SETTINGS
    }

    private MeshPages() {
    }

    /** « Groupe » while a group is held, « Créer » otherwise; then « Demandes » and « Réglages ». */
    @NonNull
    static List<Page> pills(boolean held) {
        return held ? List.of(Page.GROUP, Page.REQUESTS, Page.SETTINGS)
                : List.of(Page.CREATE, Page.REQUESTS, Page.SETTINGS);
    }

    /**
     * The page to show: the one asked when it is there, else the one shown, else the group held, the invitations
     * waiting, « Créer ». « Groupe » and « Créer » take each other's place when the group comes or goes.
     */
    @NonNull
    static Page target(@Nullable Page asked, @Nullable Page current, boolean held, int waiting) {
        Page page = asked != null ? asked : current;
        if (page == Page.CREATE && held) page = Page.GROUP;
        if (page == Page.GROUP && !held) page = Page.CREATE;
        if (page != null && pills(held).contains(page)) return page;
        if (held) return Page.GROUP;
        return waiting > 0 ? Page.REQUESTS : Page.CREATE;
    }
}
