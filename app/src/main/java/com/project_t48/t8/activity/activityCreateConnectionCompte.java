package com.project_t48.t8.activity;

import android.os.Bundle;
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

public class activityCreateConnectionCompte extends AppCompatActivity
        implements adapterViewPagerConnectionCreationCompte.ValidationButtonHost {

    /**
     * Le bouton de validation, partagé par les deux onglets.
     */
    @Nullable
    private Button validation;

    @Nullable
    @Override
    public Button getValidationButton() {
        return validation;
    }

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
        // le thème se pose avant la création de l'écran : après, il n'est plus appliqué
        setTheme(fonctionUserPreferences.getThemes());
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_new_user_panel);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        vpPager = findViewById(R.id.view_pager_connection_create_compte);
        fonctionUserPreferences.ApplyThemeForView(vpPager, -1);
        dotContainer = findViewById(R.id.dotCreateConnexionContainer);
        validation = findViewById(R.id.button_validation);
        fonctionProgressButton.bindProgressButton(validation);
        fonctionButtonTextAnimator.attachTextChangeAnimator(validation);
        vpPager.setAdapter(new adapterViewPagerConnectionCreationCompte(this));

        fonctionModificationInterface modificationInterface = new fonctionModificationInterface(this, this);

        modificationInterface.createDot(0, 2, dotContainer);

        // arrivée ici parce que le serveur ne reconnaît plus la session : on dit pourquoi
        // une seule fois : sans cela la fenêtre revenait après chaque rotation
        if (savedInstanceState == null && getIntent().getBooleanExtra(sessionExpiry.EXTRA_SESSION_EXPIRED, false)) {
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

}
