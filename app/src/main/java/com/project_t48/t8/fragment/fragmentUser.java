package com.project_t48.t8.fragment;

import android.graphics.PorterDuff;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.databinding.ResumeUserConnectedBinding;
import com.project_t48.t8.fonction.UserAvatarLoader;
import com.project_t48.t8.fonction.fonctionUser;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.profile.ProfilePagerAdapter;
import com.project_t48.t8.profile.ProfileViewModel;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.enums.enumRefUserUpdate;
import com.projectt48.T6.model.modelUserUpdate;

/**
 * L'écran du profil : la photo de l'utilisateur et, dessous, les onglets Compte, Cercle et Achats.
 *
 * <p>Il pose l'état qu'ils partagent ({@link ProfileViewModel}), le relit à chaque création de sa vue et lui
 * transmet les modifications que le flux annonce ; les onglets l'observent.
 */
public class fragmentUser extends Fragment {

    /**
     * La session de chat du processus : le profil, les signalements et les avatars de l'utilisateur connecté s'y lisent.
     */
    private final ChatSession session = T8Context.session();

    /**
     * Le nom et l'icône des onglets, dans l'ordre des pages. Le troisième (les achats) n'existe que
     * pour un utilisateur non signalé.
     */
    private static final int[] TAB_NAMES = {R.string.profile_tab_account, R.string.profile_tab_circle, R.string.profile_tab_purchase};
    private static final int[] TAB_ICONS = {R.drawable.account_box, R.drawable.circle, R.drawable.circle};
    private static final int PURCHASE_TAB = 2;
    /** Argument: open on the purchases tab (G8, the button of the complex contents without the purchase). */
    private static final String ARG_PURCHASES = "purchases";

    /** The profile opened on its purchases tab; a reported user, who has no such tab, gets the first one. */
    @NonNull
    public static fragmentUser purchases() {
        final fragmentUser fragment = new fragmentUser();
        final Bundle args = new Bundle();
        args.putBoolean(ARG_PURCHASES, true);
        fragment.setArguments(args);
        return fragment;
    }

    /**
     * Les vues de l'écran, de {@link #onCreateView} à {@link #onDestroyView}.
     */
    @Nullable
    private ResumeUserConnectedBinding views;
    /**
     * Le lien entre les onglets et les pages, détaché avec la vue.
     */
    @Nullable
    private TabLayoutMediator tabMediator;

    /**
     * Custom instance fragment user.
     *
     * @return the fragment user
     */
    @NonNull
    public static fragmentUser CustomInstance() {
        return new fragmentUser();
    }

    /**
     * Relaie au profil une modification annoncée par le flux. Celle de la photo ne concerne pas les
     * onglets : seul l'avatar du haut change. Les autres vont à l'état partagé, qui ne retient que celles
     * de l'utilisateur connecté : le flux annonce aussi les modifications des autres membres.
     *
     * @param modelUserUpdate the model user update
     */
    public void notifyUserChange(modelUserUpdate modelUserUpdate) {
        if (modelUserUpdate.getRefUpdate() == enumRefUserUpdate.photo) {
            // le profil et le bitmap en mémoire sont déjà à jour, init() retélécharge l'image de la
            // nouvelle adresse
            if (views != null && isAdded()
                    && fonctionUserPreferences.getIdUserCurrent().equals(modelUserUpdate.getIdUser())) {
                init();
            }
            return;
        }
        if (views != null && isAdded()) {
            new ViewModelProvider(this).get(ProfileViewModel.class).onUserUpdate(modelUserUpdate);
        }
    }

    /**
     * Les cercles de l'utilisateur ont changé : l'état partagé relit le cercle et les points, l'onglet
     * Cercle se réécrit et l'onglet Achats refait sa liste. Sans vue, rien : la prochaine création de
     * la vue relit tout.
     */
    public void notifyCircleChange() {
        if (views != null && isAdded()) {
            new ViewModelProvider(this).get(ProfileViewModel.class).circleChanged();
        }
    }

