package com.project_t48.t8.fonction;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.Glide;
import com.bumptech.glide.RequestBuilder;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.bumptech.glide.load.model.GlideUrl;
import com.bumptech.glide.load.model.LazyHeaders;
import com.bumptech.glide.request.RequestOptions;
import com.project_t48.t8.R;
import com.project_t48.t8.client.sessionStorageAndroid;

import org.jetbrains.annotations.NotNull;

public class fonctionCommonDownloadBitmap {

    static final String urlRessourceDefault = "ressource-default-t8.project-t48.com";

    @NonNull
    private final Context context;
    @NonNull
    private final String urlBase;
    private String fileName;

    public fonctionCommonDownloadBitmap(@NotNull Context context, @NotNull String urlBase) {

        this.context = context;
        this.urlBase = urlBase;
    }

    @NonNull
    public RequestBuilder<Bitmap> setBackgroundGlide(@Nullable String... args) {
        String url = "https://" + urlRessourceDefault + "/media_image-404.png";
        if (args != null && args.length > 0 && args[0].length() > 0) {

            if (args[0].startsWith("/RessourceDefaultT8/") || args[0].startsWith("RessourceDefaultT8/")) {

                if (args[0].startsWith("/RessourceDefaultT8/"))
                    args[0] = args[0].replace("/RessourceDefaultT8/", "");
                if (args[0].startsWith("RessourceDefaultT8/"))
                    args[0] = args[0].replace("RessourceDefaultT8/", "");
                url = "https://" + urlRessourceDefault;
            } else {
                String subDossierT8 = args[0];
                url = urlBase + subDossierT8;
            }
            if (args.length == 2) {
                if (!url.endsWith(args[1])) {
                    if (!url.endsWith("/")) {
                        url += "/";
                    }
                    url += args[1];
                }
            } else {
                int index = args[0].lastIndexOf("/");
                fileName = args[0].substring(index + 1);
                if (!url.endsWith(fileName)) {
                    url += "/" + fileName;
                }
            }
        }
        // le serveur de ressources exige le jeton de session sur chaque appel ; les images par défaut,
        // publiques et hébergées ailleurs, ne le reçoivent pas
        final LazyHeaders.Builder headers = new LazyHeaders.Builder();
        if (!url.startsWith("https://" + urlRessourceDefault)) {
            final String token = new sessionStorageAndroid(context).sessionToken();
            if (token != null && !token.isBlank()) headers.addHeader("token", token);
        }
        GlideUrl glideUrl = new GlideUrl(url, headers.build());

        RequestOptions options = new RequestOptions()
                .diskCacheStrategy(DiskCacheStrategy.NONE);
        Drawable drawable = context.getResources().getDrawable(R.drawable.media_image_404, null);
        return Glide
                .with(context)
                .asBitmap()
                .apply(options)
                .error(drawable)
                .load(glideUrl);

    }
}
