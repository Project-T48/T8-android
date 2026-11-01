package com.project_t48.t8.appelReseau;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;

import androidx.annotation.NonNull;

import com.bumptech.glide.load.HttpException;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.target.Target;
import com.bumptech.glide.request.transition.Transition;
import com.project_t48.t8.R;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionCommonDownloadBitmap;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.session.AvatarCache;
import com.projectt48.T6.model.modelUserWs;

import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;

/**
 * Télécharge des avatars pour les ranger dans le cache d'avatars de la session de chat, sans vue à
 * remplir.
 *
 * <p>C'est ce qui reste de l'ancien téléchargeur d'avatars une fois les écrans passés à
 * {@code UserAvatarLoader} : celui-ci remplit une vue et range lui-même la photo, de sorte que cette
 * classe ne sert plus qu'à préchauffer le cache à l'arrivée des profils (la réponse du serveur, le
 * flux). Elle n'a plus de vue à peindre, ni de liste à rafraîchir.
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
     * Télécharge les avatars. L'appel se fait sur le fil d'affichage : {@code Glide.with(context)} lie
     * alors la requête à l'écran, qui l'annule en disparaissant, au lieu de la lier à l'application
     * comme sur un fil d'arrière-plan.
     */
    public void executeOrder(@NonNull ArrayList<modelUserWs> modelUserWsArrayList) {
        fonctionCallHandlerSecure.runOnUiThread(() -> load(modelUserWsArrayList));
    }

    private void load(@NonNull ArrayList<modelUserWs> modelUserWsArrayList) {
        fonctionCommonDownloadBitmap commonDownloadBitmap = new fonctionCommonDownloadBitmap(context, context.getResources().getString(R.string.url_first_contact));
        fonctionModificationInterface fonctionModificationInterface = new fonctionModificationInterface(context, null);
        for (int i = 0; i < modelUserWsArrayList.size(); i++) {
            final String idUser = modelUserWsArrayList.get(i).getIdUser();
            // vrai quand le serveur a répondu « introuvable » : seul cet échec est définitif
            final boolean[] permanent = {false};

            // la taille demandée : sans elle l'image se décodait en taille d'origine, une photo de 4 Mpx
            // occupant 16 Mo le temps de devenir un avatar de 50 dp
            final CustomTarget<Bitmap> target = new CustomTarget<Bitmap>(Math.max(1, witch), Math.max(1, height)) {

                @Override
                public void onResourceReady(@NonNull Bitmap resource, @androidx.annotation.Nullable Transition<? super Bitmap> transition) {
                    store(idUser, fonctionModificationInterface.getResizedBitmap(resource, witch, height));
                }

                @Override
                public void onLoadFailed(@androidx.annotation.Nullable Drawable errorDrawable) {
                    super.onLoadFailed(errorDrawable);
                    // Une coupure passagère rangeait l'image « 404 » comme avatar de l'utilisateur pour
                    // toute la durée du processus : le cache n'étant plus vide, plus personne ne
                    // réessayait. L'image d'erreur n'est rangée que si le serveur a répondu « introuvable ».
                    if (errorDrawable != null && permanent[0]) {
                        store(idUser, fonctionModificationInterface.convertToBitmap(errorDrawable, witch, height));
                    }
                }

                @Override
                public void onLoadCleared(@androidx.annotation.Nullable Drawable placeholder) {

                }

            };

            commonDownloadBitmap.setBackgroundGlide(modelUserWsArrayList.get(i).getPhotoUser())
                    .listener(new RequestListener<Bitmap>() {
                        @Override
                        public boolean onLoadFailed(@androidx.annotation.Nullable GlideException e, Object model,
                                                    @NonNull Target<Bitmap> target, boolean isFirstResource) {
                            // appelé avant le rappel de la cible
                            permanent[0] = isNotFound(e);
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
                    .into(target);
        }
    }

    private static boolean isNotFound(@androidx.annotation.Nullable GlideException e) {
        if (e == null) return false;
        for (Throwable cause : e.getRootCauses()) {
            if (cause instanceof HttpException http && (http.getStatusCode() == 404 || http.getStatusCode() == 410)) {
                return true;
            }
        }
        return false;
    }

    private void store(String idUser, @androidx.annotation.Nullable Bitmap bitmap) {
        if (idUser != null && bitmap != null) avatars.put(idUser, bitmap);
    }
}
