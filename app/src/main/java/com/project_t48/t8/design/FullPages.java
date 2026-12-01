package com.project_t48.t8.design;

import android.util.Log;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

/**
 * Keeps the pages of a {@link ViewPager2} as wide as the pager (owner, 2026-12-01: in the public sheet opened from the
 * bubble, the « info user » page was half as wide as the pager and the « info group » page overlapped it). A page laid
 * out while the window was narrower kept that width; when the pager's width changes, or a page is not as wide as it,
 * the difference is written in Logcat ({@code T8Pages}) and every page is measured again.
 */
public final class FullPages {

    static final String TAG = "T8Pages";

    private FullPages() {
    }

    /** Watches {@code pager}; {@code what} names it in Logcat. */
    public static void keep(@NonNull ViewPager2 pager, @NonNull String what) {
        // the width the pages were last measured again for: once per width, never a loop of layouts
        final int[] handled = {-1};
        pager.addOnLayoutChangeListener((view, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            final int width = right - left;
            final View inner = pager.getChildAt(0);
            if (!(inner instanceof RecyclerView pages) || width <= 0) return;
            final boolean resized = oldRight - oldLeft != width && oldRight - oldLeft > 0;
            final int narrow = narrowPage(pages, width);
            if (!resized && narrow < 0) return;
            if (handled[0] == width) return;
            handled[0] = width;
            Log.w(TAG, "« " + what + " » : pager de " + width + " px"
                    + (resized ? " (avant " + (oldRight - oldLeft) + " px)" : "")
                    + (narrow >= 0 ? ", une page de " + narrow + " px" : "") + " : les pages sont remesurées");
            // after this layout pass, not inside it
            pager.post(() -> {
                for (int i = 0; i < pages.getChildCount(); i++) pages.getChildAt(i).requestLayout();
                pages.requestLayout();
                pager.setCurrentItem(pager.getCurrentItem(), false);
            });
        });
    }

    /** The width of the first page that is not as wide as the pager, or -1. */
    private static int narrowPage(@NonNull RecyclerView pages, int width) {
        for (int i = 0; i < pages.getChildCount(); i++) {
            final int page = pages.getChildAt(i).getWidth();
            if (page > 0 && page != width) return page;
        }
        return -1;
    }
}
