package com.project_t48.t8.identity;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.client.sessionLogout;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.PasswordRule;
import com.project_t48.t8.fonction.StringSource;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.settings.ServerAddress;
import com.project_t48.t8.settings.ServerProblemText;
import com.project_t48.t8.survey.SurveyViews;
import com.projectt48.T7.identity.EmergencyExodusFlow;
import com.projectt48.T7.identity.RuinFlow;

/**
 * The main server no longer answers, or an emergency replaced it (HiF IDENTITY.md §5.7; owner, 2026-11-22): the
 * emergency migration to another server, then the choices on the old master once it answers again (return, final
 * copy, deletion).
 */
public class activityEmergency extends activityBase {

    private static final String FROZEN = "frozen";

    private EditText address;
    private EditText email;
    private EditText name;
    private EditText password;
    private EditText confirmation;
    private LinearLayout emergencyForm;
    private TextView emergencyStatus;

    private LinearLayout formerSection;
    private EditText formerAddress;
    private EditText formerEmail;
    private EditText formerPassword;
    private EditText formerOtp;
    private TextView formerStatus;
    private LinearLayout formerButtons;
    private Button formerFinal;
    private TextView formerFinalHelp;

    private Button login;
    /** The T10-rest login on the old master, stopped if the screen goes. */
    @Nullable
    private com.project_t48.t8.fragment.RestLoginFlow formerLogin;
    private boolean running = false;
    private boolean arrived = false;

