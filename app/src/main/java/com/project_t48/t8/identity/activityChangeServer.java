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
 * its main server, in one go — T8 carries the documents and the code between the two servers. Below it, « Entrer sur
 * un autre serveur » ({@link EntryFlow}, IDENTITY.md §5.2): a visit to a secondary, nothing left open. The one screen
 * of the operations between servers (owner, 2026-11-16), run one at a time. Built in code, apart from the flows: the
 * screens change with the new design, the flows do not.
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
    /** The instances visited, with the account's points on each. */
    private LinearLayout instanceRows;
    private Button refreshAll;
    /** Why the last visit of a server failed, shown under its row until the next one. */
    private final java.util.Map<String, String> instanceProblems = new java.util.HashMap<>();
    private java.util.List<KnownInstance> instances = java.util.List.of();
    /** The favourite instances (real time), and how many the circle allows. */
    private java.util.List<String> favourites = java.util.List.of();
    private int allowedLive = 0;
    /** The visit to another server. */
    private LinearLayout entry;
    private EditText entryAddress;
    private Button entryStart;
    private TextView entryStatus;

    @NonNull
    public static Intent intent(@NonNull Context context) {
        return new Intent(context, activityChangeServer.class);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final LinearLayout page = SurveyViews.page(this);
        page.addView(SurveyViews.title(this, getString(R.string.instances_title)));
        page.addView(SurveyViews.text(this, getString(R.string.instances_help)), SurveyViews.wide(this, 4));
        instanceRows = SurveyViews.column(this);
        page.addView(instanceRows, SurveyViews.wide(this, 8));
        refreshAll = SurveyViews.quietButton(this, R.string.instances_refresh_all);
        refreshAll.setOnClickListener(view -> refreshAll());
        page.addView(refreshAll, SurveyViews.wide(this, 4));

        page.addView(SurveyViews.title(this, getString(R.string.migration_title)), SurveyViews.wide(this, 20));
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

        entry = SurveyViews.column(this);
        entry.addView(SurveyViews.title(this, getString(R.string.entry_title)), SurveyViews.wide(this, 16));
        entry.addView(SurveyViews.text(this, getString(R.string.entry_help)), SurveyViews.wide(this, 4));
        entryAddress = field(R.string.entry_address_hint, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        entry.addView(entryAddress, SurveyViews.wide(this, 12));
        entryStart = SurveyViews.button(this, R.string.entry_start);
        entryStart.setOnClickListener(view -> visit());
        entry.addView(entryStart, SurveyViews.wide(this, 8));
        entryStatus = SurveyViews.text(this, "");
        entryStatus.setVisibility(View.GONE);
        entry.addView(entryStatus, SurveyViews.wide(this, 8));
        page.addView(entry, SurveyViews.wide(this, 8));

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

        showInstances();
        AppMigration.instances(this::showInstances);
        AppMigration.masterPoints(points -> showInstances());
        readFavourites();

        // a move kept from an earlier attempt: only the last step is left, to that server
        AppMigration.pending(move -> {
            if (move == null || isFinishing() || isDestroyed()) return;
            form.setVisibility(View.GONE);
            // the account is leaving this server: no visit from it until the move is taken
            entry.setVisibility(View.GONE);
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
        entry.setVisibility(View.GONE);
        AppMigration.start(target.url(), current, chosen, progress());
        // the passwords leave the screen: they are in the flow's hands only
        password.setText("");
        newPassword.setText("");
        confirmation.setText("");
    }

    /** Checks the address, then visits the other server. */
    private void visit() {
        final ServerAddress.Result target = ServerAddress.check(entryAddress.getText().toString());
        if (!target.valid()) {
            showEntry(getString(ServerProblemText.of(target.problem())));
            return;
        }
        if (target.url().equals(fonctionUserPreferences.getBaseUrl())) {
            showEntry(getString(R.string.entry_refused_self));
            return;
        }
        entryStart.setEnabled(false);
        AppMigration.enter(target.url(), new EntryFlow.Progress() {
            @Override
            public void step(@NonNull EntryFlow.Step step) {
                if (gone()) return;
                showEntry(EntryText.step(StringSource.of(getResources()), step));
            }

            @Override
            public void failed(@NonNull EntryFlow.Step step, @Nullable String reason) {
                if (gone()) return;
                entryStart.setEnabled(true);
                showEntry(EntryText.refusal(StringSource.of(getResources()), step, reason));
            }

            @Override
            public void done(@NonNull EntryFlow.Visit visit) {
                if (gone()) return;
                entryStart.setEnabled(true);
                showEntry(EntryText.visit(StringSource.of(getResources()), visit));
                AppMigration.instances(activityChangeServer.this::showInstances);
            }
        });
    }

    // ------------------------------------------------------------------ the instances visited

    private void showInstances(@NonNull java.util.List<KnownInstance> known) {
        instances = known;
        showInstances();
    }

    /** The server this phone is on first, with the points it knows, then each instance visited. */
    private void showInstances() {
        if (gone()) return;
        instanceRows.removeAllViews();
        final String here = ServerAddress.authority(fonctionUserPreferences.getBaseUrl());
        // the main server's identity as its card gave it (HiF beta-61): logo, name, description
        final String mainAddress = com.project_t48.t8.client.MainOrigin.address();
        final String mainName = com.project_t48.t8.instances.InstanceProfiles.name(mainAddress);
        instanceRows.addView(com.project_t48.t8.instances.InstanceIdentityView.of(this, mainAddress,
                getString(R.string.instances_master, mainName.isEmpty() ? here : mainName + " (" + here + ")")));
        // the public address its administration set, when the address typed is another way to reach it
        final com.project_t48.t8.client.MainOrigin.Read origin = com.project_t48.t8.client.MainOrigin.known();
        if (com.project_t48.t8.client.MainOrigin.differs(origin, fonctionUserPreferences.getBaseUrl())) {
            instanceRows.addView(SurveyViews.text(this, getString(R.string.instances_master_origin,
                    com.project_t48.t8.instances.InstanceChoices.label(origin.origin()))));
        }
        instanceRows.addView(SurveyViews.text(this,
                com.project_t48.t8.fonction.PointsText.format(getResources(), fonctionUserPreferences.getPoints())));
        if (instances.isEmpty()) {
            instanceRows.addView(SurveyViews.text(this, getString(R.string.instances_none)), SurveyViews.wide(this, 8));
        } else {
            // what the circle allows in real time; every other instance is read on demand
            instanceRows.addView(SurveyViews.text(this, com.project_t48.t8.instances.InstanceText.allowance(
                    StringSource.of(getResources()), favourites.size(), allowedLive)), SurveyViews.wide(this, 8));
        }
        for (KnownInstance instance : instances) {
            final String server = instance.server();
            final String name = com.project_t48.t8.instances.InstanceProfiles.name(server);
            final String host = ServerAddress.authority(server);
            instanceRows.addView(com.project_t48.t8.instances.InstanceIdentityView.of(this, server,
                    name.isEmpty() ? host : name + " (" + host + ")"), SurveyViews.wide(this, 12));
            final StringBuilder text = new StringBuilder(instance.points() == null
                    ? getString(R.string.instances_points_unknown)
                    : com.project_t48.t8.fonction.PointsText.format(getResources(), instance.points().floatValue()));
            if (instance.circle() != null && !instance.circle().isEmpty()) {
                text.append('\n').append(getString(R.string.entry_circle, instance.circle()));
            }
            text.append('\n').append(getString(R.string.instances_seen, SurveyViews.date(instance.seenAt())));
            final String problem = instanceProblems.get(server);
            if (problem != null) text.append('\n').append(problem);
            instanceRows.addView(SurveyViews.text(this, text.toString()));
            final LinearLayout actions = new LinearLayout(this);
            actions.setOrientation(LinearLayout.HORIZONTAL);
            final Button refresh = SurveyViews.quietButton(this, R.string.instances_refresh);
            refresh.setOnClickListener(view -> refresh(server));
            final Button remove = SurveyViews.quietButton(this, R.string.instances_remove);
            remove.setOnClickListener(view -> {
                com.project_t48.t8.instances.AppInstances.forget(server);
                com.project_t48.t8.instances.AppInstances.dropFavourite(server);
                AppMigration.forget(server, this::showInstances);
                readFavourites();
            });
            final Button open = SurveyViews.quietButton(this, R.string.instances_open);
            open.setOnClickListener(view -> startActivity(
                    com.project_t48.t8.instances.activityInstanceContent.intent(this, server)));
            actions.addView(open);
            actions.addView(refresh);
            actions.addView(remove);
            instanceRows.addView(actions);
            instanceRows.addView(favouriteToggle(server));
        }
    }

    /** The favourites and what the circle allows, read off the main thread. */
    private void readFavourites() {
        new Thread(() -> {
            final java.util.List<String> chosen = com.project_t48.t8.instances.AppInstances.favourites();
            final int allowed = com.project_t48.t8.instances.AppInstances.allowed();
            com.project_t48.t8.T8Context.getHandler().post(() -> {
                favourites = chosen;
                allowedLive = allowed;
                showInstances();
            });
        }, "t8-favourites").start();
    }

    /** « Temps réel (favori) »: possible while the circle allows one more; dropping one is always possible. */
    @NonNull
    private android.widget.CheckBox favouriteToggle(@NonNull String server) {
        final android.widget.CheckBox toggle = new android.widget.CheckBox(this);
        toggle.setText(R.string.instances_favourite);
        final boolean chosen = com.project_t48.t8.instances.Favourites.chosen(favourites, server);
        toggle.setChecked(chosen);
        toggle.setEnabled(chosen || com.project_t48.t8.instances.Favourites.canAdd(favourites, allowedLive));
        toggle.setOnClickListener(view -> {
            toggle.setEnabled(false);
            com.project_t48.t8.instances.AppInstances.toggleFavourite(server, next -> {
                if (gone()) return;
                if (next.size() == favourites.size()) showEntry(getString(R.string.instances_live_full));
                favourites = next;
                showInstances();
            });
        });
        return toggle;
    }

    /** Visits one instance again: its points there are read anew. */
    private void refresh(@NonNull String server) {
        AppMigration.enter(server, new EntryFlow.Progress() {
            @Override
            public void step(@NonNull EntryFlow.Step step) {
            }

            @Override
            public void failed(@NonNull EntryFlow.Step step, @Nullable String reason) {
                if (gone()) return;
                instanceProblems.put(server, EntryText.refusal(StringSource.of(getResources()), step, reason));
                showInstances();
            }

            @Override
            public void done(@NonNull EntryFlow.Visit visit) {
                if (gone()) return;
                instanceProblems.remove(server);
                AppMigration.instances(activityChangeServer.this::showInstances);
            }
        });
    }

    /** The points here, then each instance in turn: one server at a time, in order. */
    private void refreshAll() {
        AppMigration.masterPoints(points -> showInstances());
        for (KnownInstance instance : instances) refresh(instance.server());
    }

    private void showEntry(@NonNull String text) {
        entryStatus.setText(text);
        entryStatus.setVisibility(View.VISIBLE);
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
                    entry.setVisibility(View.VISIBLE);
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
