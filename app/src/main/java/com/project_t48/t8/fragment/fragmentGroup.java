package com.project_t48.t8.fragment;

import android.content.Context;
import android.content.Intent;
import android.graphics.PorterDuff;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityCreateConnectionCompte;
import com.project_t48.t8.adapter.adapterGroupT8;
import com.project_t48.t8.adapter.adapterViewPagerGroupSelect;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.interfaces.interfaceActionFragmentGroup;
import com.project_t48.t8.interfaces.interfaceActionGroup;
import com.project_t48.t8.service.serviceGroup;
import com.projectt48.T6.model.modelGroup;
import com.project_t48.t8.webSocket.webSocketHiF;

import java.util.ArrayList;
import java.util.Objects;

/**
 * The type Fragment group.
 */
public class fragmentGroup extends Fragment implements interfaceActionGroup, interfaceActionFragmentGroup {

    /**
     * La clé de l'identifiant du groupe à ouvrir, dans l'intention envoyée à {@code serviceGroup}.
     */
    public static final String EXTRA_ID_GROUP = "EXTRA_ID_GROUP";

    /**
     * The Tab.
     */
    private TabLayout.Tab tab;
    /**
     * The Root view.
     */
    private View rootView;
    /**
     * The Tab layout.
     */
    private TabLayout tabLayout;
    /**
     * The View pager.
     */
    private ViewPager2 viewPager;
    /**
     * The Adapter.
     */
    private adapterViewPagerGroupSelect adapter;

    /**
     * On destroy.
     */
    @Override
    public void onDestroy() {
        super.onDestroy();
        // seulement si l'écouteur est encore le nôtre : le fragment qui nous remplace s'est déjà attaché
        webSocketHiF.detachListenerFragmentGroup(this);
    }

    /**
     * Les lignes de la liste retiennent l'activité : elles ne doivent pas survivre à la vue.
     */
    @Override
    public void onDestroyView() {
        if (adapter != null) adapter.release();
        if (viewPager != null) viewPager.setAdapter(null);
        viewPager = null;
        tabLayout = null;
        rootView = null;
        tab = null;
        super.onDestroyView();
    }

    /**
     * On create.
     *
     * @param savedInstanceState the saved instance state
     */
    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // l'attache vivait dans le constructeur : chaque « new fragmentGroup() » prenait la place du
        // fragment affiché avant même d'être ajouté à l'écran
        webSocketHiF.attachListenerFragmentGroup(this);
        adapter = new adapterViewPagerGroupSelect(getActivity(), this, (message) -> {
            getActivity().runOnUiThread(() ->
                    fonctionSnackBarService.make(getContext(), message, Snackbar.LENGTH_LONG).show()
            );
        });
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
        rootView = inflater.inflate(R.layout.fragment_search_group, container, false);
        // sans utilisateur courant, la liste n'a rien à montrer : retour à l'écran de connexion
        if (redirectIfNoUser()) return rootView;
        tabLayout = rootView.findViewById(R.id.appBarLayout);
        tabLayout.setTabGravity(TabLayout.GRAVITY_FILL); // set the gravity to use when laying out the tabs.
        fonctionUserPreferences.ApplyThemeForView(tabLayout, -1);

        viewPager = rootView.findViewById(R.id.pager_select_group);
        viewPager.setAdapter(adapter);
        viewPager.setPageTransformer(new PopTransformation());

