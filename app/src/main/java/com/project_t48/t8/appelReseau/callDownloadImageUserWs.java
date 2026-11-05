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
 * Télécharge des avatars pour les ranger dans le cache d'avatars de la session de chat, sans vue à
 * remplir.
 *
 * <p>C'est ce qui reste de l'ancien téléchargeur d'avatars une fois les écrans passés à
 * {@code UserAvatarLoader} : celui-ci remplit une vue et range lui-même la photo, de sorte que cette
 * classe ne sert plus qu'à préchauffer le cache à l'arrivée des profils (la réponse du serveur, le
 * flux). Elle n'a plus de vue à peindre, ni de liste à rafraîchir.
 *
 * <p>Chaque photo passe par {@link MediaBitmap} : une photo que le réseau ou la session n'ont pas donnée est
 * redemandée (1, 2 puis 4 s) avant d'être déclarée absente.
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
        final fonctionModificationInterface fonctionModificationInterface = new fonctionModificationInterface(context, null);
        for (int i = 0; i < modelUserWsArrayList.size(); i++) {
            final String idUser = modelUserWsArrayList.get(i).getIdUser();

            // la taille demandée : sans elle l'image se décodait en taille d'origine, une photo de 4 Mpx
            // occupant 16 Mo le temps de devenir un avatar de 50 dp
            MediaBitmap.load(context, modelUserWsArrayList.get(i).getPhotoUser(), Math.max(1, witch), Math.max(1, height),
                    () -> true,
                    new MediaBitmap.Callback() {
                        @Override
                        public void onReady(@NonNull Bitmap bitmap) {
                            store(idUser, fonctionModificationInterface.getResizedBitmap(bitmap, witch, height));
                        }

                        @Override
                        public void onFailed(@NonNull MediaFailure failure) {
                            // Une coupure passagère rangeait l'image « 404 » comme avatar de l'utilisateur pour
                            // toute la durée du processus : le cache n'étant plus vide, plus personne ne
                            // réessayait. L'image d'erreur n'est rangée que si le serveur a répondu « introuvable ».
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
