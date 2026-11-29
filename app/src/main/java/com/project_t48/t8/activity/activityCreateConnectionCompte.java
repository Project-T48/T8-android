package com.project_t48.t8.activity;

import android.os.Bundle;
import android.view.WindowManager;
import android.widget.Button;

import androidx.annotation.Nullable;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterViewPagerConnectionCreationCompte;
import com.project_t48.t8.client.AppStoreFormat;
import com.project_t48.t8.client.sessionExpiry;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionButtonTextAnimator;
import com.project_t48.t8.fonction.fonctionProgressButton;

public class activityCreateConnectionCompte extends activityBase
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
        // no login or registration on a server nobody chose (owner, 2026-11-22): the master server first
        if (com.project_t48.t8.fonction.fonctionUserPreferences.mustAskMasterServer()) {
            startActivity(new android.content.Intent(this, activityMasterServer.class));
            finish();
            return;
        }
        setContentView(R.layout.activity_new_user_panel);
        getWindow().setFlags(WindowManager.LayoutParams.FLAG_FULLSCREEN, WindowManager.LayoutParams.FLAG_FULLSCREEN);
        vpPager = findViewById(R.id.view_pager_connection_create_compte);
        validation = findViewById(R.id.button_validation);
        fonctionProgressButton.bindProgressButton(validation);
        fonctionButtonTextAnimator.attachTextChangeAnimator(validation);
        vpPager.setAdapter(new adapterViewPagerConnectionCreationCompte(this));

        // arrivée ici parce que le serveur ne reconnaît plus la session : on dit pourquoi
        // une seule fois : sans cela la fenêtre revenait après chaque rotation
        if (savedInstanceState == null && getIntent().getBooleanExtra(sessionExpiry.EXTRA_SESSION_EXPIRED, false)) {
            showDialog(new fonctionT8Dialog(this).popupInfo(R.string.session_expired_title,
                    R.string.session_expired_message, false));
        }
        // arrivée ici parce que cette version range autrement les données du compte (M4, phase 8 de T8-VERS-T7)
        if (savedInstanceState == null && getIntent().getBooleanExtra(AppStoreFormat.EXTRA_FORMAT_CHANGED, false)) {
            showDialog(new fonctionT8Dialog(this).popupInfo(R.string.store_format_changed_title,
                    R.string.store_format_changed_message, false));
        }

        // les onglets disent déjà où l'on est : les pastilles qui doublaient leur rôle sont retirées,
        // et TabLayoutMediator tient onglets et pages en phase dans les deux sens (AC-32)
        tabLayout = findViewById(R.id.tabLayout);
        new TabLayoutMediator(tabLayout, vpPager, (tab, position) ->
                tab.setText(position == 0 ? R.string.enregistrement_connect : R.string.enregistrement_inscript)).attach();
    }

}
