package com.project_t48.t8.adapter;

import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumTypeGroup;
import com.projectt48.T6.model.modelGroup;

/** What a row of a followed group offers, decided without a view, and tested. */
public final class GroupRowRules {

    private GroupRowRules() {
    }

    /**
     * True when the account created this private group: its row offers « Supprimer ce groupe » instead of « Quitter »
     * (defect D18 of the tests of 2026-11-25, owner's choice: the creator of a private group deletes it, he does not
     * leave it; a private group left by its creator lived on without anyone to accept, ban or delete). HiF refuses the
     * departure all the same.
     *
     * @param me the account's id on the group's server
     */
    public static boolean creatorOfPrivate(@Nullable modelGroup group, @Nullable String me) {
        return group != null && me != null && !me.isEmpty() && group.getTypeGroup() == enumTypeGroup.Private
                && me.equals(group.getIdUser());
    }
}
