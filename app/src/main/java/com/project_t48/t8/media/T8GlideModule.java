package com.project_t48.t8.media;

import android.content.Context;

import androidx.annotation.NonNull;

import com.bumptech.glide.Glide;
import com.bumptech.glide.Registry;
import com.bumptech.glide.annotation.Excludes;
import com.bumptech.glide.annotation.GlideModule;
import com.bumptech.glide.integration.okhttp3.OkHttpLibraryGlideModule;
import com.bumptech.glide.integration.okhttp3.OkHttpUrlLoader;
import com.bumptech.glide.load.model.GlideUrl;
import com.bumptech.glide.module.AppGlideModule;
import com.project_t48.t8.client.t8Client;

import java.io.InputStream;
import java.util.concurrent.TimeUnit;

/**
 * Glide reads the images through the OkHttp client T7 lends (HiF T8-VERS-T7.md, decision M6): one pool of
 * connections for the calls, the stream, the map, the images and the videos. The headers of an image (the session
 * token of a user file, {@code ResourceAccess}) travel with its {@link GlideUrl}, as before.
 *
 * <p>The library's own module is excluded: it would build a second client of its own.
 */
@GlideModule
@Excludes(OkHttpLibraryGlideModule.class)
public final class T8GlideModule extends AppGlideModule {

    @Override
    public void registerComponents(@NonNull Context context, @NonNull Glide glide, @NonNull Registry registry) {
        // the delay Glide had for an image (20 s for the connection and for the reading), on the shared pool
        registry.replace(GlideUrl.class, InputStream.class, new OkHttpUrlLoader.Factory(t8Client.network().client()
                .newBuilder()
                .connectTimeout(MediaAccess.IMAGE_TIMEOUT_MS, TimeUnit.MILLISECONDS)
                .readTimeout(MediaAccess.IMAGE_TIMEOUT_MS, TimeUnit.MILLISECONDS)
                .build()));
    }

    /** No module declared in a manifest: every module is known at build time. */
    @Override
    public boolean isManifestParsingEnabled() {
        return false;
    }
}
