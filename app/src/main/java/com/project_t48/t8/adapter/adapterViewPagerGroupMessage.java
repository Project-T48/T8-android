package com.project_t48.t8.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.fonction.UserAvatarLoader;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelUserWs;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The type Adapter view pager group message.
 */
public class adapterViewPagerGroupMessage extends RecyclerView.Adapter<adapterViewPagerGroupMessage.item> {

/**
 * The Group suivis.
 */
    /**
     * The Context.
     */
    private final Context context;
    /**
     * La session de chat : les groupes connectés, les profils et les avatars.
     */
    private final ChatSession session;
    /**
     * Le côté, en dp, demandé pour l'avatar (la vue de la bulle en fait 40) : celui qu'on demandait déjà.
     */
    private static final int AVATAR_DP = 28;
    /**
     * The Listener service message group.
     */
    private final clickListenerServiceMessageGroup listenerServiceMessageGroup;
    /**
     * The Img last user message.
     */
    protected volatile ImageView imgLastUserMessage;
    /**
     * Les groupes affichés, dans leur ordre d'arrivée. La table des groupes connectés n'a pas d'ordre
     * et chaque lecture en fabrique une copie : le nombre de lignes et leur contenu viennent donc de
     * cette liste, qui ne change que sur le fil d'affichage (la copie sur écriture permet aux
     * services de la lire depuis un autre fil).
     */
    @NonNull
    private final List<modelGroup> items = new CopyOnWriteArrayList<>();
    /** The group the chat shows, whose pill is the chosen one (UI v2 part 5); {@code null} before the first. */
    @Nullable
    private volatile String shownGroup;

    /**
     * Instantiates a new Adapter view pager group message.
     *
     * @param context                     the context
     * @param session                     la session de chat
     * @param listenerServiceMessageGroup the listener service message group
     * @param imgLastUserMessage          the img last user message
     */
    public adapterViewPagerGroupMessage(Context context, @NonNull ChatSession session,
                                        clickListenerServiceMessageGroup listenerServiceMessageGroup,
                                        ImageView imgLastUserMessage) {
        this(context, session, listenerServiceMessageGroup, imgLastUserMessage,
                com.project_t48.t8.fonction.fonctionUserPreferences::getIdUserCurrent);
    }

    /** The account on the server of these groups (HiF DISCUSSION.md phase 3). */
    @NonNull
    private final java.util.function.Supplier<String> currentUser;

    public adapterViewPagerGroupMessage(Context context, @NonNull ChatSession session,
                                        clickListenerServiceMessageGroup listenerServiceMessageGroup,
                                        ImageView imgLastUserMessage,
                                        @NonNull java.util.function.Supplier<String> currentUser) {
        this.currentUser = currentUser;
        this.context = context;
        this.session = session;
        this.listenerServiceMessageGroup = listenerServiceMessageGroup;
        this.imgLastUserMessage = imgLastUserMessage;
        for (modelGroup group : session.groups().snapshot()) {
            if (isDisplayable(group)) items.add(group);
        }
    }

    private static boolean isDisplayable(@Nullable modelGroup group) {
        return group != null && group.getIdGroup() != null && !group.getIdGroup().isEmpty();
    }

    /**
     * Gets items.
     *
     * @return the items
     */
    @NonNull
    public ArrayList<modelGroup> getItems() {
        return session.groups().snapshot();
    }

