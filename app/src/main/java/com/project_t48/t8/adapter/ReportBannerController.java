package com.project_t48.t8.adapter;


import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.design.StateBanner;

import java.util.function.BooleanSupplier;

/**
 * The « N groupes signalés sont masqués » banner of a list of groups.
 *
 * <p>It is decided <em>once for the whole list</em>, from the number of reported groups it contains, and no longer
 * row by row at binding: a counter incremented at each binding never went down again, and the last bound row,
 * reported or not, made the banner appear or disappear (AD-01, AD-02). It also depends on the « lire les contenus
 * signalés » setting: a reader who accepted it sees the reported groups, and the banner has nothing left to say.
 *
 * <p>The page that displays the list may disappear without the list: the banner is only held while a page is
 * attached, because it retains the activity.
 */
final class ReportBannerController {

    private final BooleanSupplier readAllowedSource;
    /**
     * True when the user has accepted to see reported content.
     */
    private boolean readAllowed;
    /**
     * The banner of the page that displays the list, or {@code null} when no page displays it.
     */
    @Nullable
    private StateBanner banner;

    /**
     * @param readAllowedSource reads the « lire les contenus signalés » setting at each call
     */
    ReportBannerController(@NonNull BooleanSupplier readAllowedSource) {
        this.readAllowedSource = readAllowedSource;
        this.readAllowed = readAllowedSource.getAsBoolean();
    }

    /**
     * True when reported groups are displayed like the others: their rows are no longer hidden.
     */
    boolean isReadAllowed() {
        return readAllowed;
    }

    /**
     * The banner is displayed when reported groups are hidden, that is when there are some and the reader has not
     * accepted to see them.
     */
    static boolean isShown(int reportedCount, boolean readAllowed) {
        return reportedCount > 0 && !readAllowed;
    }

    /**
     * Reads the setting again: it may have changed since the last display of the list.
     *
     * @return true if it changed, in which case the rows are to be redrawn (they hide or show according to it)
     */
    boolean refreshSetting() {
        final boolean allowed = readAllowedSource.getAsBoolean();
        if (allowed == readAllowed) return false;
        readAllowed = allowed;
        return true;
    }

    /**
     * Attaches the banner of the page that displays the list. To be called on the display thread, then {@link
     * #update}: until then the banner keeps the state of the previous page.
     */
    void attach(@NonNull StateBanner view) {
        banner = view;
    }

    /**
     * Releases the banner of a page that is no longer displayed.
     */
    void detach() {
        banner = null;
    }

    /**
     * Shows or hides the banner for a list that contains this number of reported groups. Without an attached page,
     * there is nothing to do: {@link #attach} followed by {@link #update} brings it up to date.
     */
    void update(int reportedCount) {
        final StateBanner view = banner;
        if (view == null) return;

        // the one state banner of T8 (part 1 of HiF INTERFACE-V2-PARTIES.md): what the list hides, on purpose
        if (isShown(reportedCount, readAllowed)) {
            view.show(StateBanner.Kind.HIDDEN, view.getContext().getString(R.string.groups_reported_banner, reportedCount));
        } else {
            view.hide();
        }
    }
}
