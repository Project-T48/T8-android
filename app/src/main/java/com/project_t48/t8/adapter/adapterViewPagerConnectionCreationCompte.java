package com.project_t48.t8.adapter;

import android.app.Activity;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.project_t48.t8.fragment.fragmentConnectionCompte;
import com.project_t48.t8.fragment.fragmentCreateCompte;

// A simple ViewPager adapter class for paging through fragments
public class adapterViewPagerConnectionCreationCompte extends FragmentStateAdapter {

    /**
     * L'activité qui porte le bouton de validation partagé par les deux onglets (connexion et
     * création). Les fragments le lui demandent, au lieu de le recevoir à la construction : un
     * fragment recréé par le système n'a que son constructeur sans argument.
     */
    public interface ValidationButtonHost {
        @Nullable
        Button getValidationButton();
    }

    /**
     * Le bouton de validation de l'activité, ou {@code null} si l'activité n'en porte pas.
     */
    @Nullable
    public static Button validationButtonOf(@Nullable Activity activity) {
        return activity instanceof ValidationButtonHost ? ((ValidationButtonHost) activity).getValidationButton() : null;
    }

    public adapterViewPagerConnectionCreationCompte(@NonNull FragmentActivity fragmentActivity) {
        super(fragmentActivity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {

        // les fragments ont un constructeur sans argument : après une rotation ou un changement de thème,
        // le FragmentManager les recrée par réflexion ; ils trouvent le bouton auprès de l'activité
        if (position == 1) {
            return new fragmentCreateCompte();
        }
        return new fragmentConnectionCompte();
    }

    @Override
    public int getItemCount() {
        return 2;
    }

}