    /** @param frozen the main server just said an emergency replaced it: the old master's choices come first */
    @NonNull
    public static Intent intent(@NonNull Context context, boolean frozen) {
        return new Intent(context, activityEmergency.class).putExtra(FROZEN, frozen);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final LinearLayout page = SurveyViews.page(this);
        page.addView(SurveyViews.title(this, getString(R.string.emergency_title)));

        // ---- the emergency migration
        emergencyForm = SurveyViews.column(this);
        emergencyForm.addView(SurveyViews.text(this, getString(R.string.emergency_help)), SurveyViews.wide(this, 4));
        address = field(R.string.migration_address_hint, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        email = field(R.string.emergency_email_hint, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        name = field(R.string.emergency_name_hint, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PERSON_NAME);
        password = field(R.string.migration_new_password_hint, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        confirmation = field(R.string.migration_confirmation_hint, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        emergencyForm.addView(address, SurveyViews.wide(this, 12));
        emergencyForm.addView(email, SurveyViews.wide(this, 12));
        emergencyForm.addView(name, SurveyViews.wide(this, 12));
        emergencyForm.addView(password, SurveyViews.wide(this, 12));
        emergencyForm.addView(confirmation, SurveyViews.wide(this, 8));
        final Button start = SurveyViews.button(this, R.string.emergency_start);
        start.setOnClickListener(view -> confirmEmergency());
        emergencyForm.addView(start, SurveyViews.wide(this, 12));
        emergencyForm.setVisibility(View.GONE);
        page.addView(emergencyForm, SurveyViews.wide(this, 8));
        emergencyStatus = SurveyViews.text(this, getString(R.string.emergency_impossible));
        page.addView(emergencyStatus, SurveyViews.wide(this, 8));

        login = SurveyViews.button(this, R.string.migration_login);
        login.setVisibility(View.GONE);
        login.setOnClickListener(view -> sessionLogout.returnToLogin(this));
        page.addView(login, SurveyViews.wide(this, 8));

        // ---- the old master
        formerSection = SurveyViews.column(this);
        formerSection.addView(SurveyViews.title(this, getString(R.string.former_title)), SurveyViews.wide(this, 24));
        formerSection.addView(SurveyViews.text(this, getString(R.string.former_help)), SurveyViews.wide(this, 4));
        formerAddress = field(R.string.migration_address_hint, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        formerEmail = field(R.string.emergency_email_hint, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        formerPassword = field(R.string.former_password_hint, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        formerOtp = field(R.string.migration_otp_hint, InputType.TYPE_CLASS_NUMBER);
        formerSection.addView(formerAddress, SurveyViews.wide(this, 12));
        formerSection.addView(formerEmail, SurveyViews.wide(this, 12));
        formerSection.addView(formerPassword, SurveyViews.wide(this, 12));
        formerSection.addView(formerOtp, SurveyViews.wide(this, 8));
        formerButtons = SurveyViews.column(this);
        formerButtons.addView(choice(R.string.former_return, RuinFlow.Choice.RETURN), SurveyViews.wide(this, 12));
        formerFinal = choice(R.string.former_final, RuinFlow.Choice.FINAL);
        formerButtons.addView(formerFinal, SurveyViews.wide(this, 8));
        // the final copy goes to the new master through this phone's session: only from there
        formerFinalHelp = SurveyViews.text(this, getString(R.string.former_final_from_new));
        formerFinalHelp.setVisibility(View.GONE);
        formerButtons.addView(formerFinalHelp, SurveyViews.wide(this, 4));
        formerButtons.addView(choice(R.string.former_delete, RuinFlow.Choice.DELETE), SurveyViews.wide(this, 8));
        formerSection.addView(formerButtons, SurveyViews.wide(this, 4));
        formerStatus = SurveyViews.text(this, "");
        formerStatus.setVisibility(View.GONE);
        formerSection.addView(formerStatus, SurveyViews.wide(this, 12));
        formerSection.setVisibility(View.GONE);
        page.addView(formerSection, SurveyViews.wide(this, 8));

        // once arrived, this phone is signed out: going back leads to the login, nowhere else
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (arrived) sessionLogout.returnToLogin(activityEmergency.this);
                else if (!running) finish();
            }
        });

        final boolean frozen = getIntent().getBooleanExtra(FROZEN, false);
        if (frozen) {
            // the server this phone is on was the master and an emergency replaced it
            emergencyStatus.setText(R.string.former_frozen_here);
            formerAddress.setText(fonctionUserPreferences.getBaseUrl());
            formerFinal.setVisibility(View.GONE);
            formerFinalHelp.setVisibility(View.VISIBLE);
            formerSection.setVisibility(View.VISIBLE);
        } else {
            AppMigration.emergencyPossible(possible -> {
                if (gone()) return;
                emergencyForm.setVisibility(possible ? View.VISIBLE : View.GONE);
                emergencyStatus.setVisibility(possible ? View.GONE : View.VISIBLE);
            });
        }
        if (!frozen) {
            AppMigration.former(former -> {
                if (gone() || former == null) return;
                formerAddress.setText(former);
                formerSection.setVisibility(View.VISIBLE);
            });
        }
    }

    @NonNull
    private EditText field(int hint, int type) {
        final EditText field = new EditText(this);
        field.setHint(hint);
        field.setInputType(type);
        field.setSingleLine(true);
        return field;
    }

    @NonNull
    private Button choice(int label, @NonNull RuinFlow.Choice choice) {
        final Button button = choice == RuinFlow.Choice.DELETE ? SurveyViews.quietButton(this, label) : SurveyViews.button(this, label);
        button.setOnClickListener(view -> confirmFormer(choice));
        return button;
    }

    // ------------------------------------------------------------------ the emergency

    private void confirmEmergency() {
        final ServerAddress.Result target = ServerAddress.check(address.getText().toString());
        if (!target.valid()) {
            showEmergency(getString(ServerProblemText.of(target.problem())));
            return;
        }
        // an empty address: the new server takes the one of the account copy (and says so when there is none)
        final String chosen = password.getText().toString();
        if (!PasswordRule.accepts(chosen)) {
            showEmergency(getString(R.string.password_rule, PasswordRule.MIN_LENGTH, PasswordRule.SPECIAL));
            return;
        }
        if (!chosen.equals(confirmation.getText().toString())) {
            showEmergency(getString(R.string.migration_passwords_differ));
            return;
        }
        final WaveWindow window = WaveWindow.create(this).title(R.string.emergency_title)
                .message(getString(R.string.emergency_confirm, ServerAddress.authority(target.url())));
        window.action(R.string.emergency_start, WaveWindow.Kind.MAIN, dialog -> {
            dialog.dismiss();
            runEmergency(target.url(), chosen);
        });
        window.action(android.R.string.cancel, WaveWindow.Kind.NEUTRAL, null);
        window.show("urgence : confirmer");
    }

    private void runEmergency(@NonNull String server, @NonNull String chosen) {
        running = true;
        emergencyForm.setVisibility(View.GONE);
        final String typedName = name.getText().toString().strip();
        AppMigration.emergency(server, email.getText().toString().strip(), chosen, typedName.isEmpty() ? null : typedName,
                new EmergencyExodusFlow.Progress() {
                    @Override
                    public void step(@NonNull EmergencyExodusFlow.Step step) {
                        showEmergency(getString(step == EmergencyExodusFlow.Step.OFFER ? R.string.emergency_step_offer
                                : R.string.emergency_step_emergency));
                    }

                    @Override
                    public void failed(@NonNull EmergencyExodusFlow.Step step, @Nullable String reason) {
                        running = false;
                        if (gone()) return;
                        emergencyForm.setVisibility(View.VISIBLE);
                        showEmergency(EmergencyText.emergency(StringSource.of(getResources()), reason));
                    }

                    @Override
                    public void done(@NonNull String server) {
                        running = false;
                        arrived = true;
                        if (gone()) return;
                        showEmergency(getString(R.string.emergency_done, ServerAddress.authority(server)));
                        login.setVisibility(View.VISIBLE);
                    }
                });
        password.setText("");
        confirmation.setText("");
    }

    // ------------------------------------------------------------------ the old master

    private void confirmFormer(@NonNull RuinFlow.Choice choice) {
        final ServerAddress.Result target = ServerAddress.check(formerAddress.getText().toString());
        if (!target.valid()) {
            showFormer(getString(ServerProblemText.of(target.problem())));
            return;
        }
        if (formerEmail.getText().toString().isBlank() || formerPassword.getText().toString().isEmpty()) {
            showFormer(getString(R.string.former_missing));
            return;
        }
        final String host = ServerAddress.authority(target.url());
        final String message = switch (choice) {
            case RETURN -> getString(R.string.former_confirm_return, host);
            case FINAL -> getString(R.string.former_confirm_final, host);
            case DELETE -> getString(R.string.former_confirm_delete, host);
        };
        final WaveWindow window = WaveWindow.create(this).title(R.string.former_title).message(message);
        // leaving the old master for good or deleting the account there cannot be undone: the error colour
        window.action(android.R.string.ok,
                choice == RuinFlow.Choice.RETURN ? WaveWindow.Kind.MAIN : WaveWindow.Kind.DESTRUCTIVE, dialog -> {
                    dialog.dismiss();
                    runFormer(target.url(), choice);
                });
        window.action(android.R.string.cancel, WaveWindow.Kind.NEUTRAL, null);
        window.show("ancien maître : confirmer");
    }

    /**
     * Signs in on the old master by T10-rest (its second factor, browser step and orders on this screen, owner
     * 2026-11-22), then runs the choice in that session.
     */
    private void runFormer(@NonNull String former, @NonNull RuinFlow.Choice choice) {
        running = true;
        formerButtons.setVisibility(View.GONE);
        final String email = formerEmail.getText().toString().strip();
        final String password = formerPassword.getText().toString();
        final String otp = formerOtp.getText().toString().strip();
        final AppMigration.OldMasterSession session = AppMigration.oldMasterSession(former);
        formerPassword.setText("");
        formerOtp.setText("");
        if (!com.project_t48.t8.fragment.RestLoginFlow.ENABLED) {
            choose(session, choice, email, password, otp);
            return;
        }
        showFormer(EmergencyText.step(StringSource.of(getResources()), RuinFlow.Step.LOGIN));
        if (formerLogin != null) formerLogin.stop();
        formerLogin = new com.project_t48.t8.fragment.RestLoginFlow(this, session.rest(),
                new com.project_t48.t8.fragment.RestLoginFlow.Listener() {
                    @Override
                    public void opened() {
                        if (gone()) return;
                        choose(session, choice, email, password, otp);
                    }

                    @Override
                    public void erased() {
                        running = false;
                        if (gone()) return;
                        // a pending erasure order confirmed on the old master: nothing is left there
                        showFormer(getString(R.string.former_done_delete, ServerAddress.authority(session.url())));
                    }

                    @Override
                    public void failed(@Nullable String reason) {
                        running = false;
                        if (gone()) return;
                        formerButtons.setVisibility(View.VISIBLE);
                        showFormer(EmergencyText.former(StringSource.of(getResources()), RuinFlow.Step.LOGIN, reason));
                    }
                });
        formerLogin.start(email, password);
    }

    private void choose(@NonNull AppMigration.OldMasterSession session, @NonNull RuinFlow.Choice choice,
                        @NonNull String email, @NonNull String password, @NonNull String otp) {
        AppMigration.former(session, choice, email, password, otp.isEmpty() ? null : otp, new RuinFlow.Progress() {
                    @Override
                    public void step(@NonNull RuinFlow.Step step) {
                        showFormer(EmergencyText.step(StringSource.of(getResources()), step));
                    }

                    @Override
                    public void failed(@NonNull RuinFlow.Step step, @Nullable String reason) {
                        running = false;
                        if (gone()) return;
                        formerButtons.setVisibility(View.VISIBLE);
                        showFormer(EmergencyText.former(StringSource.of(getResources()), step, reason));
                    }

                    @Override
                    public void done(@NonNull RuinFlow.Choice choice, @NonNull String server) {
                        running = false;
                        if (gone()) return;
                        final String host = ServerAddress.authority(server);
                        showFormer(switch (choice) {
                            case RETURN -> getString(R.string.former_done_return, host);
                            case FINAL -> getString(R.string.former_done_final, host);
                            case DELETE -> getString(R.string.former_done_delete, host);
                        });
                        if (choice == RuinFlow.Choice.RETURN) {
                            arrived = true;
                            login.setVisibility(View.VISIBLE);
                        }
                    }
                });
    }

    @Override
    protected void onDestroy() {
        if (formerLogin != null) formerLogin.stop();
        formerLogin = null;
        super.onDestroy();
    }

    // ------------------------------------------------------------------ underneath

    private boolean gone() {
        return isFinishing() || isDestroyed();
    }

    private void showEmergency(@NonNull String text) {
        if (gone()) return;
        emergencyStatus.setText(text);
        emergencyStatus.setVisibility(View.VISIBLE);
    }

    private void showFormer(@NonNull String text) {
        if (gone()) return;
        formerStatus.setText(text);
        formerStatus.setVisibility(View.VISIBLE);
    }
}
