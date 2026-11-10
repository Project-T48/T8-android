package com.project_t48.t8.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.fonction.UserAvatarLoader;
import com.project_t48.t8.fonction.Views;
import com.project_t48.t8.model.modelNotificationWs;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelUserWs;


import java.util.ArrayList;
import java.util.List;

public class adapterNotificationWs extends RecyclerView.Adapter<adapterNotificationWs.notificationWs> {
    /**
     * The Info t 8 s.
     */
    private final List<modelNotificationWs> notificationWs = new ArrayList<>();
    /**
     * Le côté, en dp, demandé pour l'avatar de l'auteur (la vue en fait 48).
     */
    private static final int AVATAR_DP = 50;
    /**
     * The Activity context.
     */
    private final Context context;
    /**
     * La session de chat : les profils des auteurs et le cache de leurs avatars.
     */
    private final ChatSession session;

    public adapterNotificationWs(Context context, @NonNull ChatSession session) {
        this.context = context;
        this.session = session;
    }

    /**
     * Gets item.
     *
     * @param position the position
     * @return the item
     */
    @Nullable
    public modelNotificationWs getItem(int position) {
        List list = this.notificationWs;
        if (list.size() > 0) {
            return (modelNotificationWs) list.get(position);
        }
        return null;
    }

    /**
     * On create view holder info t 8.
     *
     * @param parent   the parent
     * @param viewType the view type
     * @return the info t 8
     */
    @NonNull
    @Override
    public notificationWs onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        final View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_notification_ws, parent, false);
        return new notificationWs(view);
    }

    /**
     * On bind view holder.
     *
     * @param holder   the holder
     * @param position the position
     */
    public void onBindViewHolder(@NonNull final notificationWs holder, int position) {
        modelNotificationWs item;

        if (getItem(position) != null) {
            item = getItem(position);
            holder.textViewNotificationWs.setText(item.getNotificationText());

            // une ligne recyclée a pu masquer l'image ou le bouton : les deux sont décidés à chaque liaison
            holder.imageNotificationWs.setOnClickListener(null);
            // la photo de l'auteur n'est montrée que déjà connue : sans elle la notification garde sa
            // propre image (la liste ne la télécharge pas, elle ne l'a jamais fait)
            final modelUserWs known = session.users().peek(item.getIdUser());
            if (known != null && session.avatars().get(item.getIdUser()) != null) {
                Views.setVisible(holder.imageNotificationWs, true);
                UserAvatarLoader.load(session.avatars(), holder.imageNotificationWs, known, AVATAR_DP);
                // le visiteur est l'utilisateur courant, la cible l'auteur de la notification ; sans l'un des
                // deux profils la fiche ne s'ouvre pas
                holder.imageNotificationWs.setOnClickListener(v -> {
                    final modelUserWs me = session.users().peek(fonctionUserPreferences.getIdUserCurrent());
                    final modelUserWs author = session.users().await(item.getIdUser());
                    if (me == null || author == null) return;
                    new fonctionT8Dialog(context).dialogInfoPublic(v.getRootView(), me, author, null, null, null);
                });

            } else if (item.getImageNotification() != null) {
                Views.setVisible(holder.imageNotificationWs, true);
                // l'image de la notification remplace un avatar que la ligne a pu montrer avant
                UserAvatarLoader.clear(holder.imageNotificationWs);
                holder.imageNotificationWs.setImageBitmap(item.getImageNotification());
            } else {
                Views.setVisible(holder.imageNotificationWs, false);
            }
            final boolean hasButton = item.getListenerButton() != null && item.getTextButton() != null;
            Views.setVisible(holder.buttonNotificationWs, hasButton);
            if (hasButton) {
                holder.buttonNotificationWs.setText(item.getTextButton());
                holder.buttonNotificationWs.setOnClickListener(item.getListenerButton());
            }
        }
    }

    /**
     * Add.
     *
     * @param message the message
     */
    public void add(modelNotificationWs message) {
        // une seule ligne arrive, en bas : les autres ne sont pas redessinées
        add(java.util.Collections.singletonList(message));
    }

    /**
     * Add.
     *
     * @param messages the messages
     */
    public void add(@NonNull List<modelNotificationWs> messages) {
        final ListChanges.Range added = ListChanges.append(notificationWs, messages);
        if (added != null) notifyItemRangeInserted(added.position(), added.count());
        // la liste grandissait toute la vie de la bulle, image de chaque notification comprise : les plus
        // anciennes laissent la place au-delà de MAX_NOTIFICATIONS
        final int extra = notificationWs.size() - MAX_NOTIFICATIONS;
        if (extra > 0) {
            notificationWs.subList(0, extra).clear();
            notifyItemRangeRemoved(0, extra);
        }
    }

    /**
     * Le nombre de notifications gardées dans la bulle.
     */
    static final int MAX_NOTIFICATIONS = 100;

    /**
     * Remove.
     *
     * @param message the message
     */
    void remove(@NonNull List<modelNotificationWs> message) {
        // toutes les occurrences, comme List.removeAll ; seules les plages retirées sont annoncées
        ListChanges.announceRemoved(this, ListChanges.removeWhere(notificationWs, message::contains));
    }

    /**
     * Remove.
     *
     * @param message the message
     */
    public void remove(modelNotificationWs message) {
        // la première occurrence, comme List.remove ; une notification absente ne dit rien
        final ListChanges.Range removed = ListChanges.removeFirst(notificationWs, message);
        if (removed != null) notifyItemRemoved(removed.position());
    }

    /**
     * Gets item id.
     *
     * @param position the position
     * @return the item id
     */
    public long getItemId(int position) {
        return position;
    }

    /**
     * Gets item count.
     *
     * @return the item count
     */
    @Override
    public int getItemCount() {
        if (notificationWs != null && notificationWs.size() > 0) {
            return notificationWs.size();
        } else {
            return 0;
        }
    }

    /**
     * The type Info t 8.
     */
    static class notificationWs extends RecyclerView.ViewHolder {

        private final TextView textViewNotificationWs;
        private final Button buttonNotificationWs;
        private final ImageView imageNotificationWs;

        notificationWs(@NonNull View itemView) {
            super(itemView);
            textViewNotificationWs = itemView.findViewById(R.id.info_notification_ws);
            buttonNotificationWs = itemView.findViewById(R.id.button_notification_ws);
            imageNotificationWs = itemView.findViewById(R.id.image_notification_ws);
        }
    }

}

