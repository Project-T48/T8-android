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
     * The activity that carries the confirm button shared by both tabs (login and creation). The fragments ask it for
     * the button, instead of receiving it at construction: a fragment recreated by the system only has its
     * no-argument constructor.
     */
    public interface ValidationButtonHost {
        @Nullable
        Button getValidationButton();
    }

    /**
     * The activity's confirm button, or {@code null} if the activity carries none.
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

        // the fragments have a no-argument constructor: after a rotation or a theme change, the FragmentManager
        // recreates them by reflection; they find the button with the activity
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

