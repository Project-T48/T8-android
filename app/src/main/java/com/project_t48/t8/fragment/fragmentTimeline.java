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
import com.project_t48.t8.design.PillTabs;

/**
 * The type Fragment timeline.
 */
public class fragmentTimeline extends Fragment {

    /**
     * The name and the icon of the tabs, in the order of the pages.
     */
    private static final int[] TAB_NAMES = {R.string.news_tab_t8, R.string.news_tab_server};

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
     * The link between the tabs and the pages, detached with the view.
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
        // its own layout (part 3 of the v2 interface): the profile's stays with the profile (part 6); the two tabs as
        // pills, without the logos the pills would tint flat
        rootView = inflater.inflate(R.layout.fragment_timeline, container, false);
        tabLayout = rootView.findViewById(R.id.news_tabs);
        viewPager = rootView.findViewById(R.id.news_pager);
        PillTabs.dress(tabLayout);
        return rootView;
    }

    /**
     * The pages are set once the view is created: the adapter is bound to the view's life cycle, which does not exist
     * before (the fragment, for its part, may outlive its view on the back stack).
     */
    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (viewPager == null || tabLayout == null) return;
        viewPager.setAdapter(new adapterNew(getChildFragmentManager(), getViewLifecycleOwner().getLifecycle()));
        tabMediator = new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            tab.setText(TAB_NAMES[position]);
        });
        tabMediator.attach();
    }

    /**
     * The link listens to the adapter and the pages are fragments of the child manager: they are let go with the
     * view, otherwise the back stack would keep orphan copies of them.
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
