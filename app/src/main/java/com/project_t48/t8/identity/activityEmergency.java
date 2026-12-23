package com.project_t48.t8.identity;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.client.sessionLogout;
import com.project_t48.t8.design.ActionButton;
import com.project_t48.t8.design.Backdrop;
import com.project_t48.t8.design.EdgeField;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.StepList;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.PasswordRule;
import com.project_t48.t8.fonction.StringSource;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.fragment.RestLoginFlow;
import com.projectt48.T7.net.ServerAddress;
import com.project_t48.t8.settings.ServerProblemText;
import com.projectt48.T7.identity.EmergencyExodusFlow;
import com.projectt48.T7.identity.RuinFlow;

import java.util.Arrays;

/**
 * The main server no longer answers, or an emergency replaced it (HiF IDENTITY.md §5.7; owner, 2026-11-22): the
 * emergency migration to another server, then the choices on the old master once it answers again (return, final
 * copy, deletion).
 *
 * <p>v2 (HiF INTERFACE-V2-PARTIES.md, part 9; owner, 2026-12-01: « Cartes + étapes cochées »): on the page of the web,
 * the emergency in a glass card (T9 fields, « Passer en urgence », its two steps as T9's timeline, what happened in a
 * micro-card), the old master in another (T9 fields, « Revenir » first, the final copy, « Tout effacer » in red, the
 * steps of the choice made). The flows do not change.
 */
public class activityEmergency extends activityBase {

    private static final String FROZEN = "frozen";

    private View emergencyForm;
    private EditText address;
    private EditText email;
    private EditText name;
    private EditText password;
    private EditText confirmation;
    private StepList emergencySteps;
    private TextView emergencyStatus;

    private View formerCard;
    private EditText formerAddress;
    private EditText formerEmail;
    private EditText formerPassword;
    private EditText formerOtp;
    private View formerChoices;
    private StepList formerSteps;
    private TextView formerStatus;

    private Button login;
    /** The T10-rest login on the old master, stopped if the screen goes. */
    @Nullable
    private RestLoginFlow formerLogin;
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
        Backdrop.install(this,this.getWindow().getDecorView(), true);
        setContentView(R.layout.activity_emergency);
        final Look look = Look.of(this);
        findViewById(R.id.emergency_title).setBackground(look.micro(true));

        // ---- the emergency migration
        findViewById(R.id.emergency_card).setBackground(look.card(false));
        emergencyForm = findViewById(R.id.emergency_form);
        ((TextView) findViewById(R.id.emergency_help)).setTextColor(look.color(R.color.v2_text_secondary));
        address = findViewById(R.id.emergency_address);
        email = findViewById(R.id.emergency_email);
        name = findViewById(R.id.emergency_name);
        password = findViewById(R.id.emergency_password);
        confirmation = findViewById(R.id.emergency_confirmation);
        for (EditText field : new EditText[]{address, email, name, password, confirmation}) EdgeField.dress(field);
        final Button start = findViewById(R.id.emergency_start);
        ActionButton.dress(start, WaveWindow.Kind.MAIN);
        start.setOnClickListener(view -> confirmEmergency());
        emergencySteps = findViewById(R.id.emergency_steps);
        emergencyStatus = findViewById(R.id.emergency_status);
        emergencyStatus.setBackground(look.micro(false));
        login = findViewById(R.id.emergency_login);
        ActionButton.dress(login, WaveWindow.Kind.MAIN);
        login.setOnClickListener(view -> sessionLogout.returnToLogin(this));

        // ---- the old master
        formerCard = findViewById(R.id.former_card);
        formerCard.setBackground(look.card(false));
        ((TextView) findViewById(R.id.former_help)).setTextColor(look.color(R.color.v2_text_secondary));
        formerAddress = findViewById(R.id.former_address);
        formerEmail = findViewById(R.id.former_email);
        formerPassword = findViewById(R.id.former_password);
        formerOtp = findViewById(R.id.former_otp);
        for (EditText field : new EditText[]{formerAddress, formerEmail, formerPassword, formerOtp}) EdgeField.dress(field);
        formerChoices = findViewById(R.id.former_choices);
        choice(R.id.former_return, RuinFlow.Choice.RETURN, WaveWindow.Kind.MAIN);
        final Button formerFinal = choice(R.id.former_final, RuinFlow.Choice.FINAL, WaveWindow.Kind.NEUTRAL);
        final TextView formerFinalHelp = findViewById(R.id.former_final_help);
        formerFinalHelp.setBackground(look.micro(false));
        // deleting everything on the old master cannot be undone: the error colour
        choice(R.id.former_delete, RuinFlow.Choice.DELETE, WaveWindow.Kind.DESTRUCTIVE);
        formerSteps = findViewById(R.id.former_steps);
        formerStatus = findViewById(R.id.former_status);
        formerStatus.setBackground(look.micro(false));

