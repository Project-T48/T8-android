package com.project_t48.t8.appelReseau;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.util.Log;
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

    public void executeOrder(@NonNull ExecutorService executorService) {

        fonctionCommonDownloadBitmap commonDownloadBitmap = new fonctionCommonDownloadBitmap(context, context.getResources().getString(R.string.url_first_contact));
        fonctionModificationInterface fonctionModificationInterface = new fonctionModificationInterface(context, null);
        executorService.execute(() -> {
            final Bitmap[] bitmap = {null};

            commonDownloadBitmap.setBackgroundGlide(urlRelative).into(new CustomTarget<Bitmap>() {

                @Override
                public void onResourceReady(@NonNull Bitmap resource, @androidx.annotation.Nullable Transition<? super Bitmap> transition) {

                    bitmap[0] = fonctionModificationInterface.getResizedBitmap(resource, witch, height);
                    if (bitmap[0] != null) {
                        fonctionCallHandlerSecure.runOnUiThread(() -> {
                            if (routed && view instanceof ImageView) {
                                new fonctionRounted(bitmap[0], "#7CB342", context, (ImageView) view);
                            } else {
                                view.setBackground(new BitmapDrawable(context.getResources(), bitmap[0]));

                            }

                        });
                    }
                }

                @Override
                public void onLoadFailed(@androidx.annotation.Nullable Drawable errorDrawable) {
                    super.onLoadFailed(errorDrawable);

                    if (errorDrawable != null) {
                        bitmap[0] = fonctionModificationInterface.convertToBitmap(errorDrawable, witch, height);
                        if (bitmap[0] != null) {
                            fonctionCallHandlerSecure.runOnUiThread(() -> {
                                if (routed && view instanceof ImageView) {
                                    new fonctionRounted(bitmap[0], "#7CB342", context, (ImageView) view);
                                } else {
                                    view.setBackground(new BitmapDrawable(context.getResources(), bitmap[0]));

                                }

                            });
                        }
                    }
                    Log.e("6ee", "error: " + bitmap[0]);

                }

                @Override
                public void onLoadCleared(@androidx.annotation.Nullable Drawable placeholder) {

                }

            });

        });
    }
}

