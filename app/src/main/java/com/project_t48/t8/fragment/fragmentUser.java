package com.project_t48.t8.fragment;

import static com.project_t48.t8.model.modelCommonWs.getUserService;

import android.graphics.PorterDuff;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterResumeUser;
import com.project_t48.t8.fonction.fonctionUser;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.fonction.UserAvatarLoader;
import com.project_t48.t8.model.modelCommonWs;
import com.project_t48.t8.profile.ProfileViewModel;
import com.projectt48.T6.enums.enumRefUserUpdate;
import com.projectt48.T6.model.modelUserUpdate;
import com.projectt48.T6.model.modelUserWs;

import java.util.ArrayList;

/**
 * The type Fragment user.
 */
public class fragmentUser extends Fragment {

    /**
     * Le nom et l'icône des onglets, dans l'ordre des pages. Le troisième (les achats) n'existe que
     * pour un utilisateur non signalé.
     */
    private static final int[] TAB_NAMES = {R.string.profile_tab_account, R.string.profile_tab_circle, R.string.profile_tab_purchase};
    private static final int[] TAB_ICONS = {R.drawable.account_box, R.drawable.circle, R.drawable.circle};
    private static final int PURCHASE_TAB = 2;

    /**
     * The User.
     */
    @Nullable
    private ImageView user;
    /**
     * The Root view.
     */
    @Nullable
    private View rootView;
/**
 * The User hash map.
 */
/**
 * The Model for user.
 */
    /**
     * The Tab layout.
     */
    @Nullable
    private TabLayout tabLayout;
    /**
     * The View pager.
     */
    @Nullable
    private ViewPager2 viewPager;
    /**
     * Les pages du profil, créées avec la vue.
     */
    @Nullable
    private adapterResumeUser adapterResumeUser;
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
        fragmentUser fragmentResumeUser = new fragmentUser();
        Bundle bdl = new Bundle(0);
        fragmentResumeUser.setArguments(bdl);
        return fragmentResumeUser;
    }

    /**
     * Notify user change.
     *
     * @param modelUserUpdate the model user update
     */
    public void notifyUserChange(modelUserUpdate modelUserUpdate) {
        // le flux annonce aussi les modifications des autres membres : ce profil est celui de l'utilisateur
        // connecté, et le nom d'un autre ne doit ni s'y écrire ni fermer la fenêtre de modification ouverte
        if (!fonctionUserPreferences.getIdUserCurrent().equals(modelUserUpdate.getIdUser())) return;
        if (modelUserUpdate.getRefUpdate() == enumRefUserUpdate.photo) {
            // la photo ne concerne pas les onglets : seul l'avatar du haut change. Le profil et le bitmap
            // en mémoire sont déjà à jour, init() retélécharge l'image de la nouvelle adresse.
            if (rootView != null && isAdded()) init();
            return;
        }
        if (adapterResumeUser != null) adapterResumeUser.modifyUser(modelUserUpdate);
    }

    /**
     * On create.
     *
     * @param savedInstanceState the saved instance state
     */
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
    }

    /**
     * On create view view.
     *
     * @param inflater           the inflater
     * @param container          the container
     * @param savedInstanceState the saved instance state
     * @return the view
     */
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
        rootView = null;
        rootView = inflater.inflate(R.layout.resume_user_connected, container, false);
        // l'état partagé des onglets est relu à chaque vue : revenu sur l'écran, il n'a pas reçu ce que le
        // flux a annoncé entre-temps, alors que les préférences, elles, sont à jour
        new ViewModelProvider(this).get(ProfileViewModel.class).reload();
        user = rootView.findViewById(R.id.imageView_user);
        init();

        tabLayout = rootView.findViewById(R.id.tabLayout);
        viewPager = rootView.findViewById(R.id.pager_user);
        return rootView;
    }

    /**
     * Les pages se posent une fois la vue créée : l'adaptateur se lie au cycle de vie de la vue, qui
     * n'existe pas avant (le fragment, lui, peut survivre à sa vue sur la pile arrière). Il se
     * recrée donc avec chaque vue, au lieu d'être gardé par le fragment.
     */
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (viewPager == null || tabLayout == null) return;

        // un utilisateur signalé n'a pas la page des achats
        final boolean report = fonctionUser.checkReportUserActual(getContext(), modelCommonWs.getReportModelIdUser(fonctionUserPreferences.getIdUserCurrent()), false);
        adapterResumeUser = new adapterResumeUser(getChildFragmentManager(), getViewLifecycleOwner().getLifecycle(), report ? 2 : 3);
        viewPager.setAdapter(adapterResumeUser);

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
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
        tabMediator = new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            tab.setText(TAB_NAMES[position]);
            tab.setIcon(TAB_ICONS[position]);
            if (tab.getIcon() != null) tab.getIcon().setColorFilter(blue, PorterDuff.Mode.SRC_IN);
        });
        tabMediator.attach();
        showPurchaseTab(tabLayout.getSelectedTabPosition());
    }

    /**
     * L'onglet des achats ne se montre qu'une fois quitté le premier onglet, comme avant. Il se cache
     * par la vue que {@code TabLayout.Tab} expose, et non plus en allant chercher le troisième enfant
     * de la rangée interne du {@code TabLayout} : sans troisième onglet (utilisateur signalé), il n'y
     * a plus rien à chercher ni de plantage possible.
     */
    private void showPurchaseTab(int selected) {
        if (tabLayout == null) return;
        final TabLayout.Tab purchase = tabLayout.getTabAt(PURCHASE_TAB);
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
        if (viewPager != null) viewPager.setAdapter(null);
        viewPager = null;
        adapterResumeUser = null;
        tabLayout = null;
        user = null;
        rootView = null;
        super.onDestroyView();
    }

    /**
     * On resume.
     */
    @Override
    public void onResume() {
        super.onResume();
    }

    /**
     * Init.
     */
    private void init() {
        if (user == null) return;
        // le profil peut ne pas être chargé : l'avatar reste vide au lieu d'ajouter un élément nul à la liste.
        // La bordure est celle de tous les avatars : le cyan du seul cas « photo en cache » n'avait pas de pendant
        // quand la photo se téléchargeait (voir la Javadoc de UserAvatarLoader).
        UserAvatarLoader.load(user, getUserService(fonctionUserPreferences.getIdUserCurrent()), 100);
    }

}

