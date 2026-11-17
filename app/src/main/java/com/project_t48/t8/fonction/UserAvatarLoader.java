package com.project_t48.t8.fonction;

import android.content.Context;
import android.graphics.Bitmap;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.media.MediaBitmap;
import com.project_t48.t8.media.MediaFailure;
import com.project_t48.t8.session.AvatarCache;
import com.projectt48.T6.model.modelUserWs;

import java.lang.ref.WeakReference;

/**
 * Montre la photo d'un utilisateur dans une vue, en rond, avec le cache d'avatars de l'application.
 *
 * <h2>Pourquoi</h2>
 * Le même bloc de trois temps était copié une quinzaine de fois (AD-17, §10.1 H1 du rapport) :
 * lire l'avatar en cache ({@code getImageUser}), l'arrondir ({@code fonctionRounted}) avec une
 * couleur de bordure codée en dur, sinon lancer le téléchargement ({@code callDownloadImageUserWs})
 * en passant l'adaptateur pour qu'il rafraîchisse ses lignes. Ces copies avaient deux défauts que
 * celle-ci corrige :
 * <ul>
 *   <li>une vue sans profil ou sans photo gardait l'image de la ligne qu'elle montrait avant
 *       (AD-163, FR-11) : ici elle est vidée dès l'appel ;</li>
 *   <li>un téléchargement qui se terminait après le recyclage de la vue l'écrasait avec la photo
 *       d'un autre utilisateur : ici la vue porte l'identifiant qu'elle doit montrer
 *       ({@code R.id.avatar_user_id}) et refuse un résultat qui n'est plus le sien.</li>
 * </ul>
 *
 * <h2>La bordure</h2>
 * Un seul vert pour tous les avatars : {@code R.color.color_Green_Avatar}. L'application en avait
 * trois (ce vert en dur dans huit adaptateurs, {@code color_Light_Green} dans les lignes de message,
 * {@code color_Cyan_Light} sur le profil) sans qu'aucun écran n'ait besoin d'une teinte propre : un
 * avatar est un avatar. À la lecture de {@link fonctionRounted}, la couleur reçue ne se voit pas :
 * le {@code Paint} y garde le {@code BitmapShader} de la photo, qui l'emporte sur sa couleur, et la
 * photo est redessinée par-dessus. Le choix est donc surtout une affaire de cohérence (à confirmer
 * sur appareil) ; le fixer ici évite qu'il redevienne une affaire de site.
 *
 * <h2>Utilisation</h2>
 * <pre>{@code UserAvatarLoader.load(session.avatars(), image, session.users().peek(idUser), 50);}</pre>
 * À appeler depuis le fil d'affichage (c'est le cas d'une liaison) : la requête Glide est alors liée
 * à l'écran, qui l'annule en disparaissant. Aucun adaptateur n'est à passer : chaque vue qui attend
 * une photo fait sa propre demande, et Glide fusionne les demandes identiques, donc deux lignes du
 * même auteur ne téléchargent qu'une fois.
 *
 * <h2>Ce qui est conservé de l'ancien code</h2>
 * <ul>
 *   <li>l'image demandée est bornée à la taille de l'avatar ({@code override}) : une photo de
 *       4 Mpx n'occupe pas 16 Mo pour devenir un rond de 50 dp ;</li>
 *   <li>l'avatar téléchargé est rangé dans l'{@link AvatarCache} que l'appelant donne (celui de la
 *       session de chat) ;</li>
 *   <li>l'image d'erreur n'est rangée au cache que si le serveur répond « introuvable » (404 ou 410).
 *       Une coupure passagère l'y rangeait pour toute la durée du processus, et plus personne
 *       n'essayait de nouveau.</li>
 *   <li>une photo que le réseau ou la session n'ont pas donnée est redemandée (1, 2 puis 4 s,
 *       {@link MediaBitmap}) avant d'être déclarée absente ; la demande s'arrête si la vue a été
 *       recyclée pour un autre utilisateur.</li>
 * </ul>
 *
 * <p>Hors de cette classe : la mise à jour des autres lignes d'un adaptateur à l'arrivée d'une
 * photo n'est plus faite (voir ci-dessus), et le mode « fond de vue » ({@code routed == false} de
 * {@code callDownloadImageUserWs}) n'est pas repris : aucun site n'en a besoin.
 */
public final class UserAvatarLoader {

    private UserAvatarLoader() {
    }