        // once arrived, this phone is signed out: going back leads to the login, nowhere else
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (arrived) sessionLogout.returnToLogin(activityEmergency.this);
                else if (!running) finish();
            }
        });

        if (getIntent().getBooleanExtra(FROZEN, false)) {
            // the server this phone is on was the master and an emergency replaced it
            showEmergency(getString(R.string.former_frozen_here));
            formerAddress.setText(fonctionUserPreferences.getBaseUrl());
            // the final copy goes to the new master through this phone's session: only from there
            formerFinal.setVisibility(View.GONE);
            formerFinalHelp.setVisibility(View.VISIBLE);
            formerCard.setVisibility(View.VISIBLE);
        } else {
            AppMigration.emergencyPossible(possible -> {
                if (gone()) return;
                emergencyForm.setVisibility(possible ? View.VISIBLE : View.GONE);
                if (!possible) showEmergency(getString(R.string.emergency_impossible));
            });
            AppMigration.former(former -> {
                if (gone() || former == null) return;
                formerAddress.setText(former);
                formerCard.setVisibility(View.VISIBLE);
            });
        }
    }

    @NonNull
    private Button choice(int id, @NonNull RuinFlow.Choice choice, @NonNull WaveWindow.Kind kind) {
        final Button button = findViewById(id);
        ActionButton.dress(button, kind);
        button.setOnClickListener(view -> confirmFormer(choice));
        return button;
    }

    // ------------------------------------------------------------------ the emergency

    private void confirmEmergency() {
        final ServerAddress.Result target = ServerAddress.check(address.getText().toString());
        EdgeField.invalid(address, !target.valid());
        if (!target.valid()) {
            showEmergency(getString(ServerProblemText.of(target.problem())));
            return;
        }
        // an empty address: the new server takes the one of the account copy (and says so when there is none)
        final String chosen = password.getText().toString();
        EdgeField.invalid(password, !PasswordRule.accepts(chosen));
        if (!PasswordRule.accepts(chosen)) {
            showEmergency(getString(R.string.password_rule, PasswordRule.MIN_LENGTH, PasswordRule.SPECIAL));
            return;
        }
        final boolean same = chosen.equals(confirmation.getText().toString());
        EdgeField.invalid(confirmation, !same);
        if (!same) {
            showEmergency(getString(R.string.migration_passwords_differ));
            return;
        }
        emergencyStatus.setVisibility(View.GONE);
        final WaveWindow window = WaveWindow.create(this).title(R.string.emergency_title)
                .message(getString(R.string.emergency_confirm, ServerAddress.authority(target.url())));
        window.action(R.string.emergency_start, WaveWindow.Kind.MAIN, dialog -> {
            dialog.dismiss();
            runEmergency(target.url(), email.getText().toString().strip(), name.getText().toString().strip(), chosen, false);
        });
        window.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
        window.show("urgence : confirmer");
    }

    private void runEmergency(@NonNull String server, @NonNull String typedEmail, @NonNull String typedName, @NonNull String chosen,
                              boolean acceptExclusion) {
        running = true;
        emergencyForm.setVisibility(View.GONE);
        emergencyStatus.setVisibility(View.GONE);
        emergencySteps.steps(Arrays.asList(getResources().getStringArray(R.array.emergency_steps)));
        emergencySteps.setVisibility(View.VISIBLE);
        AppMigration.emergency(server, typedEmail, chosen, typedName.isEmpty() ? null : typedName, acceptExclusion,
                new EmergencyExodusFlow.Progress() {
                    @Override
                    public void step(@NonNull EmergencyExodusFlow.Step step) {
                        if (gone()) return;
                        emergencySteps.at(step.ordinal(), getString(step == EmergencyExodusFlow.Step.OFFER
                                ? R.string.emergency_step_offer : R.string.emergency_step_emergency));
                    }

                    @Override
                    public void failed(@NonNull EmergencyExodusFlow.Step step, @Nullable String reason) {
                        running = false;
                        if (gone()) return;
                        emergencySteps.failed(step.ordinal(), EmergencyText.emergency(StringSource.of(getResources()),
                                reason));
                        emergencyForm.setVisibility(View.VISIBLE);
                        ExclusionAgreement.ask(activityEmergency.this, reason, ServerAddress.authority(server),
                                () -> runEmergency(server, typedEmail, typedName, chosen, true));
                    }

                    @Override
                    public void done(@NonNull String server) {
                        running = false;
                        arrived = true;
                        if (gone()) return;
                        emergencySteps.finished();
                        showEmergency(getString(R.string.emergency_done, ServerAddress.authority(server)));
                        login.setVisibility(View.VISIBLE);
                    }
                });
        // the passwords leave the screen: they are in the flow's hands only
        password.setText("");
        confirmation.setText("");
    }

    // ------------------------------------------------------------------ the old master

    private void confirmFormer(@NonNull RuinFlow.Choice choice) {
        if (running || arrived) return;
        final ServerAddress.Result target = ServerAddress.check(formerAddress.getText().toString());
        EdgeField.invalid(formerAddress, !target.valid());
        if (!target.valid()) {
            showFormer(getString(ServerProblemText.of(target.problem())));
            return;
        }
        final boolean noEmail = formerEmail.getText().toString().isBlank();
        final boolean noPassword = formerPassword.getText().toString().isEmpty();
        EdgeField.invalid(formerEmail, noEmail);
        EdgeField.invalid(formerPassword, noPassword);
        if (noEmail || noPassword) {
            showFormer(getString(R.string.former_missing));
            return;
        }
        formerStatus.setVisibility(View.GONE);
        final String host = ServerAddress.authority(target.url());
        final String message = switch (choice) {
            case RETURN -> getString(R.string.former_confirm_return, host);
            case FINAL -> getString(R.string.former_confirm_final, host);
            case DELETE -> getString(R.string.former_confirm_delete, host);
        };
        @StringRes final int label = switch (choice) {
            case RETURN -> R.string.former_return;
            case FINAL -> R.string.former_final;
            case DELETE -> R.string.former_delete;
        };
        final WaveWindow window = WaveWindow.create(this).title(R.string.former_title).message(message);
        // leaving the old master for good or deleting the account there cannot be undone: the error colour
        window.action(label, choice == RuinFlow.Choice.RETURN ? WaveWindow.Kind.MAIN : WaveWindow.Kind.DESTRUCTIVE,
                dialog -> {
                    dialog.dismiss();
                    runFormer(target.url(), choice);
                });
        window.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
        window.show("ancien maître : confirmer");
    }

    /**
     * Signs in on the old master by T10-rest (its second factor, browser step and orders on this screen, owner
     * 2026-11-22), then runs the choice in that session.
     */
    private void runFormer(@NonNull String former, @NonNull RuinFlow.Choice choice) {
        running = true;
        formerChoices.setVisibility(View.GONE);
        formerStatus.setVisibility(View.GONE);
        formerSteps.steps(Arrays.asList(getResources().getStringArray(EmergencyText.steps(choice))));
        formerSteps.setVisibility(View.VISIBLE);
        final String email = formerEmail.getText().toString().strip();
        final String password = formerPassword.getText().toString();
        final String otp = formerOtp.getText().toString().strip();
        final AppMigration.OldMasterSession session = AppMigration.oldMasterSession(former);
        formerPassword.setText("");
        formerOtp.setText("");
        if (!RestLoginFlow.ENABLED) {
            choose(session, choice, email, password, otp);
            return;
        }
        formerStep(RuinFlow.Step.LOGIN);
        if (formerLogin != null) formerLogin.stop();
        formerLogin = new RestLoginFlow(this, session.rest(), new RestLoginFlow.Listener() {
            @Override
            public void opened() {
                if (gone()) return;
                choose(session, choice, email, password, otp);
            }

            @Override
            public void erased() {
                running = false;
                if (gone()) return;
                // a pending erasure order confirmed on the old master: nothing is left there, no step to run
                formerSteps.setVisibility(View.GONE);
                showFormer(getString(R.string.former_done_delete, ServerAddress.authority(session.url())));
            }

            @Override
            public void failed(@Nullable String reason) {
                running = false;
                if (gone()) return;
                formerFailed(RuinFlow.Step.LOGIN, reason);
            }
        });
        formerLogin.start(email, password);
    }

    private void choose(@NonNull AppMigration.OldMasterSession session, @NonNull RuinFlow.Choice choice,
                        @NonNull String email, @NonNull String password, @NonNull String otp) {
        AppMigration.former(session, choice, email, password, otp.isEmpty() ? null : otp, new RuinFlow.Progress() {
            @Override
            public void step(@NonNull RuinFlow.Step step) {
                if (gone()) return;
                formerStep(step);
            }

            @Override
            public void failed(@NonNull RuinFlow.Step step, @Nullable String reason) {
                running = false;
                if (gone()) return;
                formerFailed(step, reason);
            }

            @Override
            public void done(@NonNull RuinFlow.Choice choice, @NonNull String server) {
                running = false;
                if (gone()) return;
                formerSteps.finished();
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

    private void formerStep(@NonNull RuinFlow.Step step) {
        formerSteps.at(EmergencyText.position(step), EmergencyText.step(StringSource.of(getResources()), step));
    }

    /** The step that failed says why; the choices come back. */
    private void formerFailed(@NonNull RuinFlow.Step step, @Nullable String reason) {
        formerSteps.failed(EmergencyText.position(step), EmergencyText.former(StringSource.of(getResources()), step,
                reason));
        formerChoices.setVisibility(View.VISIBLE);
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
