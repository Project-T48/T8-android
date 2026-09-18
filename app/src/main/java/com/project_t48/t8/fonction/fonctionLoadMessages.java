package com.project_t48.t8.fonction;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.projectt48.T6.model.modelMessageGroup;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * Charge les messages d'un ou plusieurs groupes, rangés par groupe.
 *
 * <p>Remplace {@code javaCallSelectInfoMessageGroup}. Quatre de ses cinq paramètres — l'utilisateur
 * demandeur et les trois bornes de pagination — étaient envoyés au serveur, qui ne les lisait pas :
 * {@code selectMessageMultipleGroup} ne consulte que la liste des groupes. Ils ont donc disparu de
 * la signature plutôt que d'y rester en promettant une pagination qui n'existe pas.
 */
public final class fonctionLoadMessages {

    private final Context context;
    private final List<String> idGroups;
    private final listener finishedListener;

    @Nullable
    private final errorListener errorListener;

    public fonctionLoadMessages(Context context, List<String> idGroups, listener finishedListener,
                                @Nullable errorListener errorListener) {
        this.context = context;
        this.idGroups = idGroups;
        this.finishedListener = finishedListener;
        this.errorListener = errorListener;
    }

    /**
     * Ce que l'écran fait des messages reçus.
     */
    public interface listener {
        void FinishedSelectMessage(@NonNull HashMap<String, ArrayList<modelMessageGroup>> messagesByGroup);
    }

    /**
     * Ce que l'écran fait d'un échec.
     */
    public interface errorListener {
        void show(@Nullable String reason);
    }

    /**
     * Lance le chargement. Rend la main immédiatement.
     */
    public void send() {
        t8Call.run(() -> t8Client.get(context).messages().ofGroups(idGroups),
                new t8Call.onResult<List<modelMessageGroup>>() {

                    @Override
                    public void onSuccess(List<modelMessageGroup> messages) {
                        finishedListener.FinishedSelectMessage(byGroup(messages));
                    }

                    @Override
                    public void onFailure(@Nullable String raison) {
                        if (errorListener != null) errorListener.show(raison);
                    }
                });
    }

    /**
     * Range les messages par groupe, chaque groupe demandé recevant une entrée même vide — l'écran
     * lit ces entrées sans les tester.
     */
    @NonNull
    private HashMap<String, ArrayList<modelMessageGroup>> byGroup(@NonNull List<modelMessageGroup> messages) {
        final HashMap<String, ArrayList<modelMessageGroup>> byGroup = new HashMap<>();
        for (String idGroup : idGroups) byGroup.put(idGroup, new ArrayList<>());

        for (modelMessageGroup message : messages) {
            byGroup.computeIfAbsent(message.getIdGroup(), key -> new ArrayList<>()).add(message);
        }
        return byGroup;
    }
}
