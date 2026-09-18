package com.project_t48.t8.adapter;

import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.project_t48.t8.fragment.fragmentConnectionCompte;
import com.project_t48.t8.fragment.fragmentCreateCompte;

// A simple ViewPager adapter class for paging through fragments
public class adapterViewPagerConnectionCreationCompte extends FragmentStateAdapter {

    private final Button validation;

    public adapterViewPagerConnectionCreationCompte(@NonNull FragmentActivity fragmentActivity, Button validation) {
        super(fragmentActivity);
        this.validation = validation;
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {

        if (position == 1) {
            return new fragmentCreateCompte(validation);
        }
        return new fragmentConnectionCompte(validation);
    }

    @Override
    public int getItemCount() {
        return 2;
    }

}

