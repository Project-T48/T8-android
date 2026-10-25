package com.project_t48.t8.appelReseau;

import static com.project_t48.t8.model.modelCommonWs.getImageUser;
import static com.project_t48.t8.model.modelCommonWs.setImageUser;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.widget.ImageView;

import androidx.annotation.NonNull;

import com.bumptech.glide.load.HttpException;
import com.bumptech.glide.load.engine.GlideException;
import com.bumptech.glide.request.RequestListener;
import com.bumptech.glide.request.target.CustomTarget;
import com.bumptech.glide.request.target.Target;
import com.bumptech.glide.request.transition.Transition;
import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterGroupT8;
import com.project_t48.t8.adapter.adapterMessageGroup;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionCommonDownloadBitmap;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionRounted;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelUserWs;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.concurrent.ExecutorService;

public class callDownloadImageUserWs {

    @NonNull
    private final Context context;
    private final int witch;
    private final int height;
    private final boolean routed;
    @Nullable
    private final View view;
    @Nullable
    private com.project_t48.t8.adapter.adapterGroupT8 adapterGroupT8;
    @Nullable
    private com.project_t48.t8.adapter.adapterMessageGroup adapterMessageGroup;

    public callDownloadImageUserWs(@NotNull Context context,
                                   int witch,
                                   int height,
                                   boolean routed,
                                   @Nullable View view,
                                   @Nullable adapterMessageGroup adapterMessageGroup
    ) {

        this.context = context;
        this.witch = witch;
        this.height = height;
        this.routed = routed;
        this.view = view;
        this.adapterMessageGroup = adapterMessageGroup;
    }

    public callDownloadImageUserWs(@NotNull Context context,
                                   int witch,
                                   int height,
                                   boolean routed,
                                   @Nullable View view,
                                   @Nullable adapterGroupT8 adapterGroupT8
    ) {

        this.context = context;
        this.witch = witch;
        this.height = height;
        this.routed = routed;
        this.view = view;
        this.adapterGroupT8 = adapterGroupT8;
    }

    /**
     * Télécharge les avatars. L'appel se fait sur le fil d'affichage : {@code Glide.with(context)} lie
     * alors la requête à l'écran, qui l'annule en disparaissant, au lieu de la lier à l'application
     * comme sur un fil d'arrière-plan.
     */
    public void executeOrder(@NonNull ArrayList<modelUserWs> modelUserWsArrayList) {
        fonctionCallHandlerSecure.runOnUiThread(() -> load(modelUserWsArrayList));
    }

    /**
     * @deprecated l'exécuteur ne sert plus : il n'était jamais fermé, et la requête Glide, déjà
     * asynchrone, n'avait rien de lourd à lui confier. Utiliser {@link #executeOrder(ArrayList)}.
     */
    @Deprecated
    public void executeOrder(@NonNull ExecutorService executorService, @NonNull ArrayList<modelUserWs> modelUserWsArrayList) {
        executeOrder(modelUserWsArrayList);
    }

    private void load(@NonNull ArrayList<modelUserWs> modelUserWsArrayList) {
        fonctionCommonDownloadBitmap commonDownloadBitmap = new fonctionCommonDownloadBitmap(context, context.getResources().getString(R.string.url_first_contact));
        fonctionModificationInterface fonctionModificationInterface = new fonctionModificationInterface(context, null);
        for (int i = 0; i < modelUserWsArrayList.size(); i++) {
            int finalI = i;
            final Bitmap[] bitmap = {null};
            // vrai quand le serveur a répondu « introuvable » : seul cet échec est définitif
            final boolean[] permanent = {false};

            // la taille demandée : sans elle l'image se décodait en taille d'origine, une photo de 4 Mpx
            // occupant 16 Mo le temps de devenir un avatar de 50 dp
            final CustomTarget<Bitmap> target = new CustomTarget<Bitmap>(Math.max(1, witch), Math.max(1, height)) {

                @Override
                public void onResourceReady(@NonNull Bitmap resource, @androidx.annotation.Nullable Transition<? super Bitmap> transition) {
                    bitmap[0] = fonctionModificationInterface.getResizedBitmap(resource, witch, height);
                    displayImg(modelUserWsArrayList, finalI, bitmap, true);

                }

                @Override
                public void onLoadFailed(@androidx.annotation.Nullable Drawable errorDrawable) {
                    super.onLoadFailed(errorDrawable);
                    if (errorDrawable != null) {
                        bitmap[0] = fonctionModificationInterface.convertToBitmap(errorDrawable, witch, height);
                    }
                    // Une coupure passagère rangeait l'image « 404 » comme avatar de l'utilisateur pour
                    // toute la durée du processus : le cache n'étant plus vide, plus personne ne
                    // réessayait. L'image d'erreur n'est rangée que si le serveur a répondu « introuvable ».
                    displayImg(modelUserWsArrayList, finalI, bitmap, permanent[0]);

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

    private void displayImg(@NonNull ArrayList<modelUserWs> modelUserWsArrayList, int finalI,
                            @NonNull Bitmap[] bitmap, boolean cache) {
        if (bitmap[0] != null) {
            final String idUserOfBitmap = modelUserWsArrayList.get(finalI).getIdUser();
            // lue avant de ranger la nouvelle : après, la comparaison plus bas était toujours fausse
            final Bitmap previous = getImageUser(idUserOfBitmap);
            if (cache) setImageUser(idUserOfBitmap, bitmap[0]);

            if (view != null) {
                fonctionCallHandlerSecure.runOnUiThread(() -> {
                    if (routed && view instanceof ImageView) {
                        new fonctionRounted(bitmap[0], "#7CB342", context, (ImageView) view);
                    } else {
                        view.setBackground(new BitmapDrawable(context.getResources(), bitmap[0]));
                    }
                });
            }

            final String idUser = modelUserWsArrayList.get(finalI).getIdUser();
            // une image non rangée n'a rien à faire rafraîchir dans les listes : elles réessaieront
            if (!cache) return;

            if (adapterMessageGroup != null) {
                fonctionCallHandlerSecure.runOnUiThread(() -> {
                    for (int n = 0; n < adapterMessageGroup.getItemCount(); n++) {
                        // une ligne d'attente (null) ou un message d'un autre auteur n'est pas concerné ;
                        // la condition mélangeait && et || et déréférençait quand même la ligne nulle
                        final modelMessageGroup message = adapterMessageGroup.getItemNormal(n);
                        if (message == null || !idUser.equals(message.getIdUser())) continue;

                        if (!message.isDownload() || previous != bitmap[0]) {
                            adapterMessageGroup.notifyItemChanged(n);
                            message.setDownload(true);
                        }
                    }
                });
            } else if (adapterGroupT8 != null) {
                fonctionCallHandlerSecure.runOnUiThread(() -> {
                    for (int n = 0; n < adapterGroupT8.getItemCount(); n++) {
                        // la position de la liste des groupes, pas celle de l'utilisateur dans la liste
                        // des profils téléchargés : finalI désignait le mauvais élément
                        final modelGroup group = adapterGroupT8.getItemGroup(n);
                        if (group != null && idUser.equals(group.getIdUser())) {
                            adapterGroupT8.notifyItemChanged(n);
                        }
                    }
                });
            }

        }
    }
}
