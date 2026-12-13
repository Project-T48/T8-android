package com.project_t48.t8.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.conversation.ConversationLook;
import com.project_t48.t8.conversation.Conversations;
import com.project_t48.t8.databinding.ItemGroupBinding;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.UserAvatarLoader;
import com.project_t48.t8.fonction.Views;
import com.project_t48.t8.fonction.fonctionDate;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelGroup;

import java.util.ArrayList;
import java.util.function.BooleanSupplier;
import com.projectt48.T7.chat.GroupRowRules;

/**
 * La ligne d'un groupe, pour tous les onglets. v2 (HiF INTERFACE-V2-PARTIES.md, part 4; owner, 2026-11-30: « Carte
 * unique + menu ⋯ »): one glass card, the creator's avatar inside it. In the tab of the followed groups, a touch opens
 * the group and « ⋯ » offers its actions (purge, leave or delete) in a bottom panel; elsewhere a touch on the card, as
 * on the avatar, opens the creator's public sheet.
 *
 * <p>Chaque liaison écrit les deux états de toute vue qu'elle masque : une ligne recyclée repart de
 * l'état par défaut, et ce qu'un groupe a masqué ne doit pas le rester pour le suivant (AD-03, AD-15,
 * AD-16). Les clics sont ceux de {@link GroupRowActions}.
 */
final class GroupRowHolder extends RecyclerView.ViewHolder {

    /**
     * La taille demandée pour l'avatar d'une ligne (la vue en fait 48) : le double, comme avant, pour
     * rester net sur un écran dense.
     */
    private static final int AVATAR_DP = 100;

    private final ItemGroupBinding views;
    private final adapterGroupTag tagsAdapter;
    /**
     * Vrai pour la ligne d'un groupe suivi.
     */
    private final boolean followed;
    private final GroupRowActions actions;
    /**
     * La session de chat : les profils des auteurs et le cache de leurs avatars.
     */
    private final ChatSession session;
    /**
     * Vrai quand l'utilisateur a accepté de voir les contenus signalés : leurs lignes ne sont plus masquées.
     */
    private final BooleanSupplier readAllowed;
    /**
     * Ce que fait la liste d'un groupe que l'utilisateur vient de quitter : elle le retire.
     */
    private final java.util.function.BiConsumer<String, String> onLeft;
    /**
     * Les paramètres de la ligne affichée, remis quand une ligne masquée est réutilisée.
     */
    @Nullable
    private final ViewGroup.LayoutParams shownParams;
    private boolean rowVisible = true;

    private GroupRowHolder(@NonNull ItemGroupBinding views, boolean followed, @NonNull GroupRowActions actions,
                           @NonNull ChatSession session, @NonNull BooleanSupplier readAllowed,
                           @NonNull java.util.function.BiConsumer<String, String> onLeft) {
        super(views.getRoot());
        this.views = views;
        this.followed = followed;
        this.actions = actions;
        this.session = session;
        this.readAllowed = readAllowed;
        this.onLeft = onLeft;
        shownParams = itemView.getLayoutParams();

        GroupCard.dress(views);
        // un holder garde le même type de ligne toute sa vie : « ⋯ » se pose une fois
        Views.setVisible(views.groupMore, followed);

        // le gestionnaire et l'adaptateur des étiquettes ne changent pas d'une liaison à l'autre
        tagsAdapter = new adapterGroupTag();
        views.tags.setLayoutManager(new LinearLayoutManager(itemView.getContext(), LinearLayoutManager.HORIZONTAL, false));
        views.tags.setAdapter(tagsAdapter);
        // bug of 2026-12-01 (« la bubble ne s'affiche pas en cliquant sur un groupe, problème lié au click »): the row of
        // tags is a list, which takes every touch for its scrolling, so a tap on it never reached the card. A tap
        // there is the card's; a swipe still scrolls the tags.
        final android.view.GestureDetector tap = new android.view.GestureDetector(itemView.getContext(),
                new android.view.GestureDetector.SimpleOnGestureListener() {
                    @Override
                    public boolean onSingleTapUp(@NonNull android.view.MotionEvent e) {
                        android.util.Log.i(com.project_t48.t8.bubble.BubbleLaunch.TAG,
                                "toucher sur les étiquettes d'un groupe : rendu à sa carte");
                        itemView.performClick();
                        return true;
                    }
                });
        views.tags.addOnItemTouchListener(new RecyclerView.SimpleOnItemTouchListener() {
            @Override
            public boolean onInterceptTouchEvent(@NonNull RecyclerView list, @NonNull android.view.MotionEvent e) {
                tap.onTouchEvent(e);
                return false;
            }
        });
    }

    /**
     * Gonfle la ligne d'un groupe dans la liste donnée.
     *
     * @param followed vrai pour la liste des groupes suivis
     * @param onLeft   appelé avec le serveur et l'identifiant d'un groupe quitté
     */
    @NonNull
    static GroupRowHolder inflate(@NonNull LayoutInflater inflater, @NonNull ViewGroup parent, boolean followed,
                                  @NonNull GroupRowActions actions, @NonNull ChatSession session,
                                  @NonNull BooleanSupplier readAllowed,
                                  @NonNull java.util.function.BiConsumer<String, String> onLeft) {
        return new GroupRowHolder(ItemGroupBinding.inflate(inflater, parent, false), followed, actions,
                session, readAllowed, onLeft);
    }

