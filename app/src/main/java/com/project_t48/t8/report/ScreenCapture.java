package com.project_t48.t8.report;

import android.app.Activity;
import android.graphics.Bitmap;
import android.view.PixelCopy;
import android.view.View;

import androidx.annotation.MainThread;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.T8Context;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;

/**
 * A picture of the screen the person is looking at, taken from the activity's window (what is drawn by T8 only: a
 * screen marked secure comes out black, which is what it is for).
 */
final class ScreenCapture {

    /** Called on the main thread with the PNG file, or {@code null} when nothing could be taken. */
    interface Done {
        void captured(@Nullable File png);
    }

    private ScreenCapture() {
    }

    @MainThread
    static void of(@NonNull Activity activity, @NonNull File target, @NonNull Done done) {
        final View root = activity.getWindow().getDecorView();
        final int width = root.getWidth();
        final int height = root.getHeight();
        if (width <= 0 || height <= 0) {
            done.captured(null);
            return;
        }
        final Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
        try {
            PixelCopy.request(activity.getWindow(), bitmap, result -> {
                if (result != PixelCopy.SUCCESS) {
                    bitmap.recycle();
                    done.captured(null);
                    return;
                }
                // the PNG is written off the main thread: a full screen takes a few hundred milliseconds
                new Thread(() -> {
                    final File written = write(bitmap, target);
                    T8Context.getHandler().post(() -> done.captured(written));
                }, "t8-report-capture").start();
            }, T8Context.getHandler());
        } catch (IllegalArgumentException noSurface) {
            // the window has no surface yet (or any more)
            bitmap.recycle();
            done.captured(null);
        }
    }

    @Nullable
    private static File write(@NonNull Bitmap bitmap, @NonNull File target) {
        try (OutputStream out = new FileOutputStream(target)) {
            return bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) ? target : null;
        } catch (IOException unwritable) {
            return null;
        } finally {
            bitmap.recycle();
        }
    }
}
