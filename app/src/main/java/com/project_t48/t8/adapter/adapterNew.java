package com.project_t48.t8.adapter;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentPagerAdapter;

import com.projectt48.T6.enums.enumRefModuleVersion;

/**
 * The type Adapter new.
 */
public class adapterNew extends FragmentPagerAdapter {
    /**
     * The constant T8.
     */
    private final static String T8 = "T8", /**
     * The Server.
     */
    SERVER = "server";
    /**
     * The Count.
     */
    private final int Count;

    /**
     * Instantiates a new Adapter new.
     *
     * @param fm    the fm
     * @param Count the count
     */
    public adapterNew(@NonNull FragmentManager fm, int Count) {
        super(fm);
        this.Count = Count;
    }

    /**
     * Gets item.
     *
     * @param position the position
     * @return the item
     */
    @NonNull
    @Override
    public Fragment getItem(int position) {
        if (position == 1) {
            return adapterInflaterFragmentNew.CustomInstance(enumRefModuleVersion.HiF);
        }
        return adapterInflaterFragmentNew.CustomInstance(enumRefModuleVersion.T8android);

    }

    /**
     * Gets count.
     *
     * @return the count
     */
    @Override
    public int getCount() {
        return Count;
    }
}