    /**
     * Montre l'avatar de l'utilisateur dans la vue.
     *
     * <p>Sans utilisateur (profil pas encore connu) la vue est vidée. Avec un utilisateur dont la
     * photo n'est pas en cache, elle est vidée aussi, le temps du téléchargement.
     *
     * @param avatars le cache où lire l'avatar, et où ranger celui qui sera téléchargé
     * @param target  la vue à remplir
     * @param user    le profil, ou {@code null} s'il n'est pas encore connu
     * @param sizeDp  le côté de l'avatar en dp : borne la taille de décodage
     */
    public static void load(@NonNull AvatarCache avatars, @NonNull ImageView target,
                            @Nullable modelUserWs user, int sizeDp) {
        load(target.getContext(), avatars, target, user, sizeDp);
    }

    /**
     * The same, the photo read through {@code context}: the context of a favourite's row reads it on that instance,
     * with the account's session there (HiF DISCUSSION.md phase 3), in a list shared with the main server's rows.
     */
    public static void load(@NonNull Context context, @NonNull AvatarCache avatars, @NonNull ImageView target,
                            @Nullable modelUserWs user, int sizeDp) {
        final String idUser = user == null ? null : user.getIdUser();
        // posé avant tout : même s'il n'y a rien à montrer, un résultat en retard ne doit pas s'afficher
        target.setTag(R.id.avatar_user_id, idUser);
        if (idUser == null) {
            target.setImageDrawable(null);
            return;
        }

        final Bitmap known = avatars.get(idUser);
        if (known != null) {
            show(target, known);
            return;
        }

        // la ligne recyclée ne doit pas garder l'avatar de la précédente pendant le téléchargement
        target.setImageDrawable(null);
        final int px = Math.max(1, fonctionModificationInterface.convertDpToPx(context, sizeDp));
        final Download download = new Download(avatars, target, idUser, px);
        // MediaBitmap redemande une photo que le réseau ou la session n'ont pas donnée (1, 2, 4 s), et
        // abandonne si la vue a été recyclée pour un autre utilisateur entre-temps
        MediaBitmap.load(context, user.getPhotoUser(), px, px,
                () -> isStillWanted(download.view.get(), idUser), download);
    }

    /**
     * Vide la vue et lui retire l'utilisateur qu'elle attendait : un téléchargement en cours ne s'y
     * posera plus. Pour la vue d'un avatar qu'une ligne recyclée ne montre pas (masquée).
     */
    public static void clear(@NonNull ImageView target) {
        target.setTag(R.id.avatar_user_id, null);
        target.setImageDrawable(null);
    }

    /**
     * Pose l'avatar arrondi dans la vue.
     */
    private static void show(@NonNull ImageView target, @NonNull Bitmap avatar) {
        new fonctionRounted(avatar, R.color.color_Green_Avatar, target.getContext(), target);
    }

    /**
     * Vrai si la vue doit toujours montrer cet utilisateur : elle n'a pas été recyclée pour un autre.
     */
    private static boolean isStillWanted(@Nullable ImageView target, @NonNull String idUser) {
        return target != null && idUser.equals(target.getTag(R.id.avatar_user_id));
    }

    /**
     * Une demande en cours. La vue n'est tenue que faiblement : la demande peut durer plus que
     * l'écran, et ne doit pas le retenir.
     */
    private static final class Download implements MediaBitmap.Callback {

        private final AvatarCache avatars;
        final WeakReference<ImageView> view;
        private final Context appContext;
        private final String idUser;
        private final int px;

        Download(@NonNull AvatarCache avatars, @NonNull ImageView view, @NonNull String idUser, int px) {
            this.avatars = avatars;
            this.view = new WeakReference<>(view);
            this.appContext = view.getContext().getApplicationContext();
            this.idUser = idUser;
            this.px = px;
        }

        @Override
        public void onReady(@NonNull Bitmap resource) {
            final Bitmap avatar = new fonctionModificationInterface(appContext, null).getResizedBitmap(resource, px, px);
            if (avatar == null) return;
            avatars.put(idUser, avatar);
            display(avatar);
        }

        @Override
        public void onFailed(@NonNull MediaFailure failure) {
            final Bitmap fallback = MediaBitmap.missing(appContext, px, px);
            if (fallback == null) return;
            // l'image d'erreur n'est rangée que si le serveur a dit « introuvable » : un réseau qui manque
            // ou une session refusée ne disent rien de la photo, et la ranger fermait la porte à une reprise
            if (failure == MediaFailure.NOT_FOUND) avatars.put(idUser, fallback);
            display(fallback);
        }

        private void display(@NonNull Bitmap avatar) {
            final ImageView target = view.get();
            if (isStillWanted(target, idUser)) show(target, avatar);
        }
    }
}
