package com.project_t48.t8.fonction;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.Drawable;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.bumptech.glide.load.DataSource;
import com.bumptech.glide.load.HttpException;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.target.Target;
import com.bumptech.glide.request.transition.Transition;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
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
        final Context context = target.getContext();
        final int px = Math.max(1, fonctionModificationInterface.convertDpToPx(context, sizeDp));
        final Download download = new Download(avatars, target, idUser, px);
        new fonctionCommonDownloadBitmap(context, context.getString(R.string.url_first_contact))
                .setBackgroundGlide(user.getPhotoUser())
                .listener(download.notFoundDetector())
                .into(download);
    }

    /**
     * Montre l'avatar avec le cache de la session de chat du processus.
     *
     * @deprecated passer le cache que l'on a reçu : {@link #load(AvatarCache, ImageView, modelUserWs, int)}
     */
    @Deprecated
    public static void load(@NonNull ImageView target, @Nullable modelUserWs user, int sizeDp) {
        load(T8Context.session().avatars(), target, user, sizeDp);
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
     * Vrai si le serveur a répondu « introuvable » : le seul échec qui est définitif.
     */
    private static boolean isNotFound(@Nullable GlideException e) {
        if (e == null) return false;
        for (Throwable cause : e.getRootCauses()) {
            if (cause instanceof HttpException http
                    && (http.getStatusCode() == 404 || http.getStatusCode() == 410)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Une demande en cours. La vue n'est tenue que faiblement : la demande peut durer plus que
     * l'écran, et ne doit pas le retenir.
     */
    private static final class Download extends CustomTarget<Bitmap> {

        private final AvatarCache avatars;
        private final WeakReference<ImageView> view;
        private final Context appContext;
        private final String idUser;
        private final int px;
        // vrai quand le serveur a répondu « introuvable » ; renseigné par le détecteur avant le rappel d'échec
        private boolean notFound;

        Download(@NonNull AvatarCache avatars, @NonNull ImageView view, @NonNull String idUser, int px) {
            super(px, px);
            this.avatars = avatars;
            this.view = new WeakReference<>(view);
            this.appContext = view.getContext().getApplicationContext();
            this.idUser = idUser;
            this.px = px;
        }

        @NonNull
        RequestListener<Bitmap> notFoundDetector() {
            return new RequestListener<Bitmap>() {
                @Override
                public boolean onLoadFailed(@Nullable GlideException e, @Nullable Object model,
                                            @NonNull Target<Bitmap> target, boolean isFirstResource) {
                    notFound = isNotFound(e);
                    return false;
                }

                @Override
                public boolean onResourceReady(@NonNull Bitmap resource, @NonNull Object model,
                                               Target<Bitmap> target, @NonNull DataSource dataSource,
                                               boolean isFirstResource) {
                    return false;
                }
            };
        }

        @Override
        public void onResourceReady(@NonNull Bitmap resource, @Nullable Transition<? super Bitmap> transition) {
            final Bitmap avatar = new fonctionModificationInterface(appContext, null).getResizedBitmap(resource, px, px);
            if (avatar == null) return;
            avatars.put(idUser, avatar);
            display(avatar);
        }

        @Override
        public void onLoadFailed(@Nullable Drawable errorDrawable) {
            super.onLoadFailed(errorDrawable);
            if (errorDrawable == null) return;
            final Bitmap fallback = new fonctionModificationInterface(appContext, null)
                    .convertToBitmap(errorDrawable, px, px);
            // l'image d'erreur n'est rangée que si le serveur a dit « introuvable »
            if (notFound) avatars.put(idUser, fallback);
            display(fallback);
        }

        @Override
        public void onLoadCleared(@Nullable Drawable placeholder) {
        }

        private void display(@NonNull Bitmap avatar) {
            final ImageView target = view.get();
            if (isStillWanted(target, idUser)) show(target, avatar);
        }
    }
}
