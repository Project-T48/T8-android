package com.project_t48.t8.bubble;

import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.util.Log;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.instances.InstanceIdentityView;
import com.project_t48.t8.instances.InstanceProfiles;

/**
 * The head of the bubble (UI v2 part 5, owner 2026-12-01: « Logo de l'instance »): the strong glass ringed by the
 * ambiance, holding the logo of the instance shown last in the opened bubble (the main server or a favourite), the
 * logo of T8 for an instance without one. When someone writes or begins to type, their avatar passes on the head for a
 * moment ({@link #FLASH_MS}), then the logo comes back.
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
        head.setImageDrawable(new BitmapDrawable(head.getResources(), avatar));
        head.postDelayed(backToLogo, FLASH_MS);
    }

    /** Stops the return to the logo: the bubble leaves the screen. */
    void release() {
        head.removeCallbacks(backToLogo);
    }

    private void showLogo() {
        final String logo = address.isEmpty() ? "" : InstanceProfiles.of(address).logoUrl();
        if (logo.isEmpty()) head.setImageResource(R.drawable.t8);
        else InstanceIdentityView.showLogo(head, logo);
    }
}
