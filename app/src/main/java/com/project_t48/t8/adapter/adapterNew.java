package com.project_t48.t8.adapter;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.Lifecycle;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.projectt48.T6.enums.enumRefModuleVersion;

/**
 * The two pages of the news: the application's, then the server's.
 */
public class adapterNew extends FragmentStateAdapter {
    private static final int PAGES = 2;

    /**
     * @param fm        the manager of the child fragments of the news screen
     * @param lifecycle the life cycle of the screen's view
     */
    public adapterNew(@NonNull FragmentManager fm, @NonNull Lifecycle lifecycle) {
        super(fm, lifecycle);
    }

    /**
     * The page at the position.
     *
     * @param position the position
     * @return the page
     */
    @NonNull
    @Override
    public Fragment createFragment(int position) {
        if (position == 1) {
            return adapterInflaterFragmentNew.CustomInstance(enumRefModuleVersion.HiF);
        }
        return adapterInflaterFragmentNew.CustomInstance(enumRefModuleVersion.T8android);

    }

    @Override
    public int getItemCount() {
        return PAGES;
    }
}
