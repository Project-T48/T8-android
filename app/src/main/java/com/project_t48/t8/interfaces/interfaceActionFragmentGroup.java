package com.project_t48.t8.interfaces;

import androidx.annotation.NonNull;

import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelRequestGroup;

import java.util.ArrayList;

/**
 * The interface Interface action fragment group.
 */
public interface interfaceActionFragmentGroup {
    /**
     * Add group.
     *
     * @param group the group
     */
    void addGroup(modelGroup group);
    void updateGroup(modelGroup group);
    /**
     * Retire le groupe de toutes les listes : son créateur l'a supprimé.
     *
     * @param idGroup the id group
     */
    void removeGroup(String idGroup);
    /**
     * Reported group.
     *
     * @param idGroup      the id group
     * @param listModified the list modified
     */
    void ReportedGroup(String idGroup, @NonNull ArrayList<enumRefKeyCommon> listModified);

    /**
     * Someone asks to enter a private group the account created (defect D3): the request joins « Demandes ». Called
     * from any thread.
     */
    default void requestReceived(@NonNull modelRequestGroup request) {
    }

    /** The account answered a request, maybe on another of its devices: the row in « Demandes » takes the answer. */
    default void requestAnswered(@NonNull modelRequestGroup answer) {
    }

    /** The account's request was accepted: the group joins « Suivi ». Called from any thread. */
    default void groupJoined(@NonNull modelGroup group) {
    }

    /** The account was banished from a private group, or taken out of it: the group leaves « Suivi ». */
    default void groupLeft(@NonNull String idGroup) {
    }

    /**
     * The account follows this group (G7, tests of 2026-11-24): it shows in « Suivi » only, no longer in its type tab.
     * Called from any thread.
     */
    default void groupFollowed(@NonNull modelGroup group) {
    }

    /** The account left this group (G7): it leaves « Suivi » and shows in its type tab again. */
    default void groupUnfollowed(@NonNull modelGroup group) {
    }
}
