package com.project_t48.t8.groupsearch;

import androidx.annotation.NonNull;

import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelGroupAround;

import java.text.NumberFormat;

/** What « autour de moi » decides without the server (HiF APRES-TESTS.md §1). */
public final class AroundRules {

    private AroundRules() {
    }

    /** A distance as the user reads it: « 0.4 », « 12 » (one decimal under 10 km). */
    @NonNull
    public static String distance(double kilometres) {
        final NumberFormat format = NumberFormat.getNumberInstance();
        format.setMaximumFractionDigits(kilometres < 10 ? 1 : 0);
        format.setMinimumFractionDigits(0);
        return format.format(kilometres);
    }

    /** The group a sheet opens, from what « autour de moi » gives of it. */
    @NonNull
    public static modelGroup asGroup(@NonNull modelGroupAround around) {
        final modelGroup group = new modelGroup();
        group.setIdGroup(around.getIdGroup());
        group.setIdUser(around.getIdUser());
        group.setTypeGroup(around.getTypeGroup());
        group.setName(around.getName());
        group.setDescriptif(around.getDescriptif());
        group.setBackground(around.getBackground());
        group.setDate(around.getDate());
        group.setReported(around.isReported());
        return group;
    }
}
