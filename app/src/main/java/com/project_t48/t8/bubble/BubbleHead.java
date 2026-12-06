package com.project_t48.t8.bubble;

import android.animation.ValueAnimator;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.RotateDrawable;
import android.util.Log;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.instances.InstanceProfiles;

/**
 * The head of the bubble (UI v2 part 5, owner 2026-12-01: « Logo de l'instance »): the strong glass ringed by the
 * ambiance, holding the logo of the instance shown last in the opened bubble (the main server or a favourite), the
 * logo of T8 for an instance without one. When someone writes or begins to type, their avatar passes on the head for a
 * moment ({@link #FLASH_MS}), then the logo comes back.
 *
 * <p>Its ring says the connection ({@link HeadState}, BULLE-V2 C6 and G6): the ambiance, still, once the groups are
 * joined; the ambiance dashed and turning while they join; the error colour dashed when the stream is cut. The turn is a
 * {@link ValueAnimator}: cut with the animations of the device, the ring stays still.
 */
final class BubbleHead {

    private static final String TAG = "T8Bubble";
    /** How long the avatar of an author stays on the head. */
    static final long FLASH_MS = 2500L;

    @NonNull
    private final ImageView head;
    /** The address of the instance whose logo the head shows. */
    @NonNull
    private String address = "";
    private boolean main = true;
    private final Runnable backToLogo = this::showLogo;
    @NonNull
    private HeadState state = HeadState.CONNECTED;
    /** The turn of the dashed ring while the connection comes; {@code null} otherwise. */
    @Nullable
    private ValueAnimator turn;
    /** How long the dashed ring takes to turn once. */
    private static final long TURN_MS = 1600;

    BubbleHead(@NonNull ImageView head) {
        this.head = head;
        head.setBackground(Look.of(head.getContext()).head());
        final int inset = head.getResources().getDimensionPixelSize(R.dimen.v2_space_s);
        head.setPadding(inset, inset, inset, inset);
        head.setScaleType(ImageView.ScaleType.CENTER_CROP);
        Look.round(head);
    }

    /** The head shows the logo of {@code address} from now on ({@code main}: the main server). */
    void showInstance(@NonNull String address, boolean main) {
        if (!address.equals(this.address)) Log.i(TAG, "tête de la bulle : logo de " + (main ? "l'instance principale" : address));
        this.address = address;
        this.main = main;
        head.removeCallbacks(backToLogo);
        showLogo();
    }

    /** The avatar of an author passes on the head, then the logo comes back. */
    void flash(@Nullable Bitmap avatar) {
        if (avatar == null) return;
        head.removeCallbacks(backToLogo);
        head.setImageDrawable(circle(avatar));
        head.postDelayed(backToLogo, FLASH_MS);
    }

    /** The ring of {@code next}: still, turning or cut. */
    void state(@NonNull HeadState next) {
        if (next == state && (next == HeadState.CONNECTED || head.getForeground() != null)) return;
        Log.i(TAG, "tête de la bulle : " + state.name() + " → " + next.name());
        state = next;
        stopTurn();
        final Look look = Look.of(head.getContext());
        switch (next) {
            case CONNECTED -> {
                head.setBackground(look.head());
                head.setForeground(null);
            }
            case CONNECTING -> {
                head.setBackground(look.headBare());
                final RotateDrawable ring = new RotateDrawable();
                ring.setDrawable(look.dashedRing(look.ambiance().accent()));
                ring.setFromDegrees(0f);
                ring.setToDegrees(360f);
                head.setForeground(ring);
                if (com.project_t48.t8.fonction.Motion.animationsEnabled()) {
                    final ValueAnimator animator = ValueAnimator.ofInt(0, 10_000);
                    animator.setDuration(TURN_MS);
                    animator.setRepeatCount(ValueAnimator.INFINITE);
                    animator.setInterpolator(new android.view.animation.LinearInterpolator());
                    animator.addUpdateListener(a -> ring.setLevel((Integer) a.getAnimatedValue()));
                    turn = animator;
                    animator.start();
                }
            }
            case CUT -> {
                head.setBackground(look.headBare());
                head.setForeground(look.dashedRing(look.color(R.color.v2_error_edge)));
            }
        }
    }

    @NonNull
    HeadState state() {
        return state;
    }

    private void stopTurn() {
        final ValueAnimator animator = turn;
        turn = null;
        if (animator != null) animator.cancel();
    }

    /** Stops the return to the logo and the turn of the ring: the bubble leaves the screen. */
    void release() {
        head.removeCallbacks(backToLogo);
        stopTurn();
    }

    /**
     * The logo, cut round inside the ring (owner, 2026-12-06: « l'icône de la bulle n'est pas rounded »): the view is
     * clipped to a circle, but its padding left a square picture inside the ring.
     */
    private void showLogo() {
        final String logo = address.isEmpty() ? "" : InstanceProfiles.of(address).logoUrl();
        if (logo.isEmpty()) {
            final android.graphics.Bitmap t8 = android.graphics.BitmapFactory.decodeResource(head.getResources(),
                    R.drawable.t8);
            if (t8 != null) head.setImageDrawable(circle(t8));
            else head.setImageResource(R.drawable.t8);
            return;
        }
        head.setVisibility(android.view.View.VISIBLE);
        new com.project_t48.t8.fonction.fonctionCommonDownloadBitmap(head.getContext().getApplicationContext())
                .glide(logo, com.project_t48.t8.client.ClientVersion.with(null))
                .circleCrop()
                .into(head);
    }

    /** A picture cut round, as the ring around it. */
    @NonNull
    private android.graphics.drawable.Drawable circle(@NonNull Bitmap picture) {
        final androidx.core.graphics.drawable.RoundedBitmapDrawable round =
                androidx.core.graphics.drawable.RoundedBitmapDrawableFactory.create(head.getResources(), picture);
        round.setCircular(true);
        round.setAntiAlias(true);
        return round;
    }
}
