package com.project_t48.t8.design;

import android.util.Log;
import android.view.View;
import android.view.ViewTreeObserver;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

/**
 * Keeps the pages of a {@link ViewPager2} as wide as the pager (owner, 2026-12-01, again 2026-12-06: in the public sheet
 * opened from the bubble, « le système d'information users n'utilise pas une page complète », the « info user » page
 * was half as wide as the pager and the « info group » page showed beside it; changing page put it right).
 *
 * <p>The pages were laid out while the window was still narrow and kept that width. Asking them to lay out again
 * ({@code requestLayout}, the first fix) did not help on the device; what does is what changing page does: the pages
 * are built again. So after every layout of the window, a page narrower or wider than the pages' list builds the pages
 * again, at the page shown — a few times at most for one width, never a loop. Logcat {@code T8Pages}.
 */
public final class FullPages {

    static final String TAG = "T8Pages";
    /** The times the pages are built again for one width, before giving up (a page that never fits: no loop). */
    static final int MAX_REBUILDS = 3;

    private FullPages() {
    }

    /** Watches {@code pager}; {@code what} names it in Logcat. */
    public static void keep(@NonNull ViewPager2 pager, @NonNull String what) {
        final int[] width = {-1};
        final int[] rebuilds = {0};
        final ViewTreeObserver.OnGlobalLayoutListener check = () -> {
            final View inner = pager.getChildAt(0);
            if (!(inner instanceof RecyclerView pages) || pages.getWidth() <= 0) return;
            if (pages.getWidth() != width[0]) {
                width[0] = pages.getWidth();
                rebuilds[0] = 0;
            }
            final int wrong = wrongPage(pages.getWidth(), widths(pages));
            if (wrong < 0 || rebuilds[0] >= MAX_REBUILDS) return;
            rebuilds[0]++;
            Log.w(TAG, "« " + what + " » : pages de " + width[0] + " px, une page de " + wrong
                    + " px : les pages sont reconstruites (" + rebuilds[0] + "/" + MAX_REBUILDS + ")");
            // after this layout pass, not inside it
            pager.post(() -> rebuild(pager, pages));
        };
        pager.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(@NonNull View view) {
                view.getViewTreeObserver().addOnGlobalLayoutListener(check);
            }

            @Override
            public void onViewDetachedFromWindow(@NonNull View view) {
                view.getViewTreeObserver().removeOnGlobalLayoutListener(check);
            }
        });
        if (pager.isAttachedToWindow()) pager.getViewTreeObserver().addOnGlobalLayoutListener(check);
    }

    /**
     * The width of the first page laid out that is not as wide as the pages' list, or -1 when all are (or none is laid
     * out yet). Pure: tested on the JVM.
     */
    static int wrongPage(int listWidth, @NonNull int[] pageWidths) {
        for (int page : pageWidths) {
            if (page > 0 && page != listWidth) return page;
        }
        return -1;
    }

    private static int[] widths(@NonNull RecyclerView pages) {
        final int[] widths = new int[pages.getChildCount()];
        for (int i = 0; i < widths.length; i++) widths[i] = pages.getChildAt(i).getWidth();
        return widths;
    }

    /** Builds the pages again at the current width, on the page shown, as changing page does. */
    private static void rebuild(@NonNull ViewPager2 pager, @NonNull RecyclerView pages) {
        final RecyclerView.Adapter<?> adapter = pager.getAdapter();
        if (adapter == null || !pager.isAttachedToWindow()) return;
        final int shown = pager.getCurrentItem();
        pages.getRecycledViewPool().clear();
        pager.setAdapter(null);
        pager.setAdapter(adapter);
        pager.setCurrentItem(shown, false);
    }
}
