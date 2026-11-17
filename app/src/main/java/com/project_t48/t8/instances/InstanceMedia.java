package com.project_t48.t8.instances;

import android.graphics.Bitmap;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.WorkerThread;

import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.Target;
import com.project_t48.t8.client.ClientVersion;
import com.project_t48.t8.fonction.ResourceAccess;
import com.project_t48.t8.fonction.fonctionCommonDownloadBitmap;
import com.project_t48.t8.model.modelMediaContentRead;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.records.resourceLocation;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The media of the messages of another instance in « Autres instances » (HiF APRES-TESTS.md §22, owner,
 * 2026-11-17): its images are read on THAT instance's resource server, with the account's session there — never
 * with the main server's token, which no other server must see. A video or a sound is named and played on a touch
 * ({@link InstancePlayer}, DISCUSSION.md phase 4); a location is named.
 *
 * <p>The cache of the images is keyed by their address, which holds the instance's own address: two instances giving
 * the same path to two files never mix them.
 */
public final class InstanceMedia {

    /** Where a file of another instance is read, with the headers of the account's session there. */
    public record Located(@NonNull String url, @NonNull Map<String, String> headers) {
    }

    /** The media of a message: the paths of its images, and what the view only names. */
    public record Split(@NonNull List<String> images, @NonNull List<modelMediaContentRead> others) {
        public boolean isEmpty() {
            return images.isEmpty() && others.isEmpty();
        }
    }

    private InstanceMedia() {
    }

    /** The media of {@code message}, as the main chat reads them ({@link modelMediaContentRead#of}). */
    @NonNull
    public static Split of(@Nullable modelMessageGroup message) {
        final List<String> images = new ArrayList<>();
        final List<modelMediaContentRead> others = new ArrayList<>();
        for (modelMediaContentRead read : modelMediaContentRead.of(message)) {
            if (read.getType() == modelMediaContentRead.TYPE_IMAGE) images.add(read.getUrl());
            else others.add(read);
        }
        return new Split(images, others);
    }

    /**
     * The addresses of {@code paths} on the instance {@code client} calls, with {@code token} (the account's session
     * there) for a user file; a path that names no file of that instance is left out.
     */
    @WorkerThread
    @NonNull
    static Map<String, Located> locate(@NonNull clientT7 client, @Nullable String token,
                                       @NonNull Collection<String> paths) {
        final Map<String, Located> located = new LinkedHashMap<>();
        for (String path : paths) {
            final resourceLocation location = client.resources().locate(path);
            if (location == null || location.url() == null) continue;
            located.put(path, new Located(location.url(), ClientVersion.with(ResourceAccess.headers(location, token))));
        }
        return located;
    }

    /** Shows the image; {@code failed} runs when it could not be read (the address is then asked again). */
    static void show(@NonNull ImageView view, @NonNull Located located, @NonNull Runnable failed) {
        new fonctionCommonDownloadBitmap(view.getContext().getApplicationContext())
                .glide(located.url(), located.headers())
                .listener(new RequestListener<Bitmap>() {
                    @Override
                    public boolean onLoadFailed(@Nullable GlideException e, @Nullable Object model,
                                                @NonNull Target<Bitmap> target, boolean isFirstResource) {
                        failed.run();
                        return false;
                    }

                    @Override
                    public boolean onResourceReady(@NonNull Bitmap resource, @NonNull Object model,
                                                   Target<Bitmap> target,
                                                   @NonNull com.bumptech.glide.load.DataSource dataSource,
                                                   boolean isFirstResource) {
                        return false;
                    }
                })
                .into(view);
    }
}
