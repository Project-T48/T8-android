package com.project_t48.t8.fonction;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.adapter.adapterGroupT8;
import com.project_t48.t8.appelReseau.callDownloadImageUserWs;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.model.modelCommonWs;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelRequestGroup;
import com.projectt48.T6.model.modelUserWs;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

/**
 * Charge les profils d'une liste d'utilisateurs, les met en cache, puis rend la main à l'écran avec
 * ce qu'il attendait.
 *
 * <p>Ce que l'écran attend varie — un groupe et sa clé d'affichage, une liste de groupes, une liste
 * de demandes — mais l'appel réseau, lui, est le même. C'est pourquoi le contexte de retour est
 * porté par l'instance et rendu tel quel : cette classe ne l'interprète pas.
 *
 * <p>Elle remplace {@code javaCallSelectUserWs}, dont seul le transport a changé.
 */
public final class fonctionLoadUsers {

    private final Context context;
    private final listener finishedListener;
    private final ArrayList<String> idUsers;

    @Nullable
    private final String idGroup;
    @Nullable
    private final enumRefKeyCommon keyCommon;
    @Nullable
    private final ArrayList<modelGroup> groups;
    @Nullable
    private final ArrayList<modelRequestGroup> requestGroupUsers;

    /**
     * Pour un groupe désigné par son identifiant.
     */
    public fonctionLoadUsers(Context context, listener finishedListener,
                             ArrayList<String> idUsers, @Nullable String idGroup) {
        this(context, finishedListener, idUsers, idGroup, null, null, null);
    }

    /**
     * Pour une liste de groupes rangée sous une clé d'affichage.
     */
    public fonctionLoadUsers(Context context, listener finishedListener, ArrayList<String> idUsers,
                             @Nullable enumRefKeyCommon keyCommon,
                             @Nullable ArrayList<modelGroup> groups) {
        this(context, finishedListener, idUsers, null, keyCommon, groups, null);
    }

    /**
     * Pour une liste de demandes d'adhésion.
     */
    public fonctionLoadUsers(Context context, listener finishedListener, ArrayList<String> idUsers,
                             @Nullable ArrayList<modelRequestGroup> requestGroupUsers) {
        this(context, finishedListener, idUsers, null, null, null, requestGroupUsers);
    }

    private fonctionLoadUsers(Context context, listener finishedListener, ArrayList<String> idUsers,
                              @Nullable String idGroup, @Nullable enumRefKeyCommon keyCommon,
                              @Nullable ArrayList<modelGroup> groups,
                              @Nullable ArrayList<modelRequestGroup> requestGroupUsers) {
        this.context = context;
        this.finishedListener = finishedListener;
        this.idUsers = idUsers;
        this.idGroup = idGroup;
        this.keyCommon = keyCommon;
        this.groups = groups;
        this.requestGroupUsers = requestGroupUsers;
    }

    /**
     * Ce que l'écran fait une fois les profils connus.
     */
    public interface listener {

        void FinishedUserForGroup(@Nullable String idGroup, @Nullable enumRefKeyCommon keyCommon,
                                  @Nullable ArrayList<modelGroup> groups);

        void FinishedUserForRequestGroup(@Nullable ArrayList<modelRequestGroup> requestGroupUsers);
    }

    /**
     * Lance le chargement. Rend la main immédiatement.
     */
    public void send() {
        t8Call.run(() -> t8Client.get(context).users().profiles(idUsers),
                new t8Call.onResult<List<modelUserWs>>() {

                    @Override
                    public void onSuccess(List<modelUserWs> profiles) {
                        cache(profiles);
                        finish();
                    }

                    @Override
                    public void onFailure(@Nullable String raison) {
                        // l'écran attend son retour même sans profil : sans quoi il resterait
                        // indéfiniment sur son indicateur de chargement
                        finish();
                    }
                });
    }

    private void cache(@NonNull List<modelUserWs> profiles) {
        final ArrayList<modelUserWs> loaded = new ArrayList<>(profiles);
        for (modelUserWs profile : loaded) {
            modelCommonWs.addUserService(profile.getIdUser(), profile);
        }
        if (loaded.isEmpty()) return;

        new callDownloadImageUserWs(context,
                fonctionModificationInterface.convertDpToPx(context, 50),
                fonctionModificationInterface.convertDpToPx(context, 50), true, null,
                (adapterGroupT8) null)
                .executeOrder(Executors.newSingleThreadExecutor(), loaded);
    }

    private void finish() {
        if (requestGroupUsers != null) finishedListener.FinishedUserForRequestGroup(requestGroupUsers);
        else finishedListener.FinishedUserForGroup(idGroup, keyCommon, groups);
    }
}
