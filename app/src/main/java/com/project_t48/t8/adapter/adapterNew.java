package com.project_t48.t8.adapter;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.lifecycle.Lifecycle;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.projectt48.T6.enums.enumRefModuleVersion;

/**
 * Les deux pages des nouveautés : celles de l'application, puis celles du serveur.
 */
public class adapterNew extends FragmentStateAdapter {
    private static final int PAGES = 2;

    /**
     * @param fm        le gestionnaire des fragments enfants de l'écran des nouveautés
     * @param lifecycle le cycle de vie de la vue de l'écran
     */
    public adapterNew(@NonNull FragmentManager fm, @NonNull Lifecycle lifecycle) {
        super(fm, lifecycle);
    }

    /**
     * La page de la position.
     *
     * @param position la position
     * @return la page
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
