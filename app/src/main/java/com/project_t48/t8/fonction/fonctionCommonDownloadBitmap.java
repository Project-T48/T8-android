package com.project_t48.t8.fonction;

import android.content.Context;
import android.graphics.Bitmap;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.bumptech.glide.RequestBuilder;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.model.GlideUrl;
import com.bumptech.glide.load.model.Headers;
import com.bumptech.glide.load.model.LazyHeaders;
import com.bumptech.glide.load.model.stream.HttpGlideUrlLoader;
import com.bumptech.glide.request.RequestOptions;
import com.project_t48.t8.R;
import com.project_t48.t8.media.MediaAccess;
import com.projectt48.T7.records.resourceLocation;

import org.jetbrains.annotations.NotNull;

import java.util.Map;

/**
 * Loads an image of HiF's resource server with Glide: a user file (profile photo, group background,
 * message media) or a default image.
 *
 * <p>The address and the headers come from {@link ResourceAccess}, which builds them on the HiF base
 * chosen in the settings: a user file ({@code RessourceUser/...}) is read with the session token, a
 * default image ({@code RessourceDefaultT8/...}, and the "missing" image shown for an empty path) is
 * public and is read without it.
 */
public class fonctionCommonDownloadBitmap {

    @NonNull
    private final Context context;

    /**
     * Une adresse d'image que Glide compare sans ses en-têtes. L'égalité de {@link GlideUrl} comprend
     * les en-têtes, donc le jeton de session : après une reconnexion, toutes les images déjà en
     * mémoire devenaient des échecs de cache et se retéléchargeaient.
     */
    private static final class StableUrl extends GlideUrl {
        StableUrl(@NonNull String url, @NonNull Headers headers) {
            super(url, headers);
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof StableUrl && getCacheKey().equals(((StableUrl) other).getCacheKey());
        }

        @Override
        public int hashCode() {
            return getCacheKey().hashCode();
        }
    }

    public fonctionCommonDownloadBitmap(@NotNull Context context) {
        this.context = context;
    }

    /**
     * The request for the image a recorded path designates.
     *
     * @param path the path as recorded ({@code RessourceUser/<idUser>/...}) or a default image
     *             ({@code /RessourceDefaultT8/<name>}); empty or {@code null} gives the "missing" image
     */
    @NonNull
    public RequestBuilder<Bitmap> setBackgroundGlide(@Nullable String path) {
        final resourceLocation location = ResourceAccess.locate(context, path);
        // the token goes with a user file only; a default image is public
        return glide(location.url(), ResourceAccess.headersFor(context, location));
    }

    /**
     * The one Glide request for a file of a HiF resource server, this one or another instance's
     * ({@code instances.InstanceMedia}): the address and the headers that go with it.
     */
    @NonNull
    public RequestBuilder<Bitmap> glide(@NonNull String url, @NonNull Map<String, String> headerMap) {
        final LazyHeaders.Builder headers = new LazyHeaders.Builder();
        for (Map.Entry<String, String> header : headerMap.entrySet()) {
            headers.addHeader(header.getKey(), header.getValue());
        }
        final GlideUrl glideUrl = new StableUrl(url, headers.build());

        // The decoded result stays on disk: every avatar and every group background used to be downloaded
        // again at each start, which was most of the traffic of the start screen. The cache key is the
        // address, so a picture replaced at the SAME path would keep showing the old one: the application
        // relies on the path changing when a picture does (webSocketHiF compares the recorded paths). HiF
        // overwrites a file uploaded under the same name, and nothing uploads a replacement today (the
        // photo and the background are uploaded once, at sign-up and at group creation); a feature that
        // does must give the new file a new name. The error image is loaded by its id, on demand: decoded
        // in advance it took about 4 MB per request even when the request succeeded.
        // Glide waits 2.5 s for the server by default, which a first byte from the object store behind the
        // proxy on a mobile network often exceeds: the slow answer was shown as a missing image.
        // MediaImage retries what still times out. Since beta102 Glide reads through T7's lent client, which takes
        // its delays from T8GlideModule: the option below is kept for a Glide without that module.
        final RequestOptions options = new RequestOptions()
                .diskCacheStrategy(DiskCacheStrategy.RESOURCE)
                .set(HttpGlideUrlLoader.TIMEOUT, MediaAccess.IMAGE_TIMEOUT_MS);
        return Glide
                .with(context)
                .asBitmap()
                .apply(options)
                .error(R.drawable.media_image_404)
                .load(glideUrl);

    }
}