    /**
     * Montre ou masque toute la ligne. Une ligne masquée l'est aussi dans sa taille : GONE seul
     * laisserait la liste lui réserver sa hauteur.
     */
    private void setRowVisible(boolean visible) {
        if (visible == rowVisible) return;
        rowVisible = visible;
        if (visible) {
            itemView.setLayoutParams(shownParams != null ? shownParams
                    : new RecyclerView.LayoutParams(RecyclerView.LayoutParams.MATCH_PARENT, RecyclerView.LayoutParams.WRAP_CONTENT));
            itemView.setVisibility(View.VISIBLE);
        } else {
            itemView.setVisibility(View.GONE);
            itemView.setLayoutParams(new RecyclerView.LayoutParams(0, 0));
        }
    }

    /**
     * Lie la ligne à un groupe. Toute vue qu'une liaison précédente a pu masquer est remontrée.
     */
    void bind(@Nullable modelGroup item, @NonNull String server) {
        if (item == null) {
            setRowVisible(false);
            return;
        }
        // a favourite's group (owner, 2026-11-17: its groups share the tabs): its creator is a member of that server,
        // read in that server's session, its avatar read on it
        final boolean instance = !server.isEmpty();
        final ChatSession rowSession = instance ? com.project_t48.t8.instances.InstanceSessions.session(server) : session;

        // « reported » now says that the group is in the thirteenth circle (reported, or its creator is banished): HiF
        // only gives such a group to the accounts that may see it, T8 labels it (HiF APRES-TESTS.md §11)
        final boolean reported = item.isReported();
        final boolean allowed = readAllowed.getAsBoolean();
        setRowVisible(!(reported && !allowed));

        final boolean reportShown = reported && allowed;
        if (reportShown) {
            views.infoReportItemGroup.setText(R.string.group_13_circle);
        }
        Views.setVisible(views.infoReportItemGroup, reportShown);

        views.getRoot().setVisibility(View.VISIBLE);
        // a conversation shows the other person, their name and photo (owner, 2026-12-08)
        final String face = instance ? item.getIdUser() : ConversationLook.face(item, meOn(server));
        views.Connected.setText(instance ? item.getName() : title(item));
        final String date = new fonctionDate(itemView.getContext()).text(item.getDate(), false);
        // the instance it belongs to, by the name it gave itself (its host otherwise)
        views.Date.setText(instance ? date + " · " + com.project_t48.t8.instances.InstanceIdentityView.title(server) : date);

        final android.content.Context avatarContext = instance
                ? com.project_t48.t8.instances.InstanceSessions.context(itemView.getContext(), server) : itemView.getContext();
        UserAvatarLoader.load(avatarContext, rowSession.avatars(), views.PhotoUser,
                rowSession.users().await(face), AVATAR_DP);
        views.PhotoUser.setOnClickListener(v -> actions.openAuthorSheet(v, face, item, server));

        final ArrayList<String> itemTags = item.getTags();
        final boolean hasTags = itemTags != null && !itemTags.isEmpty();
        tagsAdapter.setAll(hasTags ? itemTags : null);
        Views.setVisible(views.tags, hasTags);

        if (followed) bindFollowed(item, server);
        // v2: the whole card is the target of a group not followed, as its avatar (its sheet offers to follow it)
        else views.getRoot().setOnClickListener(v -> actions.openAuthorSheet(views.PhotoUser, item.getIdUser(), item, server));
    }

    /**
     * Ce que seule la ligne d'un groupe suivi fait : ouvrir le groupe, puis, par « ⋯ », le purger, le quitter ou le
     * supprimer.
     */
    private void bindFollowed(@NonNull modelGroup item, @NonNull String server) {
        views.getRoot().setOnClickListener(v -> actions.open(item, server));
        // defect D18: the creator of a private group deletes it, they do not leave it
        final boolean creator = GroupRowRules.creatorOfPrivate(item, meOn(server));
        views.groupMore.setContentDescription(itemView.getContext().getString(R.string.group_more_of, title(item)));
        views.groupMore.setOnClickListener(v -> askAction(item, server, creator));
    }

    /** The group's name, or the other person's for a conversation. */
    @NonNull
    private String title(@NonNull modelGroup item) {
        return Conversations.titleOf(itemView.getContext(), item);
    }

    /**
     * The actions of a followed group, in a bottom panel (owner, 2026-11-30): purge (nothing of a favourite's group is
     * kept on the phone: not offered there), then leave, or delete for the creator of a private group; leaving and
     * deleting keep their own confirmation.
     */
    private void askAction(@NonNull modelGroup item, @NonNull String server, boolean creator) {
        final WaveWindow window = WaveWindow.sheet(itemView.getContext()).title(server.isEmpty() ? title(item)
                : item.getName() == null ? "" : item.getName());
        if (server.isEmpty()) {
            window.action(R.string.group_purge, WaveWindow.Kind.NEUTRAL, dialog -> {
                dialog.dismiss();
                actions.purge(item);
            });
        }
        // la ligne se retire par l'identifiant du groupe : sa position a pu changer depuis le clic
        // the account's own space is neither left nor deleted (HiF SUIVIS-ESPACES.md, choice A10)
        if (!com.project_t48.t8.people.PeopleLook.isOwnSpace(item, meOn(server))) {
            window.action(creator ? R.string.group_delete : R.string.group_leave, WaveWindow.Kind.DESTRUCTIVE, dialog -> {
                dialog.dismiss();
                if (creator) actions.delete(item, server, () -> onLeft.accept(server, item.getIdGroup()));
                else actions.leave(item, server, () -> onLeft.accept(server, item.getIdGroup()));
            });
        }
        window.action(R.string.close, WaveWindow.Kind.NEUTRAL, null);
        window.show("actions du groupe");
    }

    /** The account's id on {@code server} ({@code ""}: the main server). */
    @Nullable
    private static String meOn(@NonNull String server) {
        return server.isEmpty() ? fonctionUserPreferences.getIdUserCurrent()
                : com.project_t48.t8.instances.InstanceSessions.chatServer(server).idUser();
    }
}
