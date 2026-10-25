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

    public fonctionCommonDownloadBitmap(@NotNull Context context, @NotNull String urlBase) {

        this.context = context;
        this.urlBase = urlBase;
    }

    @NonNull
    public RequestBuilder<Bitmap> setBackgroundGlide(@Nullable String... args) {
        String url = "https://" + urlRessourceDefault + "/media_image-404.png";
        if (args != null && args.length > 0 && args[0] != null && args[0].length() > 0) {
            // une copie locale : le tableau de l'appelant n'est plus modifié
            String first = args[0];

            if (first.startsWith("/RessourceDefaultT8/") || first.startsWith("RessourceDefaultT8/")) {

                if (first.startsWith("/RessourceDefaultT8/"))
                    first = first.replace("/RessourceDefaultT8/", "");
                if (first.startsWith("RessourceDefaultT8/"))
                    first = first.replace("RessourceDefaultT8/", "");
                url = "https://" + urlRessourceDefault;
            } else {
                url = urlBase + first;
            }
            if (args.length == 2) {
                if (!url.endsWith(args[1])) {
                    if (!url.endsWith("/")) {
                        url += "/";
                    }
                    url += args[1];
                }
            } else {
                final int index = first.lastIndexOf("/");
                final String fileName = first.substring(index + 1);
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
        final GlideUrl glideUrl = new StableUrl(url, headers.build());

        // Le résultat décodé reste sur le disque : chaque avatar et chaque arrière-plan de groupe était
        // retéléchargé à chaque démarrage, ce qui faisait l'essentiel du trafic de l'écran de départ.
        // Une photo remplacée change de chemin (webSocketHiF compare déjà ce chemin pour la reprendre),
        // donc l'ancienne ne reste pas affichée. L'image d'erreur se charge par son identifiant, à la
        // demande : décodée d'avance, elle occupait ≈ 4 Mo à chaque requête même réussie.
        final RequestOptions options = new RequestOptions()
                .diskCacheStrategy(DiskCacheStrategy.RESOURCE);
        return Glide
                .with(context)
                .asBitmap()
                .apply(options)
                .error(R.drawable.media_image_404)
                .load(glideUrl);

    }
}
