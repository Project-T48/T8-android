package com.project_t48.t8.fonction;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumRefReport;
import com.projectt48.T6.model.modelCircleRights;

/**
 * What an action costs the current account (HiF 2.0.0-beta-19, APRES-TESTS.md §10): its price divided by the weight of
 * its circle, taken from its spendable points. HiF computes the costs and sends them with the circle rights; T8 only
 * says them before acting. -1 when HiF did not say (an older server, rights not read yet).
 */
public final class PointCosts {

    public static final String VOTE = "vote";
    public static final String PLACE = "place";

    private PointCosts() {
    }

    /** The cost key of a report of this kind. */
    @NonNull
    public static String report(@NonNull enumRefReport kind) {
        return "report_" + kind.name();
    }

    /** What this action costs, or -1. */
    public static double of(@Nullable modelCircleRights rights, @NonNull String action) {
        return rights == null ? -1 : rights.cost(action);
    }

    /**
     * About what these survey places cost (HiF divides their sum by the weight, this multiplies the rounded cost of
     * one: the two may differ by a few hundredths), or -1.
     */
    public static double places(@Nullable modelCircleRights rights, int places) {
        final double one = of(rights, PLACE);
        if (one < 0 || places < 0) return -1;
        return Math.round(one * places * 100.0) / 100.0;
    }
}
