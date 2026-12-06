package com.project_t48.t8.bubble;

import android.util.Log;
import android.view.View;
import android.view.ViewTreeObserver;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.SimpleItemAnimator;

/**
 * The band of groups of the opened bubble shows its pills (owner, 2026-12-06: « la 1ère bubble n'indique pas les
 * groupes […] le bug viendrait de l'actualisation de l'interface : lorsque le clavier s'ouvre ou qu'un message vient,
 * cela réactualise les tailles et le contenu apparaît » — the culprit could not be isolated; only the payloads looked
 * odd).
 *
 * <p>Every possible cause is now watched and written in Logcat ({@link #TAG}) instead of guessed:
 * <ul>
 *   <li>a pill bound again without a payload faded out and in (the change animation of RecyclerView): a pill caught in
 *       that fade while the bubble window was being resized kept its transparency. The band has no change animation
 *       any more ({@link #dress}): a pill is bound again in place, payload or not;</li>
 *   <li>the band measured while the bubble was still its head (its panel 0 px wide) kept a height of nothing until
 *       the next change of size (the keyboard, a message). After the first layout of the opened bubble, a band that has
 *       groups but shows no pill, or none of its height, is laid out again ({@link #afterOpening}).</li>
 * </ul>
 */
public final class BandCheck {

    /** Logcat tag of the band of the bubble. */
    public static final String TAG = "T8BubbleBand";

    private BandCheck() {
    }

    /** The band binds a pill again in place: no fade between its old and its new look. */
    public static void dress(@NonNull RecyclerView band) {
        if (band.getItemAnimator() instanceof SimpleItemAnimator animator) {
            animator.setSupportsChangeAnimations(false);
        }
    }

    /**
     * True when a band holding {@code items} groups shows none of them: no pill laid out, a band no taller than its
     * paddings, or no width. Pure: tested on the JVM.
     *
     * @param paddings its top and bottom paddings together
     */
    public static boolean shownEmpty(int items, int height, int paddings, int width, int pillsLaidOut) {
        if (items <= 0) return false;
        return pillsLaidOut == 0 || height <= paddings || width <= 0;
    }

    /**
     * After the next layout of the opened bubble, checks {@code band} once ({@code what} names it in Logcat); a band
     * shown empty is bound again and laid out again, then checked one more time for the log.
     */
    public static void afterOpening(@NonNull View root, @NonNull RecyclerView band, @NonNull String what) {
        once(root, () -> {
            if (!check(band, what, "ouverture")) return;
            final RecyclerView.Adapter<?> adapter = band.getAdapter();
            if (adapter != null) adapter.notifyDataSetChanged();
            band.requestLayout();
            once(root, () -> check(band, what, "après remise en page"));
        });
    }

    /** Writes the state of the band; true when it is shown empty. */
    private static boolean check(@NonNull RecyclerView band, @NonNull String what, @NonNull String when) {
        final RecyclerView.Adapter<?> adapter = band.getAdapter();
        final int items = adapter == null ? 0 : adapter.getItemCount();
        final int paddings = band.getPaddingTop() + band.getPaddingBottom();
        float alpha = 1f;
        for (int i = 0; i < band.getChildCount(); i++) alpha = Math.min(alpha, band.getChildAt(i).getAlpha());
        final boolean empty = shownEmpty(items, band.getHeight(), paddings, band.getWidth(), band.getChildCount());
        final String state = "bandeau « " + what + " » (" + when + ") : " + items + " groupe(s), "
                + band.getChildCount() + " case(s) posée(s), " + band.getWidth() + "×" + band.getHeight() + " px"
                + (band.getVisibility() == View.VISIBLE ? "" : ", pas visible") + ", alpha min " + alpha;
        if (empty) Log.w(TAG, state + " : vide à l'écran, il est remis en page");
        else Log.i(TAG, state);
        return empty;
    }

    /** Runs {@code then} once, after the next layout of {@code root}. */
    private static void once(@NonNull View root, @NonNull Runnable then) {
        root.getViewTreeObserver().addOnGlobalLayoutListener(new ViewTreeObserver.OnGlobalLayoutListener() {
            @Override
            public void onGlobalLayout() {
                root.getViewTreeObserver().removeOnGlobalLayoutListener(this);
                // after this layout pass, not inside it
                root.post(then);
            }
        });
    }
}
