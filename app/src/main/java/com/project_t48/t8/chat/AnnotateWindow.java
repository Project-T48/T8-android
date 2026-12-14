package com.project_t48.t8.chat;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.project_t48.t8.R;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.function.Consumer;

/**
 * The window where the author draws on the attached photo (HiF FORMATS.md, « photo annotée »): four colours, « Annuler
 * le trait », then the photo is flattened to a new JPEG of the cache, which takes the place of the attached one.
 * Logcat: {@code T8Annotate}.
 */
public final class AnnotateWindow {

    static final String TAG = "T8Annotate";
    /** The longest side the photo is drawn on, and sent at: enough for a phone, light for HiF. */
    static final int MAX_SIDE = 2048;
    private static final int[] COLORS = {0xFFFFFFFF, 0xFF111111, 0xFFE53935, 0xFFFFD600};

    private AnnotateWindow() {
    }

    /**
     * @param path     the attached photo on this phone
     * @param onResult the flattened photo, on the display thread; never called when the author cancels or draws nothing
     */
    public static void open(@NonNull Context context, @NonNull String path, @NonNull Consumer<File> onResult) {
        // the photo is decoded off the display thread, turned as its EXIF says (Glide does both)
        new Thread(() -> {
            Bitmap decoded = null;
            try {
                decoded = Glide.with(context.getApplicationContext()).asBitmap().load(new File(path))
                        .override(MAX_SIDE, MAX_SIDE).fitCenter().submit().get();
            } catch (Exception unreadable) {
                Log.w(TAG, "photo à annoter illisible : " + unreadable);
                if (unreadable instanceof InterruptedException) Thread.currentThread().interrupt();
            }
            final Bitmap photo = decoded;
            fonctionCallHandlerSecure.runOnUiThread(() -> {
                if (photo == null) {
                    com.project_t48.t8.fonction.fonctionSnackBarService.make(context,
                            context.getString(R.string.format_annotate_unreadable),
                            com.google.android.material.snackbar.Snackbar.LENGTH_SHORT).show();
                    return;
                }
                show(context, photo, onResult);
            });
        }, "t8Annotate").start();
    }

    private static void show(@NonNull Context context, @NonNull Bitmap photo, @NonNull Consumer<File> onResult) {
        final WaveWindow window = WaveWindow.create(context).title(R.string.format_annotate_title).cancelable(false);
        final Context themed = window.inflater().getContext();
        final LinearLayout body = new LinearLayout(themed);
        body.setOrientation(LinearLayout.VERTICAL);
        final AnnotateView canvas = new AnnotateView(themed);
        canvas.setPhoto(photo);
        body.addView(canvas, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, px(context, 340)));
        body.addView(palette(themed, canvas));
        window.add(body);
        window.action(R.string.format_annotate_done, WaveWindow.Kind.MAIN, shown -> {
            if (!canvas.drawn()) {
                shown.dismiss();
                return;
            }
            final Bitmap flat = canvas.flatten();
            shown.dismiss();
            if (flat != null) save(context, flat, onResult);
        });
        window.action(R.string.format_annotate_undo, WaveWindow.Kind.NEUTRAL, shown -> canvas.undo());
        window.action(R.string.format_cancel, WaveWindow.Kind.NEUTRAL, null);
        window.show("format : annoter la photo");
    }

    /** One round button per colour; the chosen one is ringed by the ambiance. */
    @NonNull
    private static View palette(@NonNull Context context, @NonNull AnnotateView canvas) {
        final LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(android.view.Gravity.CENTER);
        final int side = px(context, 32);
        final int accent = Look.of(context).ambiance().accent();
        final View[] dots = new View[COLORS.length];
        for (int i = 0; i < COLORS.length; i++) {
            final int color = COLORS[i];
            final View dot = new View(context);
            dot.setBackground(dot(color, i == 0 ? accent : 0, px(context, 3)));
            dot.setContentDescription(context.getString(R.string.format_annotate_colour, i + 1));
            dot.setOnClickListener(view -> {
                canvas.setColor(color);
                for (int j = 0; j < dots.length; j++) {
                    dots[j].setBackground(dot(COLORS[j], dots[j] == view ? accent : 0, px(context, 3)));
                }
            });
            dots[i] = dot;
            final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(side, side);
            params.setMargins(px(context, 8), px(context, 10), px(context, 8), px(context, 4));
            row.addView(dot, params);
        }
        return row;
    }

    @NonNull
    private static GradientDrawable dot(int color, int ring, int ringPx) {
        final GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(color);
        drawable.setStroke(ringPx, ring == 0 ? 0x66FFFFFF : ring);
        return drawable;
    }

    /** Writes the flattened photo off the display thread, then hands it over. */
    private static void save(@NonNull Context context, @NonNull Bitmap flat, @NonNull Consumer<File> onResult) {
        final File target = new File(FormatFiles.dir(context), "annotated_" + System.currentTimeMillis() + ".jpg");
        new Thread(() -> {
            @Nullable File written = target;
            try (OutputStream out = new FileOutputStream(target)) {
                if (!flat.compress(Bitmap.CompressFormat.JPEG, 90, out)) throw new IOException("compress");
                Log.i(TAG, "photo annotée écrite (" + flat.getWidth() + "×" + flat.getHeight() + ", "
                        + target.length() + " octets)");
            } catch (IOException failed) {
                Log.w(TAG, "photo annotée impossible à écrire : " + failed);
                //noinspection ResultOfMethodCallIgnored
                target.delete();
                written = null;
            } finally {
                flat.recycle();
            }
            final File result = written;
            fonctionCallHandlerSecure.runOnUiThread(() -> {
                if (result != null) onResult.accept(result);
                else com.project_t48.t8.fonction.fonctionSnackBarService.make(context,
                        context.getString(R.string.format_annotate_unreadable),
                        com.google.android.material.snackbar.Snackbar.LENGTH_SHORT).show();
            });
        }, "t8AnnotateSave").start();
    }

    private static int px(@NonNull Context context, int dp) {
        return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp,
                context.getResources().getDisplayMetrics()));
    }
}
