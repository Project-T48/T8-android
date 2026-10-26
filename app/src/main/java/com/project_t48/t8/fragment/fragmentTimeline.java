package com.project_t48.t8.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterNew;
import com.project_t48.t8.fonction.fonctionUserPreferences;

/**
 * The type Fragment timeline.
 */
public class fragmentTimeline extends Fragment {

    /**
     * Le nom et l'icône des onglets, dans l'ordre des pages.
     */
    private static final int[] TAB_NAMES = {R.string.news_tab_t8, R.string.news_tab_server};
    private static final int[] TAB_ICONS = {R.drawable.t8, R.drawable.t48};

    /**
     * The Root view.
     */
    @Nullable
    private View rootView;
    /**
     * The Tab layout.
     */
    @Nullable
    private TabLayout tabLayout;
    @Nullable
    private ViewPager2 viewPager;
    /**
     * Le lien entre les onglets et les pages, détaché avec la vue.
     */
    @Nullable
    private TabLayoutMediator tabMediator;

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
        rootView.findViewById(R.id.imageView_user).setVisibility(View.GONE);
        rootView.findViewById(R.id.layoutUserImageResume).setVisibility(View.GONE);
        tabLayout = rootView.findViewById(R.id.tabLayout);
        fonctionUserPreferences.ApplyThemeForView(tabLayout, -1);
        viewPager = rootView.findViewById(R.id.pager_user);
        return rootView;
    }

    /**
     * Les pages se posent une fois la vue créée : l'adaptateur se lie au cycle de vie de la vue, qui
     * n'existe pas avant (le fragment, lui, peut survivre à sa vue sur la pile arrière).
     */
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (viewPager == null || tabLayout == null) return;
        viewPager.setAdapter(new adapterNew(getChildFragmentManager(), getViewLifecycleOwner().getLifecycle()));
        tabMediator = new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            tab.setText(TAB_NAMES[position]);
            tab.setIcon(TAB_ICONS[position]);
        });
        tabMediator.attach();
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
        tabLayout = null;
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

}
