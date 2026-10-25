package com.project_t48.t8.appelReseau;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.ImageView;

import androidx.annotation.NonNull;

import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.transition.Transition;
import com.project_t48.t8.R;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionCommonDownloadBitmap;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionRounted;

import org.jetbrains.annotations.NotNull;

import java.util.concurrent.ExecutorService;

public class callDownloadImageUrl {

    @NonNull
    private final Context context;
    @NotNull
    private final String urlRelative;
    private final int witch;
    private final int height;
    private final boolean routed;
    @NotNull
    private final View view;

    public callDownloadImageUrl(@NotNull Context context, @NotNull String urlRelative, int witch, int height, boolean routed, @NotNull View view) {

        this.context = context;
        this.urlRelative = urlRelative;
        this.witch = witch;
        this.height = height;
        this.routed = routed;
        this.view = view;
    }

    /**
     * Télécharge l'image. L'appel se fait sur le fil d'affichage : la requête Glide est liée à l'écran
     * et annulée avec lui, au lieu d'être liée à l'application comme sur un fil d'arrière-plan.
     */
    public void executeOrder() {
        fonctionCallHandlerSecure.runOnUiThread(this::load);
    }

    /**
     * @deprecated l'exécuteur ne sert plus : il n'était jamais fermé, et la requête Glide, déjà
     * asynchrone, n'avait rien de lourd à lui confier. Utiliser {@link #executeOrder()}.
     */
    @Deprecated
    public void executeOrder(@NonNull ExecutorService executorService) {
        executeOrder();
    }

    private void load() {
        fonctionCommonDownloadBitmap commonDownloadBitmap = new fonctionCommonDownloadBitmap(context, context.getResources().getString(R.string.url_first_contact));
        fonctionModificationInterface fonctionModificationInterface = new fonctionModificationInterface(context, null);
        final Bitmap[] bitmap = {null};

        commonDownloadBitmap.setBackgroundGlide(urlRelative).into(new CustomTarget<Bitmap>(Math.max(1, witch), Math.max(1, height)) {

            @Override
            public void onResourceReady(@NonNull Bitmap resource, @androidx.annotation.Nullable Transition<? super Bitmap> transition) {

                bitmap[0] = fonctionModificationInterface.getResizedBitmap(resource, witch, height);
                show(bitmap[0]);
            }

            @Override
            public void onLoadFailed(@androidx.annotation.Nullable Drawable errorDrawable) {
                super.onLoadFailed(errorDrawable);

                if (errorDrawable != null) {
                    bitmap[0] = fonctionModificationInterface.convertToBitmap(errorDrawable, witch, height);
                    show(bitmap[0]);
                }
            }

            @Override
            public void onLoadCleared(@androidx.annotation.Nullable Drawable placeholder) {

            }

        });
    }

    private void show(@androidx.annotation.Nullable Bitmap bitmap) {
        if (bitmap == null) return;

        fonctionCallHandlerSecure.runOnUiThread(() -> {
            if (routed && view instanceof ImageView) {
                new fonctionRounted(bitmap, "#7CB342", context, (ImageView) view);
            } else {
                view.setBackground(new BitmapDrawable(context.getResources(), bitmap));
            }
        });
    }
}
