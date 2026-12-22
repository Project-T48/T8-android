package com.project_t48.t8.appelReseau;

import android.content.Context;
import android.graphics.Bitmap;

import androidx.annotation.NonNull;

import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.media.MediaBitmap;
import com.project_t48.t8.media.MediaFailure;
import com.project_t48.t8.session.AvatarCache;
import com.projectt48.T6.model.modelUserWs;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;

/**
 * Downloads avatars to file them in the avatar cache of the chat session, with no view to fill.
 *
 * <p>This is what remains of the old avatar downloader once the screens moved to {@code UserAvatarLoader}: that one
 * fills a view and files the photo itself, so this class only serves to warm the cache when profiles arrive (the
 * server's answer, the stream). It no longer has a view to paint, nor a list to refresh.
 *
 * <p>Each photo goes through {@link MediaBitmap}: a photo that the network or the session did not give is requested
 * again (1, 2 then 4 s) before being declared missing.
 */
public class callDownloadImageUserWs {

    @NonNull
    private final Context context;
    @NonNull
    private final AvatarCache avatars;
    private final int witch;
    private final int height;

    public callDownloadImageUserWs(@NotNull Context context, @NonNull AvatarCache avatars, int witch, int height) {
        this.context = context;
        this.avatars = avatars;
        this.witch = witch;
        this.height = height;
    }

    /**
     * Downloads the avatars. The call is made on the display thread: {@code Glide.with(context)} then ties the
     * request to the screen, which cancels it when it disappears, instead of tying it to the application as on a
     * background thread.
     */
    public void executeOrder(@NonNull ArrayList<modelUserWs> modelUserWsArrayList) {
        fonctionCallHandlerSecure.runOnUiThread(() -> load(modelUserWsArrayList));
    }

    private void load(@NonNull ArrayList<modelUserWs> modelUserWsArrayList) {
        final fonctionModificationInterface fonctionModificationInterface = new fonctionModificationInterface(context, null);
        for (int i = 0; i < modelUserWsArrayList.size(); i++) {
            final String idUser = modelUserWsArrayList.get(i).getIdUser();

            // the requested size: without it the image was decoded at its original size, a 4 Mpx photo taking 16 MB
            // for the time it took to become a 50 dp avatar
            MediaBitmap.load(context, modelUserWsArrayList.get(i).getPhotoUser(), Math.max(1, witch), Math.max(1, height),
                    () -> true,
                    new MediaBitmap.Callback() {
                        @Override
                        public void onReady(@NonNull Bitmap bitmap) {
                            store(idUser, fonctionModificationInterface.getResizedBitmap(bitmap, witch, height));
                        }

                        @Override
                        public void onFailed(@NonNull MediaFailure failure) {
                            // A passing outage filed the « 404 » image as the user's avatar for the whole life of the
                            // process: the cache no longer being empty, no one tried again. The error image is only
                            // filed if the server answered « not found ».
                            if (failure == MediaFailure.NOT_FOUND) {
                                store(idUser, MediaBitmap.missing(context, witch, height));
                            }
                        }
                    });
        }
    }

    private void store(String idUser, @androidx.annotation.Nullable Bitmap bitmap) {
        if (idUser != null && bitmap != null) avatars.put(idUser, bitmap);
    }
}
