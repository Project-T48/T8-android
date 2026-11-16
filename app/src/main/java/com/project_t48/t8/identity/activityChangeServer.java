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
import com.project_t48.t8.fonction.StringSource;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.settings.ServerAddress;
import com.project_t48.t8.settings.ServerProblemText;
import com.project_t48.t8.survey.SurveyViews;

/**
 * « Changer de serveur » (owner, 2026-11-16; HiF IDENTITY.md §5.4): the account moves to another HiF, which becomes
 * its main server, in one go — T8 carries the documents and the code between the two servers. Built in code, apart
 * from the flow ({@link MigrationFlow}): the screens change with the new design, the flow does not.
 */
public class activityChangeServer extends activityBase {

    /** At least the length the login screen asks for. */
    private static final int MIN_PASSWORD = 8;

    private EditText address;
    private EditText password;
    private EditText newPassword;
    private EditText confirmation;
    private LinearLayout form;
    private Button start;
    private TextView status;
    private Button retry;
    private Button login;
    private boolean running = false;
    private boolean arrived = false;

    @NonNull
    public static Intent intent(@NonNull Context context) {
        return new Intent(context, activityChangeServer.class);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final LinearLayout page = SurveyViews.page(this);
        page.addView(SurveyViews.title(this, getString(R.string.migration_title)));
        page.addView(SurveyViews.text(this, getString(R.string.migration_help)), SurveyViews.wide(this, 4));

        form = SurveyViews.column(this);
        address = field(R.string.migration_address_hint, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        password = field(R.string.migration_password_hint, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        newPassword = field(R.string.migration_new_password_hint, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        confirmation = field(R.string.migration_confirmation_hint, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        form.addView(address, SurveyViews.wide(this, 12));
        form.addView(password, SurveyViews.wide(this, 12));
        form.addView(newPassword, SurveyViews.wide(this, 12));
        form.addView(confirmation, SurveyViews.wide(this, 8));
        start = SurveyViews.button(this, R.string.migration_start);
        start.setOnClickListener(view -> begin());
        form.addView(start, SurveyViews.wide(this, 12));
        page.addView(form, SurveyViews.wide(this, 8));

        status = SurveyViews.text(this, "");
        status.setVisibility(View.GONE);
        page.addView(status, SurveyViews.wide(this, 12));

        retry = SurveyViews.button(this, R.string.migration_finish);
        retry.setVisibility(View.GONE);
        retry.setOnClickListener(view -> finishKept());
        page.addView(retry, SurveyViews.wide(this, 8));

        login = SurveyViews.button(this, R.string.migration_login);
        login.setVisibility(View.GONE);
        login.setOnClickListener(view -> sessionLogout.returnToLogin(this));
        page.addView(login, SurveyViews.wide(this, 8));

        // once arrived, this phone is signed out of the old server: going back leads to the login, nowhere else
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (arrived) {
                    sessionLogout.returnToLogin(activityChangeServer.this);
                } else if (!running) {
                    finish();
                }
            }
        });

        // a move kept from an earlier attempt: only the last step is left, to that server
        AppMigration.pending(move -> {
            if (move == null || isFinishing() || isDestroyed()) return;
            form.setVisibility(View.GONE);
            show(getString(R.string.migration_kept, ServerAddress.authority(move.server())));
            retry.setVisibility(View.VISIBLE);
        });
    }

    @NonNull
    private EditText field(int hint, int type) {
        final EditText field = new EditText(this);
        field.setHint(hint);
        field.setInputType(type);
        field.setSingleLine(true);
        return field;
    }

    /** Checks what was typed, then runs the six steps. */
    private void begin() {
        final ServerAddress.Result target = ServerAddress.check(address.getText().toString());
        if (!target.valid()) {
            show(getString(ServerProblemText.of(target.problem())));
            return;
        }
        if (target.url().equals(fonctionUserPreferences.getBaseUrl())) {
            show(getString(R.string.migration_refused_self));
            return;
        }
        final String current = password.getText().toString();
        final String chosen = newPassword.getText().toString();
        if (current.isEmpty()) {
            show(getString(R.string.migration_missing_password));
            return;
        }
        if (chosen.length() < MIN_PASSWORD) {
            show(getString(R.string.migration_short_password, MIN_PASSWORD));
            return;
        }
        if (!chosen.equals(confirmation.getText().toString())) {
            show(getString(R.string.migration_passwords_differ));
            return;
        }
        running = true;
        form.setVisibility(View.GONE);
        AppMigration.start(target.url(), current, chosen, progress());
        // the passwords leave the screen: they are in the flow's hands only
        password.setText("");
        newPassword.setText("");
        confirmation.setText("");
    }

    private void finishKept() {
        running = true;
        retry.setVisibility(View.GONE);
        AppMigration.finishPending(progress());
    }

    @NonNull
    private MigrationFlow.Progress progress() {
        return new MigrationFlow.Progress() {
            @Override
            public void step(@NonNull MigrationFlow.Step step) {
                if (gone()) return;
                show(MigrationText.step(StringSource.of(getResources()), step));
            }

            @Override
            public void failed(@NonNull MigrationFlow.Step step, @Nullable String reason) {
                running = false;
                if (gone()) return;
                show(MigrationText.refusal(StringSource.of(getResources()), step, reason));
                if (step == MigrationFlow.Step.COMPLETE) {
                    // the old server let the account go: only the last step is tried again, never the form
                    retry.setVisibility(View.VISIBLE);
                } else {
                    form.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void done(@NonNull String server) {
                running = false;
                arrived = true;
                if (gone()) return;
                show(getString(R.string.migration_done, ServerAddress.authority(server)));
                login.setVisibility(View.VISIBLE);
            }
        };
    }

    private boolean gone() {
        return isFinishing() || isDestroyed();
    }

    private void show(@NonNull String text) {
        status.setText(text);
        status.setVisibility(View.VISIBLE);
    }
}
