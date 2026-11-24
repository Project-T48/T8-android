package com.project_t48.t8.fonction;

import android.content.Context;
import android.text.TextUtils;

import androidx.annotation.Nullable;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.model.modelGroup;
import com.project_t48.t8.webSocket.webSocketHiF;

/**
 * La création d'un groupe : vérifier que le nom est libre, l'enregistrer, puis y inscrire son
 * créateur.
 *
 * <p>Trois appels en chaîne, chacun dépendant du précédent. Ils s'enchaînaient auparavant par
 * imbrication de callbacks ; ils s'enchaînent maintenant par retours successifs, chacun sur son
 * thread de fond.
 *
 * <p>The background picked by the creator is uploaded to HiF's resource server by the screen
 * ({@code NewGroupFragment}) before this call, and the group carries its address. A group without a
 * picked background gets {@link #DEFAULT_BACKGROUND}.
 */
public final class fonctionCreateGroup {

    /**
     * The background of a group that has none: a default image that HiF itself serves, without a token,
     * at {@code <HiF base>/RessourceDefaultT8/default_group_img.jpg} (the application builds that address
     * from the recorded path, see {@code ResourceAccess}).
     */
    private static final String DEFAULT_BACKGROUND = "/RessourceDefaultT8/default_group_img.jpg";

    private final Context context;
    private final modelGroup group;

    @Nullable
    private final fonctionDisposeProgressButton disposeProgressButton;
    @Nullable
    private final errorListener errorListener;

    /** The creator ticked « Indiquer la ville de création du groupe » (HiF CARTE.md §3.2). */
    private final boolean shareCity;

    /** What the screen does once the group is created (the « Serveurs » screen's host closes). */
    @Nullable
    private Runnable whenCreated;

    public fonctionCreateGroup(Context context, modelGroup group,
                               @Nullable fonctionDisposeProgressButton disposeProgressButton,
                               @Nullable errorListener errorListener) {
        this(context, group, disposeProgressButton, errorListener, false);
    }

    public fonctionCreateGroup(Context context, modelGroup group,
                               @Nullable fonctionDisposeProgressButton disposeProgressButton,
                               @Nullable errorListener errorListener, boolean shareCity) {
        this.context = context;
        this.group = group;
        this.disposeProgressButton = disposeProgressButton;
        this.errorListener = errorListener;
        this.shareCity = shareCity;
    }

    /**
     * Ce que l'écran veut savoir d'un échec.
     */
    public interface errorListener {
        void show(String message);
    }

    /** Runs {@code then} on the main thread once the group is created. */
    public fonctionCreateGroup whenCreated(@Nullable Runnable then) {
        this.whenCreated = then;
        return this;
    }

    /**
     * Lance la création. Rend la main immédiatement.
     */
    public void send() {
        t8Call.run(() -> t8Client.get(context).groups().nameTaken(group.getName()),
                new t8Call.onResult<Boolean>() {

                    @Override
                    public void onSuccess(Boolean taken) {
                        if (Boolean.TRUE.equals(taken)) {
                            fonctionSnackBarService.make(context,
                                    context.getString(R.string.error_group_exist),
                                    Snackbar.LENGTH_LONG).show();
                            dispose();
                            return;
                        }
                        create();
                    }

                    @Override
                    public void onFailure(@Nullable String raison) {
                        fail(raison);
                    }
                });
    }

    private void create() {
        final String tags = TextUtils.join(",", group.getTags());
        // the background picked by the creator, uploaded to the resource server; without a choice, the default one
        final String background = group.getBackground() != null && !group.getBackground().isEmpty()
                ? group.getBackground() : DEFAULT_BACKGROUND;
        t8Call.run(() -> t8Client.get(context).groups().create(group.getIdGroup(), group.getIdUser(),
                        group.getName(), group.getDescriptif(), group.getTypeGroup(),
                        background, tags, group.getDate(), group.getForbiddenContent(), shareCity),
                new t8Call.onResult<String>() {

                    @Override
                    public void onSuccess(String code) {
                        // defect D11 (tests of 2026-11-24): the group is kept on the device and shown in « Suivi »
                        webSocketHiF.groupCreated(group);
                        webSocketHiF.sendMsgInsertGroup(group);

                        // le créateur suit son propre groupe : sans cela il ne le verrait pas dans
                        // sa liste au prochain démarrage
                        new fonctionActionGroupSuivi(context, fonctionUserPreferences.getIdUserCurrent(),
                                group.getDate(), group, enumRefActionGroupSuivi.suivi,
                                null, null, 0, null).send();
                        dispose();
                        if (whenCreated != null) whenCreated.run();
                    }

                    @Override
                    public void onFailure(@Nullable String raison) {
                        // le nom (ou l'identifiant) a été pris entre la vérification et la création : HiF le
                        // dit désormais au lieu de répondre « créé » sans rien créer
                        if (NAME_TAKEN.equals(raison)) {
                            fonctionSnackBarService.make(context, context.getString(R.string.error_group_exist),
                                    Snackbar.LENGTH_LONG).show();
                            dispose();
                            return;
                        }
                        fail(raison);
                    }
                });
    }

    /** Le motif de HiF {@code insertGroup} pour un nom ou un identifiant de groupe déjà pris. */
    static final String NAME_TAKEN = "exist";

    private void fail(@Nullable String raison) {
        if (errorListener != null) {
            errorListener.show(context.getString(R.string.error_text_url_server));
        }
        dispose();
    }

    private void dispose() {
        if (disposeProgressButton != null) disposeProgressButton.Dispose();
    }
}
