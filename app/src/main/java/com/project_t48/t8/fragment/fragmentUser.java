package com.project_t48.t8.fragment;

import static com.project_t48.t8.model.modelCommonWs.getImageUser;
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
import androidx.viewpager.widget.ViewPager;

import com.google.android.material.tabs.TabLayout;
import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterGroupT8;
import com.project_t48.t8.adapter.adapterResumeUser;
import com.project_t48.t8.appelReseau.callDownloadImageUserWs;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionRounted;
import com.project_t48.t8.fonction.fonctionUser;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.model.modelCommonWs;
import com.projectt48.T6.enums.enumRefUserUpdate;
import com.projectt48.T6.model.modelUserUpdate;
import com.projectt48.T6.model.modelUserWs;

import java.util.ArrayList;

/**
 * The type Fragment user.
 */
public class fragmentUser extends Fragment {

    /**
     * The User.
     */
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
    private TabLayout tabLayout;
    /**
     * The View pager.
     */
    private ViewPager viewPager;
    /**
     * The Adapter resume user.
     */
    private adapterResumeUser adapterResumeUser;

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
        if (modelUserUpdate.getRefUpdate() == enumRefUserUpdate.photo) {
            // la photo ne concerne pas les onglets : seul l'avatar du haut change. Le profil et le bitmap
            // en mémoire sont déjà à jour, init() retélécharge l'image de la nouvelle adresse.
            if (rootView != null && isAdded()
                    && fonctionUserPreferences.getIdUserCurrent().equals(modelUserUpdate.getIdUser())) {
                init();
            }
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
        user = rootView.findViewById(R.id.imageView_user);
        init();

        tabLayout = rootView.findViewById(R.id.tabLayout);
        fonctionUserPreferences.ApplyThemeForView(tabLayout, -1);
        fonctionUserPreferences.ApplyThemeForView(rootView.findViewById(R.id.layoutUserImageResume), -1);

        tabLayout.addTab(setTab("Resume User", "User", R.drawable.account_box), true);
        tabLayout.addTab(setTab("Resume circle", "circle", R.drawable.circle));
        boolean report = fonctionUser.checkReportUserActual(getContext(), modelCommonWs.getReportModelIdUser(fonctionUserPreferences.getIdUserCurrent()), false);
        if (!report) {
            tabLayout.addTab(setTab("purchase circle", "purchase", R.drawable.circle));
            ((ViewGroup) tabLayout.getChildAt(0)).getChildAt(2).setVisibility(View.GONE);//hides the tab
        }
        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(@NonNull TabLayout.Tab tab) {
                viewPager.setCurrentItem(tab.getPosition());
                if (!report) {
                    ((ViewGroup) tabLayout.getChildAt(0)).getChildAt(2).setVisibility(View.VISIBLE);//hides the tab
                    if (tab.getPosition() == 0) {
                        ((ViewGroup) tabLayout.getChildAt(0)).getChildAt(2).setVisibility(View.GONE);//hides the tab
                    }
                }
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {

            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {

            }

        });

        if (adapterResumeUser == null)
            adapterResumeUser = new adapterResumeUser(getChildFragmentManager(), tabLayout.getTabCount());
        viewPager = rootView.findViewById(R.id.pager_user);
        viewPager.setAdapter(adapterResumeUser);
        viewPager.addOnPageChangeListener(new TabLayout.TabLayoutOnPageChangeListener(tabLayout));
        return rootView;
    }

    /**
     * On resume.
     */
    @Override
    public void onResume() {
        super.onResume();
    }

    /**
     * Sets tab.
     *
     * @param name the name
     * @param tag  the tag
     * @param Logo the logo
     * @return the tab
     */
    @NonNull
    private TabLayout.Tab setTab(String name, String tag, int Logo) {
        TabLayout.Tab tab = tabLayout.newTab(); // Create a new Tab names "First Tab"
        tab.setText(name); // set the Text for the first Tab
        tab.setIcon(Logo); // set an icon for the first tab
        tab.getIcon().setColorFilter(ContextCompat.getColor(requireContext(), R.color.color_Blue_Dark), PorterDuff.Mode.SRC_IN);
        tab.setTag(tag);
        return tab;
    }

    /**
     * Init.
     */
    private void init() {
        if (getImageUser(fonctionUserPreferences.getIdUserCurrent()) != null) {
            new fonctionRounted(getImageUser(fonctionUserPreferences.getIdUserCurrent()), R.color.color_Cyan_Light, rootView.getContext(), user);

        } else {
            // le profil peut ne pas être chargé : l'avatar reste vide au lieu d'ajouter un élément nul à la liste
            final modelUserWs me = getUserService(fonctionUserPreferences.getIdUserCurrent());
            if (me == null) return;
            ArrayList<modelUserWs> userWs = new ArrayList<modelUserWs>();
            userWs.add(me);

            new callDownloadImageUserWs(getActivity(), fonctionModificationInterface.convertDpToPx(getActivity(), 100),
                    fonctionModificationInterface.convertDpToPx(getActivity(), 100), true, user, (adapterGroupT8) null).executeOrder(userWs);
        }
    }

}