    /**
     * On create view view.
     *
     * @param inflater           the inflater
     * @param container          the container
     * @param savedInstanceState the saved instance state
     * @return the view
     */
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        views = ResumeUserConnectedBinding.inflate(inflater, container, false);
        // l'état partagé des onglets est relu à chaque vue : revenu sur l'écran, il n'a pas reçu ce que le
        // flux a annoncé entre-temps, alors que les préférences, elles, sont à jour
        new ViewModelProvider(this).get(ProfileViewModel.class).reload();
        init();
        return views.getRoot();
    }

    /**
     * Les pages se posent une fois la vue créée : l'adaptateur se lie au cycle de vie de la vue, qui
     * n'existe pas avant (le fragment, lui, peut survivre à sa vue sur la pile arrière). Il se
     * recrée donc avec chaque vue, au lieu d'être gardé par le fragment.
     */
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // un utilisateur signalé n'a pas la page des achats
        final boolean report = fonctionUser.checkReportUserActual(requireContext(), session.reports().find(fonctionUserPreferences.getIdUserCurrent()), false);
        views.pagerUser.setAdapter(new ProfilePagerAdapter(getChildFragmentManager(), getViewLifecycleOwner().getLifecycle(), !report));

        views.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(@NonNull TabLayout.Tab tab) {
                showPurchaseTab(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {

            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {

            }

        });

        final int blue = ContextCompat.getColor(requireContext(), R.color.color_Blue_Dark);
        tabMediator = new TabLayoutMediator(views.tabLayout, views.pagerUser, (tab, position) -> {
            tab.setText(TAB_NAMES[position]);
            tab.setIcon(TAB_ICONS[position]);
            if (tab.getIcon() != null) tab.getIcon().setColorFilter(blue, PorterDuff.Mode.SRC_IN);
        });
        tabMediator.attach();
        // asked once: a view rebuilt later (back from another screen) opens on the first tab again
        final Bundle args = getArguments();
        if (!report && args != null && args.getBoolean(ARG_PURCHASES)) {
            args.remove(ARG_PURCHASES);
            views.pagerUser.setCurrentItem(PURCHASE_TAB, false);
        }
        showPurchaseTab(views.tabLayout.getSelectedTabPosition());
    }

    /**
     * L'onglet des achats ne se montre qu'une fois quitté le premier onglet, comme avant. Il se cache
     * par la vue que {@code TabLayout.Tab} expose, et non plus en allant chercher le troisième enfant
     * de la rangée interne du {@code TabLayout} : sans troisième onglet (utilisateur signalé), il n'y
     * a plus rien à chercher ni de plantage possible.
     */
    private void showPurchaseTab(int selected) {
        if (views == null) return;
        final TabLayout.Tab purchase = views.tabLayout.getTabAt(PURCHASE_TAB);
        if (purchase != null) purchase.view.setVisibility(selected == 0 ? View.GONE : View.VISIBLE);
    }

    /**
     * Le lien écoute l'adaptateur et les pages sont des fragments du gestionnaire enfant : on les
     * lâche avec la vue, sans quoi la pile arrière en garderait des copies orphelines.
     */
    @Override
    public void onDestroyView() {
        if (tabMediator != null) tabMediator.detach();
        tabMediator = null;
        if (views != null) views.pagerUser.setAdapter(null);
        views = null;
        super.onDestroyView();
    }

    /**
     * Init.
     */
    private void init() {
        if (views == null) return;
        // le profil peut ne pas être chargé : l'avatar reste vide au lieu d'ajouter un élément nul à la liste.
        // La bordure est celle de tous les avatars : le cyan du seul cas « photo en cache » n'avait pas de pendant
        // quand la photo se téléchargeait (voir la Javadoc de UserAvatarLoader).
        UserAvatarLoader.load(session.avatars(), views.imageViewUser, session.users().await(fonctionUserPreferences.getIdUserCurrent()), 100);
    }

}
