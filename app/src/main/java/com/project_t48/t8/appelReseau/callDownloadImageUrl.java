package com.project_t48.t8.appelReseau;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.media.MediaBitmap;
import com.project_t48.t8.media.MediaFailure;

import org.jetbrains.annotations.NotNull;


/**
 * Pose une image du serveur de ressources en fond d'une vue (le fond d'un groupe). {@link MediaBitmap} la
 * redemande si le réseau ou la session ne l'ont pas donnée ; seule l'absence du fichier, ou un échec
 * qui ne passera pas, montre l'image « introuvable ».
 */
public class callDownloadImageUrl {

    @NonNull
    private final Context context;
    @NotNull
    private final String urlRelative;
    private final int witch;
    private final int height;
    @NotNull
    private final View view;

    public callDownloadImageUrl(@NotNull Context context, @NotNull String urlRelative, int witch, int height, @NotNull View view) {

        this.context = context;
        this.urlRelative = urlRelative;
        this.witch = witch;
        this.height = height;
        this.view = view;
    }

    /**
     * Télécharge l'image. L'appel se fait sur le fil d'affichage : la requête Glide est liée à l'écran
     * et annulée avec lui, au lieu d'être liée à l'application comme sur un fil d'arrière-plan.
     */
    public void executeOrder() {
        fonctionCallHandlerSecure.runOnUiThread(this::load);
    }

    private void load() {
        final fonctionModificationInterface fonctionModificationInterface = new fonctionModificationInterface(context, null);

        MediaBitmap.load(context, urlRelative, Math.max(1, witch), Math.max(1, height), () -> true,
                new MediaBitmap.Callback() {
                    @Override
                    public void onReady(@NonNull Bitmap bitmap) {
                        show(fonctionModificationInterface.getResizedBitmap(bitmap, witch, height));
                    }

                    @Override
                    public void onFailed(@NonNull MediaFailure failure) {
                        show(MediaBitmap.missing(context, witch, height));
                    }
                });
    }

    private void show(@Nullable Bitmap bitmap) {
        if (bitmap == null) return;

        fonctionCallHandlerSecure.runOnUiThread(() -> view.setBackground(new BitmapDrawable(context.getResources(), bitmap)));
    }
}
