package com.project_t48.t8.activity;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.client.sessionStorageAndroid;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.design.ActionButton;
import com.project_t48.t8.design.Backdrop;
import com.project_t48.t8.design.EdgeField;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.CallFailureText;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.settings.MasterServerCard;
import com.projectt48.T7.net.ServerAddress;
import com.project_t48.t8.settings.ServerProblemText;
import com.project_t48.t8.shell.SystemBars;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.records.serverCard;

/**
 * The first start of a new installation: the user types the HTTPS address of its master server — there is no
 * default server any more, and no list (owner's decision, 2026-11-13; APRES-TESTS.md §7). T8 asks that server for
 * its card, shows its name and the fingerprint of its signing key, and keeps both once the user confirms. Changing
 * the master server afterwards is the migration of HiF V2, not this screen.
 *
 * <p>An installation made before this version never sees it: it keeps the server it had.
 *
 * <p>v2 (HiF INTERFACE-V2-PARTIES.md, part 2): an entry screen, over the page of the web with its drifting bubbles; the
 * form and the card of the server are glass cards, the address a T9 field, the actions micro-cards.
 */
public class activityMasterServer extends activityBase {

    private EditText address;
    private TextView problem;
    private Button check;
    private ProgressBar progress;
    private View cardBlock;
    private TextView cardName;
    private TextView cardInstance;
    private TextView cardFingerprint;
    private TextView cardWarning;

    /** The address that was checked and the card it answered: what « confirm » keeps. */
    @Nullable
    private String checkedUrl;
    @Nullable
    private serverCard checkedCard;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_master_server);
        Backdrop.install(this,this.getWindow().getDecorView(), true);
        final View root = findViewById(R.id.master_server_root);
        SystemBars.padContent(root, root);
        final Look look = Look.of(this);
        findViewById(R.id.master_server_form).setBackground(look.card(false));
        address = findViewById(R.id.master_server_address);
        problem = findViewById(R.id.master_server_problem);
        check = findViewById(R.id.master_server_check);
        progress = findViewById(R.id.master_server_progress);
        cardBlock = findViewById(R.id.master_server_card);
        cardName = findViewById(R.id.master_server_card_name);
        cardInstance = findViewById(R.id.master_server_card_instance);
        cardFingerprint = findViewById(R.id.master_server_card_fingerprint);
        cardWarning = findViewById(R.id.master_server_card_warning);
        cardBlock.setBackground(look.card(false));
        EdgeField.dress(address);
        ActionButton.dress(check, WaveWindow.Kind.MAIN);
        ActionButton.dress(findViewById(R.id.master_server_confirm), WaveWindow.Kind.MAIN);
        ActionButton.dress(findViewById(R.id.master_server_change), WaveWindow.Kind.NEUTRAL);
        progress.setIndeterminateTintList(ColorStateList.valueOf(look.ambiance().accent()));

        check.setOnClickListener(v -> checkAddress());
        findViewById(R.id.master_server_confirm).setOnClickListener(v -> confirm());
        findViewById(R.id.master_server_change).setOnClickListener(v -> showForm());
        showForm();
    }

    /** The screen lays its page under the bars and keeps its cards clear of them and of the keyboard. */
    @Override
    protected boolean drawsBehindSystemBars() {
        return true;
    }

    private void showForm() {
        checkedUrl = null;
        checkedCard = null;
        cardBlock.setVisibility(View.GONE);
        address.setEnabled(true);
        check.setEnabled(true);
        progress.setVisibility(View.GONE);
    }

    private void checkAddress() {
        final ServerAddress.Result typed = ServerAddress.check(address.getText().toString());
        if (!typed.valid() || typed.url() == null) {
            problem.setText(typed.problem() != null ? ServerProblemText.of(typed.problem()) : R.string.master_server_unreachable);
            problem.setVisibility(View.VISIBLE);
            // the address itself is wrong: its edge says it too, until it is typed again
            EdgeField.invalid(address, true);
            return;
        }
        final String url = typed.url();
        problem.setVisibility(View.GONE);
        address.setEnabled(false);
        check.setEnabled(false);
        progress.setVisibility(View.VISIBLE);
        t8Call.run(() -> new clientT7(url, new sessionStorageAndroid(getApplicationContext()), com.project_t48.t8.client.t8Client.network()).server().card(), new t8Call.onResult<>() {
            @Override
            public void onSuccess(serverCard card) {
                if (isFinishing() || isDestroyed()) return;
                showCard(url, card);
            }

            @Override
            public void onFailure(@Nullable String reason) {
                if (isFinishing() || isDestroyed()) return;
                showForm();
                final String detail = CallFailureText.of(getResources(), reason, null);
                problem.setText(getString(R.string.master_server_unreachable) + "\n" + detail);
                problem.setVisibility(View.VISIBLE);
            }
        });
    }

    private void showCard(String url, serverCard card) {
        checkedUrl = url;
        checkedCard = card;
        progress.setVisibility(View.GONE);
        final MasterServerCard shown = MasterServerCard.of(card, url);
        cardName.setText(getString(R.string.master_server_card_name, shown.name()));
        cardInstance.setText(getString(R.string.master_server_card_instance, card.idHiF()));
        cardFingerprint.setText(shown.hasKey()
                ? getString(R.string.master_server_card_fingerprint, shown.fingerprint())
                : getString(R.string.master_server_card_no_key));
        if (shown.originDiffers()) {
            cardWarning.setText(getString(R.string.master_server_card_origin_differs, shown.origin()));
            cardWarning.setVisibility(View.VISIBLE);
        } else {
            cardWarning.setVisibility(View.GONE);
        }
        // the identity the server gives itself (HiF beta-61): its logo, its name, its description, above the rest
        final android.view.ViewGroup block = (android.view.ViewGroup) cardBlock;
        final View previous = block.findViewWithTag(IDENTITY_TAG);
        if (previous != null) block.removeView(previous);
        final com.projectt48.T7.records.instanceProfile profile = card.profile();
        if (!profile.isEmpty()) {
            final String logoUrl = profile.hasLogo()
                    ? new com.projectt48.T7.api.resources(url).instanceLogoUrl(profile.logo()) : null;
            final View identity = com.project_t48.t8.instances.InstanceIdentityView.of(this,
                    new com.project_t48.t8.instances.InstanceProfiles.Known(profile.name(), profile.description(), logoUrl),
                    profile.name().isEmpty() ? shown.name() : profile.name());
            identity.setTag(IDENTITY_TAG);
            block.addView(identity, 0);
        }
        cardBlock.setVisibility(View.VISIBLE);
    }

    /** The tag of the identity row in the card, replaced when another address is checked. */
    private static final String IDENTITY_TAG = "instanceIdentity";

    private void confirm() {
        final String url = checkedUrl;
        final serverCard card = checkedCard;
        if (url == null || card == null) return;
        fonctionUserPreferences.retainMasterServer(url, card.hasKey() ? card.kid() : null);
        startActivity(new Intent(this, activityFirst.class));
        finish();
    }
}