        tabLayout.addTab(setTab("Suivi", enumRefKeyCommon.Suivi, R.drawable.visibility), true);
        tabLayout.addTab(setTab("Request", enumRefKeyCommon.RequestPrivateGroup, R.drawable.visibility), false);
        tabLayout.addTab(setTab("Public", enumRefKeyCommon.Public, R.drawable.visibility), false);
        tabLayout.addTab(setTab("Protected", enumRefKeyCommon.Protected, R.drawable.protected_black_192x192), false);
        tabLayout.addTab(setTab("Private", enumRefKeyCommon.Private, R.drawable.bug_report), false);

        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                tabLayout.selectTab(tabLayout.getTabAt(position));
            }
        });
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(@NonNull TabLayout.Tab tab) {
                viewPager.setCurrentItem(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {

            }
        });
        return rootView;
    }

    /**
     * Sets tab.
     *
     * @param name the name
     * @param tag  the tag
     * @param Logo the logo
     * @return the tab
     */
    private TabLayout.Tab setTab(String name, enumRefKeyCommon tag, int Logo) {
        tab = tabLayout.newTab(); // Create a new Tab names "First Tab"
        tab.setText(name); // set the Text for the first Tab
        tab.setIcon(Logo); // set an icon for the first tab
        tab.getIcon().setColorFilter(ContextCompat.getColor(requireContext(), R.color.color_Green), PorterDuff.Mode.SRC_IN);
        tab.setTag(tag);
        adapter.addItem(tag);
        return tab;
    }

    /**
     * Read user.
     */
    private boolean redirectIfNoUser() {
        // getIdUserCurrent() rend une chaîne vide, jamais null, quand personne n'est connecté
        if (!fonctionUserPreferences.getIdUserCurrent().isEmpty()) return false;
        final android.app.Activity activity = getActivity();
        if (activity == null) return true;
        startActivity(new Intent(activity, activityCreateConnectionCompte.class));
        activity.finish();
        return true;
    }

    /**
     * User read.
     */

    /**
     * Add group.
     *
     * @param group the group
     */
    @Override
    public void addGroup(@NonNull modelGroup group) {
        final String current = fonctionUserPreferences.getIdUserCurrent();
        final enumRefKeyCommon type = typeOf(group);

        // l'événement entre dans la liste de son onglet même si la page n'est pas affichée
        final adapterViewPagerGroupSelect pages = adapter;
        if (pages == null) return;
        if (!Objects.equals(current, group.getIdUser())) {
            final adapterGroupT8 groups = pages.forTag(type);
            if (groups != null) groups.addGroup(group, type);
        } else {
            final adapterGroupT8 groups = pages.forTag(enumRefKeyCommon.Suivi);
            if (groups != null) groups.addGroup(group, enumRefKeyCommon.Suivi);
        }
    }

    @Override
    public void updateGroup(@NonNull modelGroup group) {
        final adapterViewPagerGroupSelect pages = adapter;
        if (pages == null) return;
        // le groupe peut être affiché dans son onglet de type et dans « Suivi » : updateItem ne fait
        // rien pour une liste qui ne le contient pas
        final adapterGroupT8 typed = pages.forTag(typeOf(group));
        if (typed != null) typed.updateItem(group);
        final adapterGroupT8 suivi = pages.forTag(enumRefKeyCommon.Suivi);
        if (suivi != null) suivi.updateItem(group);
    }

    /**
     * Reported group.
     *
     * @param idGroup      the id group
     * @param listModified the list modified
     */
    @Override
    public void ReportedGroup(String idGroup, @NonNull ArrayList<enumRefKeyCommon> listModified) {
        final adapterViewPagerGroupSelect pages = adapter;
        if (pages == null) return;
        for (enumRefKeyCommon key : listModified) {
            // la position se cherche sur le fil d'affichage : cette méthode est appelée depuis le fil du flux
            final adapterGroupT8 groups = pages.forTag(key);
            if (groups != null) groups.notifyGroupChanged(idGroup);
        }
    }

    /**
     * Le type de groupe tel que l'application le range, ou {@code null} s'il est absent ou inconnu.
     */
    @Nullable
    private static enumRefKeyCommon typeOf(@NonNull modelGroup group) {
        if (group.getTypeGroup() == null) return null;
        try {
            return enumRefKeyCommon.valueOf(group.getTypeGroup().toString());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    /**
     * Select group suivi.
     *
     * @param idGroup the id group
     */
    @Override
    public void selectGroupSuivi(String idGroup) {
        final Context context = getContext();
        if (context == null || idGroup == null) return;
        // le service de chat tourne déjà : il ouvre le groupe dans la bulle, comme le fait le premier
        // clic qui le démarre. L'identifiant lui parvient par l'intention de démarrage.
        context.startService(new Intent(context, serviceGroup.class).putExtra(EXTRA_ID_GROUP, idGroup));
    }

    /**
     * The type Pop transformation.
     */
    public static class PopTransformation implements ViewPager2.PageTransformer {
        /**
         * Transform page.
         *
         * @param page     the page
         * @param position the position
         */
        @Override
        public void transformPage(@NonNull View page, float position) {

            page.setTranslationX(-position * page.getWidth());

            if (Math.abs(position) < 0.5) {
                page.setVisibility(View.VISIBLE);
                page.setScaleX(1 - Math.abs(position));
                page.setScaleY(1 - Math.abs(position));
            } else if (Math.abs(position) > 0.5) {
                page.setVisibility(View.GONE);
            }

        }
    }
}
