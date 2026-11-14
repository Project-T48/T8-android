package com.project_t48.t8.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.databinding.ItemGroupBinding;
import com.project_t48.t8.fonction.UserAvatarLoader;
import com.project_t48.t8.fonction.Views;
import com.project_t48.t8.fonction.fonctionDate;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelGroup;

import java.util.ArrayList;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * La ligne d'un groupe, pour tous les onglets. Dans l'onglet des groupes suivis, elle ouvre le groupe au
 * clic et montre les boutons « purger » et « quitter » ; ailleurs ces deux boutons restent masqués et la
 * ligne n'a que l'avatar de l'auteur comme action.
 *
 * <p>Chaque liaison écrit les deux états de toute vue qu'elle masque : une ligne recyclée repart de
 * l'état par défaut, et ce qu'un groupe a masqué ne doit pas le rester pour le suivant (AD-03, AD-15,
 * AD-16). Les clics sont ceux de {@link GroupRowActions}.
 */
final class GroupRowHolder extends RecyclerView.ViewHolder {

    /**
     * La taille demandée pour l'avatar d'une ligne (la vue en fait 50) : le double, comme avant, pour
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
    private final Consumer<String> onLeft;
    /**
     * Les paramètres de la ligne affichée, remis quand une ligne masquée est réutilisée.
     */
    @Nullable
    private final ViewGroup.LayoutParams shownParams;
    private boolean rowVisible = true;

    private GroupRowHolder(@NonNull ItemGroupBinding views, boolean followed, @NonNull GroupRowActions actions,
                           @NonNull ChatSession session, @NonNull BooleanSupplier readAllowed,
                           @NonNull Consumer<String> onLeft) {
        super(views.getRoot());
        this.views = views;
        this.followed = followed;
        this.actions = actions;
        this.session = session;
        this.readAllowed = readAllowed;
        this.onLeft = onLeft;
        shownParams = itemView.getLayoutParams();

        // seul le nom prend la couleur choisie par l'utilisateur, une fois à la création : les fonds de la
        // carte et de la ligne sont dans le layout
        fonctionUserPreferences.tintAccent(views.Connected);

        // un holder garde le même type de ligne toute sa vie : les boutons se posent une fois
        Views.setVisible(views.ButtonPurge, followed);
        Views.setVisible(views.buttonRemove, followed);
        if (followed) {
            // les boutons occupent déjà le haut de la ligne suivie : sa carte est plus serrée
            removeTopMargin(views.Connected);
            removeTopMargin(views.tags);
        }

        // le gestionnaire et l'adaptateur des étiquettes ne changent pas d'une liaison à l'autre
        tagsAdapter = new adapterGroupTag();
        views.tags.setLayoutManager(new LinearLayoutManager(itemView.getContext(), LinearLayoutManager.HORIZONTAL, false));
        views.tags.setAdapter(tagsAdapter);
    }

    /**
     * Gonfle la ligne d'un groupe dans la liste donnée.
     *
     * @param followed vrai pour la liste des groupes suivis
     * @param onLeft   appelé avec l'identifiant d'un groupe quitté
     */
    @NonNull
    static GroupRowHolder inflate(@NonNull LayoutInflater inflater, @NonNull ViewGroup parent, boolean followed,
                                  @NonNull GroupRowActions actions, @NonNull ChatSession session,
                                  @NonNull BooleanSupplier readAllowed, @NonNull Consumer<String> onLeft) {
        return new GroupRowHolder(ItemGroupBinding.inflate(inflater, parent, false), followed, actions,
                session, readAllowed, onLeft);
    }

    private static void removeTopMargin(@NonNull View view) {
        ((ViewGroup.MarginLayoutParams) view.getLayoutParams()).topMargin = 0;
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
    void bind(@Nullable modelGroup item) {
        if (item == null) {
            setRowVisible(false);
            return;
        }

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

        views.itemGroup.setVisibility(View.VISIBLE);
        views.getRoot().setVisibility(View.VISIBLE);
        views.Connected.setText(item.getName());
        views.Date.setText(new fonctionDate(itemView.getContext()).convertMilisecond(item.getDate(), false));

        UserAvatarLoader.load(session.avatars(), views.PhotoUser, session.users().await(item.getIdUser()), AVATAR_DP);
        views.PhotoUser.setOnClickListener(v -> actions.openAuthorSheet(v, item.getIdUser(), item));

        final ArrayList<String> itemTags = item.getTags();
        final boolean hasTags = itemTags != null && !itemTags.isEmpty();
        tagsAdapter.setAll(hasTags ? itemTags : null);
        Views.setVisible(views.tags, hasTags);

        if (followed) bindFollowed(item);
    }

    /**
     * Ce que seule la ligne d'un groupe suivi fait : ouvrir le groupe, le purger, le quitter.
     */
    private void bindFollowed(@NonNull modelGroup item) {
        views.cardViewGroup.setOnClickListener(v -> actions.open(item));
        views.ButtonPurge.setOnClickListener(v -> actions.purge(item));
        // la ligne se retire par l'identifiant du groupe : sa position a pu changer depuis le clic
        views.buttonRemove.setOnClickListener(v -> actions.leave(item, () -> onLeft.accept(item.getIdGroup())));
    }
}
