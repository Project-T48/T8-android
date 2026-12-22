package com.project_t48.t8.media;

import android.content.Context;
import android.graphics.Bitmap;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.project_t48.t8.R;
import com.project_t48.t8.fonction.ResourceAccess;
import com.project_t48.t8.fonction.fonctionCommonDownloadBitmap;
import com.projectt48.T7.records.resourceLocation;

/**
 * Shows an image of HiF's resource server in an {@link ImageView}, and does not give up at the first failure.
 *
 * <p>What a plain Glide request does, and what this changes:
 * <ul>
 *   <li>any failure showed the "missing image" at once, and nothing asked again while the view stayed bound:
 *       a slow answer or a lost connection looked like a deleted file. Here a {@link MediaFailure#TRANSIENT}
 *       failure is retried by a {@link RetryLoop} (1 s, 2 s, 4 s) <em>without</em> showing the error image in
 *       between, and the error image is for a file that is really not there or cannot be shown;</li>
 *   <li>a request sent before the session token exists was refused and read as "missing": it now waits
 *       ({@link MediaAccess#waitsForSession}) instead of being sent;</li>
 *   <li>a refused session gets one more try, a second later.</li>
 * </ul>
 *
 * <p>One loop per view, kept in the view's tag: showing another image in the same view (a recycled row) or
 * {@link #clear clearing} it stops the previous loop, so that a late retry never paints over what the view shows
 * now. A retry that comes due while the view is off screen stops there; the list shows the media again when the
 * row comes back.
 */
public final class MediaImage {

    private MediaImage() {
    }

    /**
     * Shows the image a recorded path designates.
     *
     * @param path     the path as recorded on the server ({@code RessourceUser/...}); empty or {@code null}
     *                 gives the default "missing" image, which is public
     * @param widthPx  the size the image is decoded at
     * @param heightPx the size the image is decoded at
     */
    public static void show(@NonNull ImageView view, @Nullable String path, int widthPx, int heightPx) {
        stopLoop(view);

        final RetryLoop[] self = new RetryLoop[1];
        self[0] = new RetryLoop(RetryPolicy.STANDARD,
                (task, delay) -> view.postDelayed(task, delay),
                retriesDone -> attempt(view, path, widthPx, heightPx, retriesDone, self[0]),
                new RetryLoop.Listener() {
                    @Override
                    public void onRetry(@NonNull MediaFailure failure, int retriesDone, long delayMillis) {
                        MediaLog.retry("image", failure, retriesDone, delayMillis);
                    }

                    @Override
                    public void onGiveUp(@NonNull MediaFailure failure) {
                        MediaLog.giveUp("image", failure);
                        view.setImageResource(R.drawable.media_image_404);
                    }
                });
        view.setTag(R.id.media_image_loop, self[0]);
        self[0].start();
    }

    /**
     * Stops waiting for the image of this view and cancels its request: for a recycled row, a closed popup.
     */
    public static void clear(@NonNull ImageView view) {
        stopLoop(view);
        Glide.with(view.getContext().getApplicationContext()).clear(view);
    }

    /**
     * True if the last reading of this view was given up on after its attempts: the view shows the « introuvable »
     * image, and a touch may start the reading again with {@link #show}.
     */
    public static boolean gaveUp(@NonNull ImageView view) {
        final Object loop = view.getTag(R.id.media_image_loop);
        return loop instanceof RetryLoop && ((RetryLoop) loop).isGivenUp();
    }

    private static void stopLoop(@NonNull ImageView view) {
        final Object loop = view.getTag(R.id.media_image_loop);
        if (loop instanceof RetryLoop) ((RetryLoop) loop).cancel();
        view.setTag(R.id.media_image_loop, null);
    }

    private static void attempt(@NonNull ImageView view, @Nullable String path, int widthPx, int heightPx,
                                int retriesDone, @NonNull RetryLoop loop) {
        // a retry due while the view is away (the row scrolled off): the list will show it again, nothing to do
        if (retriesDone > 0 && !view.isAttachedToWindow()) {
            loop.cancel();
            return;
        }

        final Context context = view.getContext();
        final resourceLocation location = ResourceAccess.locate(context, path);
        if (MediaAccess.waitsForSession(context, location)) {
            // No token yet: not worth a request that is bound to be refused. No request replaces the view's
            // previous one here either, so one still under way for the row's former media would paint it
            // over this one: it is cancelled.
            if (retriesDone == 0) Glide.with(context.getApplicationContext()).clear(view);
            loop.failed(MediaFailure.TRANSIENT);
            return;
        }

        new fonctionCommonDownloadBitmap(context).setBackgroundGlide(path)
                .override(widthPx, heightPx)
                .listener(new RequestListener<Bitmap>() {
                    @Override
                    public boolean onLoadFailed(@Nullable GlideException e, @Nullable Object model,
                                                @NonNull Target<Bitmap> target, boolean isFirstResource) {
                        final long delay = loop.failed(MediaFailure.of(e));
                        // a retry is scheduled: handled here, so that the error image does not flash in between
                        return delay != RetryPolicy.GIVE_UP && !loop.isFinished();
                    }

                    @Override
                    public boolean onResourceReady(@NonNull Bitmap resource, @NonNull Object model,
                                                   Target<Bitmap> target, @NonNull com.bumptech.glide.load.DataSource dataSource,
                                                   boolean isFirstResource) {
                        loop.succeeded();
                        return false;
                    }
                })
                .into(view);
    }
}
