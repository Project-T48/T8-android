package com.project_t48.t8.design;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.PixelCopy;
import android.view.View;
import android.view.Window;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.UiExecutors;

import java.util.function.Consumer;

/**
 * The frozen blur behind a window (owner, 2026-11-30: « flou figé et grain »): when a window opens, the screen of its
 * activity is copied once, small, blurred, and laid under the veil. Nothing is blurred live: lists scrolling behind cost
 * nothing, on every device from Android 10.
 *
 * <p>The copy is taken with {@link PixelCopy} from the activity's window: it reads what the screen shows, hardware
 * bitmaps included (drawing the views on a software canvas would fail on them). Without an activity (the bubble, a
 * window over other applications), there is nothing T8 may copy: the veil stays alone (BULLE-V2.md Q3).
 */
public final class FrozenBlur {

    private static final String TAG = "T8Look";
    /** The copy is taken at a quarter of the screen: the blur hides the details, the work is 16 times smaller. */
    static final int SCALE = 4;
    /** The blur radius on the small copy, in its pixels: about 24 pixels of the screen. */
    static final int RADIUS = 6;

    private FrozenBlur() {
    }

    /**
     * Copies and blurs the screen of {@code activity}, then hands the blurred screen, the veil laid over it, to
     * {@code ready} on the main thread. Nothing is handed when the copy is not possible (no activity, a window not
     * drawn yet, a refusal of the system): the caller keeps the veil alone.
     */
    public static void capture(@Nullable Activity activity, @NonNull Look look, @NonNull Consumer<Drawable> ready) {
        if (activity == null || activity.isFinishing() || activity.isDestroyed()) return;
        final Window window = activity.getWindow();
        final View decor = window != null ? window.peekDecorView() : null;
        if (decor == null || decor.getWidth() == 0 || decor.getHeight() == 0) return;
        final int width = Math.max(1, decor.getWidth() / SCALE);
        final int height = Math.max(1, decor.getHeight() / SCALE);
        final Bitmap copy;
        try {
            copy = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        } catch (OutOfMemoryError e) {
            Log.w(TAG, "flou figé : pas de mémoire pour la copie de l'écran");
            return;
        }
        final Handler main = new Handler(Looper.getMainLooper());
        try {
            PixelCopy.request(window, copy, result -> {
                if (result != PixelCopy.SUCCESS) {
                    Log.w(TAG, "flou figé : copie de l'écran refusée (" + result + "), voile seul");
                    return;
                }
                UiExecutors.io().execute(() -> {
                    final int[] pixels = new int[width * height];
                    copy.getPixels(pixels, 0, width, 0, 0, width, height);
                    Blur.blur(pixels, width, height, RADIUS);
                    copy.setPixels(pixels, 0, width, 0, 0, width, height);
                    main.post(() -> {
                        final BitmapDrawable frozen = new BitmapDrawable(activity.getResources(), copy);
                        frozen.setFilterBitmap(true);
                        ready.accept(new LayerDrawable(new Drawable[]{frozen, look.veil()}));
                    });
                });
            }, main);
        } catch (IllegalArgumentException e) {
            // the window has no surface (being destroyed): the veil alone
            Log.w(TAG, "flou figé : fenêtre sans surface, voile seul");
        }
    }
}
