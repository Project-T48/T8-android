package com.project_t48.t8.adapter;

import android.content.Context;
import android.util.Log;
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
     * The messages not read per group (UI v2 part 5, HiF BULLE-V2.md C7): they replace the list of notifications of
     * the bubble. Read and written on the main thread only.
     */
    private final com.project_t48.t8.bubble.UnreadCounts unread = new com.project_t48.t8.bubble.UnreadCounts();
    /** The address of the server of these groups, as the board of typists knows it. */
    @NonNull
    private final java.util.function.Supplier<String> server;
    /** Told on the main thread when a counter changed: the head of the bubble shows the total. */
    @Nullable
    private Runnable onCountsChanged;
    /** The payload of a pill whose counter or typing dot alone changed: its avatar is not loaded again. */
    private static final Object BADGES = Boolean.TRUE;
    /** A typist not heard again goes from the board without telling it: the dots are read again after that time. */
    private final android.os.Handler typingCheck = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable typingRecheck = () -> {
        if (!items.isEmpty()) notifyItemRangeChanged(0, items.size(), BADGES);
    };
    /** Someone began or stopped typing in a group of this server: its pill shows it, or no longer does. */
    private final com.projectt48.T7.chat.MurmurBoard.Listener typingListener = (changedServer, idGroup) -> {
        if (changedServer == null || !changedServer.equals(serverAddress())) return;
        fonctionCallHandlerSecure.runOnUiThread(() -> badgesChanged(idGroup));
    };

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
                com.project_t48.t8.fonction.fonctionUserPreferences::getIdUserCurrent,
                () -> com.project_t48.t8.chat.ChatServers.main().address());
    }

    /** The account on the server of these groups (HiF DISCUSSION.md phase 3). */
    @NonNull
    private final java.util.function.Supplier<String> currentUser;

    /**
     * The groups of one server: {@code currentUser} is the account there, {@code server} its address for the board of
     * typists (a favourite instance's pane, HiF DISCUSSION.md phase 3).
     */
    public adapterViewPagerGroupMessage(Context context, @NonNull ChatSession session,
                                        clickListenerServiceMessageGroup listenerServiceMessageGroup,
                                        ImageView imgLastUserMessage,
                                        @NonNull java.util.function.Supplier<String> currentUser,
                                        @NonNull java.util.function.Supplier<String> server) {
        this.currentUser = currentUser;
        this.server = server;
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
            // a group left, or deleted, takes its counter with it
            final java.util.Set<String> followed = new java.util.LinkedHashSet<>();
            for (modelGroup group : items) followed.add(group.getIdGroup());
            if (unread.retain(followed)) countsChanged();
            // the end of the chain of the band (bug of 2026-12-01, « n'affiche qu'un seul groupe »): one pill per group
            // the stream connected
            android.util.Log.i(com.project_t48.t8.bubble.GroupRefusals.TAG, "bandeau de « " + (serverAddress().isEmpty() ? "serveur principal" : serverAddress()) + " » : "
                    + items.size() + " case(s) " + followed);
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

    /** A pill whose counter or typing dot alone changed takes only those, without loading its avatar again. */
    @Override
    public void onBindViewHolder(@NonNull item holder, int position, @NonNull List<Object> payloads) {
        final modelGroup group = getItem(position);
        Log.w("testingHeader", "test 0 " +payloads.isEmpty() );
        Log.w("testingHeader", "test 1 " +group.getIdGroup() );

        holder.badges(group);
        if (!payloads.isEmpty() && payloads.stream().allMatch(BADGES::equals) && group != null) {
            Log.w("testingHeader", "test 2");

            holder.badges(group);
            return;
        }
        onBindViewHolder(holder, position);
    }

    @Override
    public void onAttachedToRecyclerView(@NonNull RecyclerView recyclerView) {
        super.onAttachedToRecyclerView(recyclerView);
        com.project_t48.t8.chat.ChatState.murmurs().addListener(typingListener);
    }

    @Override
    public void onDetachedFromRecyclerView(@NonNull RecyclerView recyclerView) {
        super.onDetachedFromRecyclerView(recyclerView);
        com.project_t48.t8.chat.ChatState.murmurs().removeListener(typingListener);
        typingCheck.removeCallbacks(typingRecheck);
    }

    // ------------------------------------------------------------------ the counters (UI v2 part 5, BULLE-V2 C7)

    /** Told on the main thread each time a counter changes. */
    public void setOnCountsChanged(@Nullable Runnable listener) {
        onCountsChanged = listener;
    }

    /**
     * A message, or a change of a message, of someone else in {@code idGroup}: its counter grows, unless the group is
     * the one read right now (shown while the bubble is opened on this server).
     */
    public void countUnread(@Nullable String idGroup) {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            if (unread.message(idGroup)) {
                badgesChanged(idGroup);
                countsChanged();
            }
        });
    }

    /** The bubble is opened on this server, or no longer is: opened, the group shown is read. */
    public void reading(boolean on) {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            if (unread.reading(on)) {
                badgesChanged(shownGroup);
                countsChanged();
            }
        });
    }

    /** The messages not read in every group of this server; on the main thread. */
    public int unreadTotal() {
        return unread.total();
    }

    /** The counts per group, for a bubble built again (its look changed); on the main thread. */
    @NonNull
    public java.util.Map<String, Integer> unreadCounts() {
        return unread.snapshot();
    }

    /** Takes back the counts of a former bubble (its look changed, bug of 2026-12-01); on the main thread. */
    public void restoreUnread(@Nullable java.util.Map<String, Integer> former) {
        if (former == null || former.isEmpty()) return;
        unread.restore(former);
        if (!items.isEmpty()) notifyItemRangeChanged(0, items.size(), BADGES);
        countsChanged();
    }

    private void countsChanged() {
        final Runnable listener = onCountsChanged;
        if (listener != null) listener.run();
    }

    /** The counter or the typing dot of {@code idGroup} changed: only its pill is bound again, and only them. */
    private void badgesChanged(@Nullable String idGroup) {
        if (idGroup == null) return;
        for (int i = 0; i < items.size(); i++) {
            if (idGroup.equals(items.get(i).getIdGroup())) notifyItemChanged(i, BADGES);
        }
    }

    /** The address of the server of these groups, as the board of typists knows it. */
    @Nullable
    private String serverAddress() {
        return server.get();
    }

    /** Someone other than the account types in {@code idGroup} (its other devices included, as the chat says it). */
    private boolean typing(@NonNull String idGroup) {
        final String address = serverAddress();
        if (address == null) return false;
        final List<String> typists = new ArrayList<>(com.project_t48.t8.chat.ChatState.murmurs().typists(address,
                idGroup, System.currentTimeMillis()));
        typists.remove(currentUser.get());
        return !typists.isEmpty();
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
            // shown while the bubble is opened here, the group is read
            final boolean read = unread.show(idGroup);
            for (int i = 0; i < items.size(); i++) {
                final String id = items.get(i).getIdGroup();
                if (id != null && (id.equals(before) || id.equals(idGroup))) notifyItemChanged(i);
            }
            if (read) countsChanged();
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
        /** The messages not read in the group, and the dot of someone typing there (UI v2 part 5). */
        private final TextView unreadView;
        private final View typingView;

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
            unreadView = itemView.findViewById(R.id.unread_item_service);
            typingView = itemView.findViewById(R.id.typing_item_service);
            final com.project_t48.t8.design.Look look = com.project_t48.t8.design.Look.of(context);
            // the counter is a micro-card of the ambiance, as the tab of the alerts; the dot is the accent
            unreadView.setBackground(look.action(com.project_t48.t8.design.WaveWindow.Kind.MAIN));
            final android.graphics.drawable.GradientDrawable dot = new android.graphics.drawable.GradientDrawable();
            dot.setShape(android.graphics.drawable.GradientDrawable.OVAL);
            dot.setColor(look.ambiance().accent());
            typingView.setBackground(dot);
        }

        /**
         * Its counter, its typing dot, and what a screen reader says of the pill: the name, the messages not read,
         * someone typing.
         */
        void badges(@NonNull modelGroup group) {
            final String id = group.getIdGroup();
            final int count = unread.count(id);
            unreadView.setText(com.project_t48.t8.bubble.UnreadCounts.label(count));
            unreadView.setVisibility(count > 0 ? View.VISIBLE : View.GONE);
            final boolean typing = id != null && typing(id);
            typingView.setVisibility(typing ? View.VISIBLE : View.GONE);
            // a typist not heard again leaves the board silently: the dot is read again after that time
            if (typing) {
                typingCheck.removeCallbacks(typingRecheck);
                typingCheck.postDelayed(typingRecheck, com.projectt48.T7.chat.MurmurBoard.MAX_AGE_MS + 1_000);
            }
            final String name = title(group);
            String description = count > 0
                    ? context.getResources().getQuantityString(R.plurals.group_pill_unread, count, name, count)
                    : name;
            if (typing) description = context.getString(R.string.group_pill_typing, description);
            layout_item.setContentDescription(description);
        }

        /** The group's name (its id when it has none), or the other person's for a conversation. */
        @NonNull
        private String title(@NonNull modelGroup group) {
            return com.project_t48.t8.conversation.ConversationLook.title(group, currentUser.get(), idUser -> {
                final modelUserWs user = session.users().peek(idUser);
                return user == null ? null : user.getName();
            }, context.getString(R.string.conversation_someone));
        }

        public void lancement(@NonNull modelGroup group) {

            // a conversation shows the other person, their name and photo (owner, 2026-12-08)
            final String face = com.project_t48.t8.conversation.ConversationLook.face(group, currentUser.get());
            modelUserWs userGroup = session.users().await(face);
            // UI v2 part 5: a pill, the group shown chosen; the name in the text of the mode
            final com.project_t48.t8.design.Look look = com.project_t48.t8.design.Look.of(context);
            final boolean chosen = group.getIdGroup() != null && group.getIdGroup().equals(shownGroup);
            layout_item.setBackground(look.pressable(chosen ? look.chosenPill() : look.micro(true)));
            layout_item.setSelected(chosen);
            com.project_t48.t8.design.Look.round(img_service);
            title_service.setText(title(group));
            UserAvatarLoader.load(session.avatars(), img_service, userGroup, AVATAR_DP);

            img_service.setOnClickListener(v -> {
                // sans le profil du visiteur ou celui du créateur, la fiche ne peut pas s'ouvrir
                final modelUserWs me = session.users().peek(currentUser.get());
                final modelUserWs author = session.users().peek(face);
                if (me != null && author != null)
                    new fonctionT8Dialog(context).dialogInfoPublic(itemView.getRootView(), me, author, group, null, null);
            });
            layout_item.setOnClickListener(view -> listenerServiceMessageGroup.listenerDisplayGroup(group));
            badges(group);
        }
    }
}

