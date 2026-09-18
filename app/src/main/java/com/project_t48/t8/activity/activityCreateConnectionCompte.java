package com.project_t48.t8.activity;

import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterViewPagerConnectionCreationCompte;
import com.project_t48.t8.client.sessionExpiry;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionButtonTextAnimator;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionProgressButton;
import com.project_t48.t8.fonction.fonctionUserPreferences;

import java.util.Objects;

public class activityCreateConnectionCompte extends AppCompatActivity {

    /**
     * The Dot container.
     */
    private LinearLayout dotContainer;
    /**
     * The Vp pager.
     */
    private ViewPager2 vpPager;

    private TabLayout tabLayout;

    /**
     * /**
     * On create.
     *
     * @param savedInstanceState the saved instance state
     */
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_new_user_panel);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        setTheme(fonctionUserPreferences.getThemes());
        vpPager = findViewById(R.id.view_pager_connection_create_compte);
        fonctionUserPreferences.ApplyThemeForView(vpPager, -1);
        dotContainer = findViewById(R.id.dotCreateConnexionContainer);
        Button validation = findViewById(R.id.button_validation);
        fonctionProgressButton.bindProgressButton(validation);
        fonctionButtonTextAnimator.attachTextChangeAnimator(validation);
        vpPager.setAdapter(new adapterViewPagerConnectionCreationCompte(this, validation));

        fonctionModificationInterface modificationInterface = new fonctionModificationInterface(this, this);

        modificationInterface.createDot(0, 2, dotContainer);

        // arrivée ici parce que le serveur ne reconnaît plus la session : on dit pourquoi
        if (getIntent().getBooleanExtra(sessionExpiry.EXTRA_SESSION_EXPIRED, false)) {
            new fonctionT8Dialog(this).popupInfo(R.string.session_expired_title,
                    R.string.session_expired_message, false).show();
        }

        tabLayout = findViewById(R.id.tabLayout);
        tabLayout.addTab(modificationInterface.setTab(this.getResources().getString(R.string.Enregistrement_connect), "connect", tabLayout), true);
        tabLayout.addTab(modificationInterface.setTab(this.getResources().getString(R.string.Enregistrement_inscript), "create", tabLayout));
        vpPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                modificationInterface.createDot(position, 2, dotContainer);
                Objects.requireNonNull(tabLayout.getTabAt(position)).select();
            }
        });

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(@NonNull TabLayout.Tab tab) {
                vpPager.setCurrentItem(tab.getPosition());
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {

            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {

            }
        });
    }


    /**
     * The type Hinge transformation.
     */
    public static class HingeTransformation implements ViewPager2.PageTransformer {
        /**
         * Transform page.
         *
         * @param page     the page
         * @param position the position
         */
        @Override
        public void transformPage(@NonNull View page, float position) {

            page.setTranslationX(-position * page.getWidth());
            page.setPivotX(0);
            page.setPivotY(0);

            if (position < -1) {    // [-Infinity,-1)
                // This page is way off-screen to the left.
                page.setAlpha(0);

            } else if (position <= 0) {    // [-1,0]
                page.setRotation(90 * Math.abs(position));
                page.setAlpha(1 - Math.abs(position));

            } else if (position <= 1) {    // (0,1]
                page.setRotation(0);
                page.setAlpha(1);

            } else {    // (1,+Infinity]
                // This page is way off-screen to the right.
                page.setAlpha(0);

            }

        }
    }

}
