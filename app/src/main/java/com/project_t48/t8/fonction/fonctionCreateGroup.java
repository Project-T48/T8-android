package com.project_t48.t8.fonction;

import com.projectt48.T7.temple.GroupActions;
import com.projectt48.T7.records.result;
import android.content.Context;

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
 * picked background gets T7's {@link GroupActions#DEFAULT_BACKGROUND}.
 */
public final class fonctionCreateGroup {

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
     * Lance la création. Rend la main immédiatement. Le nom libre puis l'enregistrement sont ceux de T7
     * ({@link GroupActions#create}, phase 6 de HiF T8-VERS-T7.md) ; le créateur suit ensuite son groupe par l'action,
     * avec ses suites.
     */
    public void send() {
        t8Call.run(() -> result.success(GroupActions.create(t8Client.get(context), group, group.getIdUser(), shareCity,
                        false)),
                new t8Call.onResult<GroupActions.Creation>() {

                    @Override
                    public void onSuccess(GroupActions.Creation creation) {
                        // le nom (ou l'identifiant) est pris, peut-être entre la vérification et la création
                        if (GroupActions.NAME_TAKEN.equals(creation.refusal())) {
                            fonctionSnackBarService.make(context,
                                    context.getString(R.string.error_group_exist),
                                    Snackbar.LENGTH_LONG).show();
                            dispose();
                            return;
                        }
                        if (!creation.created()) {
                            fail(creation.refusal());
                            return;
                        }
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
                        fail(raison);
                    }
                });
    }

    private void fail(@Nullable String raison) {
        if (errorListener != null) {
            // HiF Aegis (DEFENSE.md): too many groups created in a short time
            if (com.projectt48.T7.records.serverResponse.REASON_BUSY.equals(raison)) {
                errorListener.show(context.getString(R.string.group_create_busy));
            } else {
                errorListener.show(context.getString(R.string.error_text_url_server));
            }
        }
        dispose();
    }

    private void dispose() {
        if (disposeProgressButton != null) disposeProgressButton.Dispose();
    }
}
