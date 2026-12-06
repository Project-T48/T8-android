package com.project_t48.t8.activity;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.annotation.Nullable;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterViewPagerConnectionCreationCompte;
import com.project_t48.t8.client.AppStoreFormat;
import com.project_t48.t8.client.sessionExpiry;
import com.project_t48.t8.design.ActionButton;
import com.project_t48.t8.design.Backdrop;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.PillTabs;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionButtonTextAnimator;
import com.project_t48.t8.fonction.fonctionProgressButton;
import com.project_t48.t8.shell.SystemBars;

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

    /** The screen lays its page under the bars and keeps its views clear of them and of the keyboard. */
    @Override
    protected boolean drawsBehindSystemBars() {
        return true;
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
        // v2 (HiF INTERFACE-V2-PARTIES.md, part 2): an entry screen over the page of the web, its bubbles drifting; the
        // tabs are pills, the form a glass card, the button a micro-card. No full screen any more: the window shrinks
        // with the keyboard, so the button stays above it and the form scrolls.
        Backdrop.install(this,this.getWindow().getDecorView(), true);
        final View root = findViewById(R.id.New_compte);
        SystemBars.padContent(root, root);
        vpPager = findViewById(R.id.view_pager_connection_create_compte);
        vpPager.setBackground(Look.of(this).card(false));
        vpPager.setClipToOutline(true);
        validation = findViewById(R.id.button_validation);
        ActionButton.dress(validation, WaveWindow.Kind.MAIN);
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
        PillTabs.dress(tabLayout);
        new TabLayoutMediator(tabLayout, vpPager, (tab, position) ->
                tab.setText(position == 0 ? R.string.enregistrement_connect : R.string.enregistrement_inscript)).attach();
    }

}
