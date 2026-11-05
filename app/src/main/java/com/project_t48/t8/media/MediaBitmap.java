package com.project_t48.t8.media;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.target.Target;
import com.bumptech.glide.request.transition.Transition;
import com.project_t48.t8.R;
import com.project_t48.t8.fonction.ResourceAccess;
import com.project_t48.t8.fonction.fonctionCommonDownloadBitmap;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.projectt48.T7.records.resourceLocation;

import java.util.function.BooleanSupplier;

/**
 * Reads an image of HiF's resource server as a {@link Bitmap} for code that keeps it (the avatar cache, the
 * background of a group) rather than puts it straight in a view: the counterpart of {@link MediaImage}, with
 * the same tries ({@link RetryLoop}, {@link RetryPolicy}) and the same wait for the session.
 *
 * <p>The caller says whether it still wants the result ({@code stillWanted}: the row was not recycled for
 * another user, the screen is not gone): a retry that comes due after that is dropped, nothing is asked for. It
 * gets exactly one answer, {@link Callback#onReady} or {@link Callback#onFailed} after the last try, and none
 * at all when the request is abandoned.
 */
public final class MediaBitmap {

    /** What the caller gets. Both are called on the main thread. */
    public interface Callback {
        void onReady(@NonNull Bitmap bitmap);

        /**
         * No more tries. {@link MediaFailure#NOT_FOUND} is the only final answer about the <em>file</em>: the
         * others say the server could not be reached or the session was refused, which says nothing about the
         * picture, so a caller must not remember them as "this user has no photo".
         */
        void onFailed(@NonNull MediaFailure failure);
    }

    private MediaBitmap() {
    }

    /**
     * Starts reading the image a recorded path designates.
     *
     * @param widthPx     the size the image is decoded at
     * @param heightPx    the size the image is decoded at
     * @param stillWanted asked before every try: false abandons the read
     */
    public static void load(@NonNull Context context, @Nullable String path, int widthPx, int heightPx,
                            @NonNull BooleanSupplier stillWanted, @NonNull Callback callback) {
        final Handler main = new Handler(Looper.getMainLooper());
        final RetryLoop[] self = new RetryLoop[1];
        self[0] = new RetryLoop(RetryPolicy.STANDARD,
                (task, delay) -> main.postDelayed(task, delay),
                retriesDone -> attempt(context, path, widthPx, heightPx, stillWanted, callback, self[0]),
                new RetryLoop.Listener() {
                    @Override
                    public void onRetry(@NonNull MediaFailure failure, int retriesDone, long delayMillis) {
                        MediaLog.retry("avatar/fond", failure, retriesDone, delayMillis);
                    }

                    @Override
                    public void onGiveUp(@NonNull MediaFailure failure) {
                        MediaLog.giveUp("avatar/fond", failure);
                        callback.onFailed(failure);
                    }
                });
        self[0].start();
    }

    /**
     * The "missing" picture as a bitmap of the size asked, for a caller that shows it when the file is not
     * there.
     */
    @Nullable
    public static Bitmap missing(@NonNull Context context, int widthPx, int heightPx) {
        final Drawable image = ContextCompat.getDrawable(context, R.drawable.media_image_404);
        if (image == null) return null;
        return new fonctionModificationInterface(context, null).convertToBitmap(image, widthPx, heightPx);
    }

    private static void attempt(@NonNull Context context, @Nullable String path, int widthPx, int heightPx,
                                @NonNull BooleanSupplier stillWanted, @NonNull Callback callback,
                                @NonNull RetryLoop loop) {
        if (!stillWanted.getAsBoolean()) {
            loop.cancel();
            return;
        }

        final resourceLocation location = ResourceAccess.locate(context, path);
        if (MediaAccess.waitsForSession(context, location)) {
            // no token yet: not worth a request that is bound to be refused
            loop.failed(MediaFailure.TRANSIENT);
            return;
        }

        final RequestListener<Bitmap> failures = new RequestListener<Bitmap>() {
            @Override
            public boolean onLoadFailed(@Nullable GlideException e, @Nullable Object model,
                                        @NonNull Target<Bitmap> target, boolean isFirstResource) {
                // the loop decides (retry or give up); the target hears nothing of it
                loop.failed(MediaFailure.of(e));
                return true;
            }

            @Override
            public boolean onResourceReady(@NonNull Bitmap resource, @NonNull Object model, Target<Bitmap> target,
                                           @NonNull DataSource dataSource, boolean isFirstResource) {
                return false;
            }
        };

        try {
            new fonctionCommonDownloadBitmap(context).setBackgroundGlide(path)
                    .listener(failures)
                    .into(new CustomTarget<Bitmap>(Math.max(1, widthPx), Math.max(1, heightPx)) {
                        @Override
                        public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
                            if (loop.isFinished()) return;
                            loop.succeeded();
                            callback.onReady(resource);
                        }

                        @Override
                        public void onLoadCleared(@Nullable Drawable placeholder) {
                        }
                    });
        } catch (IllegalArgumentException destroyed) {
            // Glide refuses a request for a destroyed activity: nobody is waiting any more
            loop.cancel();
        }
    }
}
