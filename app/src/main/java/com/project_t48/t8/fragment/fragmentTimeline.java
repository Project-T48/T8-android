package com.project_t48.t8.fragment;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager.widget.ViewPager;

import com.google.android.material.tabs.TabLayout;
import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterNew;
import com.project_t48.t8.fonction.fonctionUserPreferences;

/**
 * The type Fragment timeline.
 */
public class fragmentTimeline extends Fragment {

    /**
     * The Root view.
     */
    @Nullable
    private View rootView;
    /**
     * The Tab layout.
     */
    private TabLayout tabLayout;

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
        tabLayout.addTab(setTab("new T8", "T8", R.drawable.t8), true);
        tabLayout.addTab(setTab("new Server", "Server", R.drawable.t48));
        fonctionUserPreferences.ApplyThemeForView(tabLayout, -1);

        ViewPager viewPager = rootView.findViewById(R.id.pager_user);
        viewPager.setAdapter(new adapterNew(getChildFragmentManager(), tabLayout.getTabCount()));
        viewPager.addOnPageChangeListener(new TabLayout.TabLayoutOnPageChangeListener(tabLayout));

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
        tab.setTag(tag);
        return tab;
    }

}
