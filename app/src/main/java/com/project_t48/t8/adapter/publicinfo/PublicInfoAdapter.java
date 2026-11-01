package com.project_t48.t8.adapter.publicinfo;

import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.model.modelPublicInfo;
import com.project_t48.t8.session.ChatSession;

import java.util.List;

/**
 * Les pages de la fiche publique, dans le ViewPager2 du dialogue : l'utilisateur, le groupe, ses membres et
 * un message, selon ce que le dialogue a reçu. Chaque page est un holder ({@link PublicInfoHolder}) ; cet
 * adaptateur ne fait que choisir lequel, d'après le type de la fiche.
 */
public class PublicInfoAdapter extends RecyclerView.Adapter<PublicInfoHolder> {

    @NonNull
    private final List<modelPublicInfo> infos;
    /**
     * L'écouteur des actions sur le message, ou {@code null} quand la fiche ne vient pas d'un chat. Il était
     * statique : le dernier dialogue ouvert le remplaçait, et il survivait à la fermeture du dialogue en
     * retenant le chat.
     */
    @Nullable
    private final fonctionT8Dialog.ListenerActionButtonChat listener;
    /**
     * La session de chat, donnée à chaque page : profils, expulsions, groupes connectés, avatars.
     */
    @NonNull
    private final ChatSession session;

    public PublicInfoAdapter(@NonNull List<modelPublicInfo> infos,
                             @Nullable fonctionT8Dialog.ListenerActionButtonChat listener,
                             @NonNull ChatSession session) {
        this.infos = infos;
        this.listener = listener;
        this.session = session;
    }

    @Override
    public int getItemViewType(int position) {
        return infos.get(position).getType();
    }

    @NonNull
    @Override
    public PublicInfoHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        switch (viewType) {
            case modelPublicInfo.User:
                return PublicInfoUserHolder.create(parent, session);
            case modelPublicInfo.Group:
                return PublicInfoGroupHolder.create(parent, session);
            case modelPublicInfo.UserGroup:
                return PublicInfoUserInGroupHolder.create(parent, session);
            case modelPublicInfo.Message:
                return PublicInfoMessageHolder.create(parent, listener, session);
            default:
                // un onCreateViewHolder ne rend jamais null : RecyclerView lève sinon une erreur sans cause
                throw new IllegalArgumentException("viewType " + viewType);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull PublicInfoHolder holder, int position) {
        holder.bind(infos.get(position));
    }

    @Override
    public int getItemCount() {
        return infos.size();
    }
}
