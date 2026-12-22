package com.project_t48.t8.fonction;

import android.view.View;

import androidx.annotation.Nullable;

/**
 * Showing or hiding a view, in one line that cannot forget the other branch.
 *
 * <p>In a list row, the same view serves different elements. Writing {@code if (x) view.setVisibility(VISIBLE) else
 * view.setVisibility(GONE)} takes two lines, and the second is the one that gets forgotten: the view then stays
 * hidden for all the following rows (AD-03, AD-15, AD-16, AD-113, AD-120, AD-151, AD-175, AD-180 of the report).
 * {@link #setVisible} gives the wanted state, whichever it is, at each call.
 */
public final class Views {

    private Views() {
    }

    /**
     * Shows the view ({@code VISIBLE}) or removes it from the layout ({@code GONE}).
     *
     * <p>A missing view is ignored: bindings sometimes receive an optional view (a layout that does not exist in one
     * variant), and the null test must not be rewritten at each call.
     *
     * <p>{@code GONE} frees the space, as the existing places did; {@code INVISIBLE} (which keeps it) is not offered,
     * it is set by hand where the layout requires it.
     */
    public static void setVisible(@Nullable View view, boolean visible) {
        if (view != null) view.setVisibility(visibilityOf(visible));
    }

    /**
     * The visibility constant that matches the wanted state. Separated from {@link #setVisible} so that this contract
     * can be checked without a view (hence without a device).
     */
    static int visibilityOf(boolean visible) {
        return visible ? View.VISIBLE : View.GONE;
    }
}