    /**
     * Aligne la liste affichée sur les groupes connectés : les groupes partis sont retirés, les
     * restants rafraîchis, les nouveaux ajoutés à la suite, et chaque changement est annoncé pour ce
     * qu'il est.
     */
    public void refresh() {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final ArrayList<modelGroup> connected = session.groups().snapshot();
            final HashMap<String, modelGroup> byId = new HashMap<>();
            for (modelGroup group : connected) {
                if (isDisplayable(group)) byId.put(group.getIdGroup(), group);
            }

            for (int i = items.size() - 1; i >= 0; i--) {
                if (!byId.containsKey(items.get(i).getIdGroup())) {
                    items.remove(i);
                    notifyItemRemoved(i);
                }
            }
            for (int i = 0; i < items.size(); i++) {
                final modelGroup latest = byId.remove(items.get(i).getIdGroup());
                if (latest != null) items.set(i, latest);
            }
            if (!items.isEmpty()) notifyItemRangeChanged(0, items.size());

            if (!byId.isEmpty()) {
                final int start = items.size();
                for (modelGroup group : connected) {
                    if (isDisplayable(group) && byId.containsKey(group.getIdGroup())) items.add(group);
                }
                notifyItemRangeInserted(start, items.size() - start);
            }
        });

    }

    /**
     * Gets item.
     *
     * @param position the position
     * @return the item
     */
    @Nullable
    modelGroup getItem(int position) {
        return position >= 0 && position < items.size() ? items.get(position) : null;
    }

    /**
     * Retire un groupe de la liste : il sort d'abord du modèle, puis la suppression est annoncée à
     * la liste, qui ne compte plus l'élément.
     *
     * @param i the
     */
    public void remove(int i) {
        final modelGroup group = getItem(i);
        if (group == null) return;
        session.groups().remove(group.getIdGroup());
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final int index = items.indexOf(group);
            if (index >= 0) {
                items.remove(index);
                notifyItemRemoved(index);
            }
        });
    }

    /**
     * On create view holder item.
     *
     * @param parent   the parent
     * @param viewType the view type
     * @return the item
     */
    @NonNull
    @Override
    public item onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View viewLayout = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_group_message, parent, false);
        return new item(viewLayout);
    }

    /**
     * On bind view holder.
     *
     * @param holder   the holder
     * @param position the position
     */
    @Override
    public void onBindViewHolder(@NonNull item holder, int position) {
        final modelGroup suivi = getItem(position);
        if (suivi != null && suivi.getIdGroup() != null && !suivi.getIdGroup().isEmpty()) {
            holder.lancement(suivi);

        }
    }

    /**
     * Gets item count.
     *
     * @return the item count
     */
    @Override
    public int getItemCount() {
        return items.size();
    }

    /**
     * Le premier groupe affiché, ou à défaut un groupe connecté pas encore rendu dans la liste.
     *
     * @return the item first
     */
    @Nullable
    public modelGroup getItemFirst() {
        if (!items.isEmpty()) return items.get(0);
        for (modelGroup group : session.groups().snapshot()) {
            if (isDisplayable(group)) return group;
        }
        return null;
    }

    /**
     * The chat shows {@code idGroup}: its pill becomes the chosen one, the one chosen before goes back to the neutral
     * glass. Only those two pills are bound again (ListChanges: precise notifications).
     */
    public void showChosen(@Nullable String idGroup) {
        com.project_t48.t8.fonction.fonctionCallHandlerSecure.runOnUiThread(() -> {
            final String before = shownGroup;
            if (java.util.Objects.equals(before, idGroup)) return;
            shownGroup = idGroup;
            for (int i = 0; i < items.size(); i++) {
                final String id = items.get(i).getIdGroup();
                if (id != null && (id.equals(before) || id.equals(idGroup))) notifyItemChanged(i);
            }
        });
    }

    /**
     * The interface Click listener service message group.
     */
    public interface clickListenerServiceMessageGroup {
        /**
         * Listener display group.
         *
         * @param group the group
         */
        void listenerDisplayGroup(modelGroup group);
    }

    /**
     * The type Item.
     */
    public class item extends RecyclerView.ViewHolder {

        private final TextView title_service;
        private final ImageView img_service;


        private final View layout_item;

        /**
         * Instantiates a new Item.
         *
         * @param itemView the item view
         */
        public item(@NonNull View itemView) {
            super(itemView);
            title_service = itemView.findViewById(R.id.title_item_service);
            img_service = itemView.findViewById(R.id.icon_item_service);
            layout_item = itemView.findViewById(R.id.layout_item_service);
        }

        public void lancement(@NonNull modelGroup group) {
            modelUserWs userGroup = session.users().await(group.getIdUser());
            // UI v2 part 5: a pill, the group shown chosen; the name in the text of the mode
            final com.project_t48.t8.design.Look look = com.project_t48.t8.design.Look.of(context);
            final boolean chosen = group.getIdGroup() != null && group.getIdGroup().equals(shownGroup);
            layout_item.setBackground(look.pressable(chosen ? look.chosenPill() : look.micro(true)));
            layout_item.setSelected(chosen);
            com.project_t48.t8.design.Look.round(img_service);
            if (group.getName() != null && !group.getName().isEmpty())
                title_service.setText(group.getName());
            else title_service.setText(group.getIdGroup());
            // la ligne recyclée est vidée, puis montre l'avatar du créateur du groupe (en cache ou
            // téléchargé) ; un créateur sans photo montre l'image par défaut, comme dans les autres listes
            UserAvatarLoader.load(session.avatars(), img_service, userGroup, AVATAR_DP);

            img_service.setOnClickListener(v -> {
                // sans le profil du visiteur ou celui du créateur, la fiche ne peut pas s'ouvrir
                final modelUserWs me = session.users().peek(currentUser.get());
                final modelUserWs author = session.users().peek(group.getIdUser());
                if (me != null && author != null)
                    new fonctionT8Dialog(context).dialogInfoPublic(itemView.getRootView(), me, author, group, null, null);
            });
            layout_item.setOnClickListener(view -> listenerServiceMessageGroup.listenerDisplayGroup(group));
        }
    }
}

