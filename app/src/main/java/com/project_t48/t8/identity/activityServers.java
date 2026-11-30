package com.project_t48.t8.identity;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.projectt48.T7.vigil.VigilPlace;
import com.project_t48.t8.client.AppAccount;
import com.projectt48.T7.temple.ShrineRules;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.client.MainOrigin;
import com.project_t48.t8.client.sessionLogout;
import com.project_t48.t8.fonction.PasswordRule;
import com.project_t48.t8.fonction.PointsText;
import com.project_t48.t8.fonction.StringSource;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.instances.AppInstances;
import com.project_t48.t8.instances.InstanceChoices;
import com.project_t48.t8.instances.InstanceIdentityView;
import com.project_t48.t8.instances.InstanceProfiles;
import com.project_t48.t8.instances.InstanceText;
import com.project_t48.t8.instances.activityInstanceContent;
import com.project_t48.t8.mesh.MeshHost;
import com.project_t48.t8.settings.ServerAddress;
import com.project_t48.t8.settings.ServerProblemText;
import com.project_t48.t8.survey.SurveyViews;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.projectt48.T7.identity.ExodusFlow;
import com.projectt48.T7.identity.CrossingFlow;
import com.projectt48.T7.identity.NarthexVisit;

/**
 * « Serveurs » (owner, 2026-11-22): the main server and every instance visited, in one screen; touching a server
 * gives its actions ({@link ServerActions}): open its content, read its points again, put it in or out of the
 * favourites, create a group or the account's ephemeral group on it, make it the main server (the move of IDENTITY.md
 * §5.4, the form filled with its address), take it out of the list. Below, « Entrer sur un autre serveur »
 * ({@link CrossingFlow}, a visit that adds a server) and the move to an address not visited. Built in code, apart from
 * the flows: the screens change with the new design, the flows do not.
 */
public class activityServers extends activityBase {

    /** At least the length the login screen asks for. */

    private ScrollView scroll;
    private LinearLayout moveSection;
    private Button moveOther;
    private EditText address;
    private EditText password;
    /** The six-digit code of an account with a second factor, asked by the old server at the leave step. */
    private EditText otp;
    private EditText newPassword;
    private EditText confirmation;
    private LinearLayout form;
    private TextView status;
    private Button retry;
    private Button login;
    private boolean running = false;
    private boolean arrived = false;
    /** A move kept from an earlier attempt: no other move, no visit until it is taken. */
    private boolean pendingMove = false;
    /** The servers: the main one first, then each instance visited. */
    private LinearLayout serverRows;
    /** Why the last visit of a server failed, shown under its row until the next one. */
    private final Map<String, String> instanceProblems = new HashMap<>();
    private List<NarthexVisit> instances = List.of();
    /** The favourites chosen, those that get their stream now, and how many the circle allows. */
    private List<String> favourites = List.of();
    private List<String> liveServers = List.of();
    private int allowedLive = 0;
    /** The visit to another server. */
    private LinearLayout entry;
    private EditText entryAddress;
    private Button entryStart;
    private TextView entryStatus;

    @NonNull
    public static Intent intent(@NonNull Context context) {
        return new Intent(context, activityServers.class);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final LinearLayout page = SurveyViews.page(this);
        scroll = (ScrollView) page.getParent();
        page.addView(SurveyViews.title(this, getString(R.string.servers_title)));
        page.addView(SurveyViews.text(this, getString(R.string.servers_help)), SurveyViews.wide(this, 4));
        serverRows = SurveyViews.column(this);
        page.addView(serverRows, SurveyViews.wide(this, 8));
        final Button refreshAll = SurveyViews.quietButton(this, R.string.instances_refresh_all);
        refreshAll.setOnClickListener(view -> refreshAll());
        page.addView(refreshAll, SurveyViews.wide(this, 4));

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

        moveSection = SurveyViews.column(this);
        moveSection.addView(SurveyViews.title(this, getString(R.string.migration_title)), SurveyViews.wide(this, 20));
        moveSection.addView(SurveyViews.text(this, getString(R.string.migration_help)), SurveyViews.wide(this, 4));
        // the move to a server of the list starts from its row; this one is for an address not visited
        moveOther = SurveyViews.quietButton(this, R.string.servers_move_other);
        moveOther.setOnClickListener(view -> showMoveForm(null));
        moveSection.addView(moveOther, SurveyViews.wide(this, 4));

        form = SurveyViews.column(this);
        form.setVisibility(View.GONE);
        address = field(R.string.migration_address_hint, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        password = field(R.string.migration_password_hint, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        otp = field(R.string.migration_otp_hint, InputType.TYPE_CLASS_NUMBER);
        newPassword = field(R.string.migration_new_password_hint, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        confirmation = field(R.string.migration_confirmation_hint, InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        form.addView(address, SurveyViews.wide(this, 12));
        form.addView(password, SurveyViews.wide(this, 12));
        form.addView(otp, SurveyViews.wide(this, 12));
        form.addView(newPassword, SurveyViews.wide(this, 12));
        form.addView(confirmation, SurveyViews.wide(this, 8));
        final Button start = SurveyViews.button(this, R.string.migration_start);
        start.setOnClickListener(view -> begin());
        form.addView(start, SurveyViews.wide(this, 12));
        moveSection.addView(form, SurveyViews.wide(this, 8));

        status = SurveyViews.text(this, "");
        status.setVisibility(View.GONE);
        moveSection.addView(status, SurveyViews.wide(this, 12));

        retry = SurveyViews.button(this, R.string.migration_finish);
        retry.setVisibility(View.GONE);
        retry.setOnClickListener(view -> finishKept());
        moveSection.addView(retry, SurveyViews.wide(this, 8));

        login = SurveyViews.button(this, R.string.migration_login);
        login.setVisibility(View.GONE);
        login.setOnClickListener(view -> sessionLogout.returnToLogin(this));
        moveSection.addView(login, SurveyViews.wide(this, 8));
        page.addView(moveSection, SurveyViews.wide(this, 8));

        // the main server no longer answers: the emergency migration, and the old master's choices later (§5.7)
        final Button emergency = SurveyViews.quietButton(this, R.string.servers_emergency);
        emergency.setOnClickListener(view -> {
            if (!running && !arrived) startActivity(activityEmergency.intent(this, false));
        });
        page.addView(emergency, SurveyViews.wide(this, 20));

        // once arrived, this phone is signed out of the old server: going back leads to the login, nowhere else
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (arrived) {
                    sessionLogout.returnToLogin(activityServers.this);
                } else if (!running) {
                    finish();
                }
            }
        });

        showServers();
        AppMigration.instances(this::showInstances);
        AppMigration.masterPoints(points -> showServers());
        readFavourites();

        // a move kept from an earlier attempt: only the last step is left, to that server
        AppMigration.pending(move -> {
            if (move == null || gone()) return;
            pendingMove = true;
            form.setVisibility(View.GONE);
            moveOther.setVisibility(View.GONE);
            // the account is leaving this server: no visit from it until the move is taken
            entry.setVisibility(View.GONE);
            show(getString(R.string.migration_kept, ServerAddress.authority(move.server())));
            retry.setVisibility(View.VISIBLE);
            showServers();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // a group created or a favourite changed from another screen
        if (serverRows != null) readFavourites();
    }

    @NonNull
    private EditText field(int hint, int type) {
        final EditText field = new EditText(this);
        field.setHint(hint);
        field.setInputType(type);
        field.setSingleLine(true);
        return field;
    }

    // ------------------------------------------------------------------ the servers

    private void showInstances(@NonNull List<NarthexVisit> known) {
        instances = known;
        showServers();
    }

    /** The main server first, with the points it knows, then each instance visited; each row opens its actions. */
    private void showServers() {
        if (gone()) return;
        serverRows.removeAllViews();
        serverRows.addView(mainRow());
        if (instances.isEmpty()) {
            serverRows.addView(SurveyViews.text(this, getString(R.string.instances_none)), SurveyViews.wide(this, 8));
        } else {
            // what the circle allows in real time; every other instance is read on demand
            serverRows.addView(SurveyViews.text(this, InstanceText.allowance(StringSource.of(getResources()),
                    favourites.size(), allowedLive)), SurveyViews.wide(this, 8));
        }
        for (NarthexVisit instance : instances) {
            serverRows.addView(instanceRow(instance), SurveyViews.wide(this, 8));
        }
    }

    @NonNull
    private View mainRow() {
        final LinearLayout row = row();
        final String here = ServerAddress.authority(fonctionUserPreferences.getBaseUrl());
        // the main server's identity as its card gave it (HiF beta-61): logo, name, description
        final String mainAddress = MainOrigin.address();
        final String mainName = InstanceProfiles.name(mainAddress);
        final String title = getString(R.string.instances_master, mainName.isEmpty() ? here : mainName + " (" + here + ")");
        row.addView(InstanceIdentityView.of(this, mainAddress, title));
        final StringBuilder text = new StringBuilder(PointsText.format(getResources(), (float) AppAccount.state().points()));
        // the public address its administration set, when the address typed is another way to reach it
        final MainOrigin.Read origin = MainOrigin.known();
        if (MainOrigin.differs(origin, fonctionUserPreferences.getBaseUrl())) {
            text.append('\n').append(getString(R.string.instances_master_origin, InstanceChoices.label(origin.origin())));
        }
        if (MeshHost.holds(this, "")) text.append('\n').append(getString(R.string.servers_mesh_here));
        if (com.project_t48.t8.client.ServerMaintenance.active()) {
            text.append('\n').append(getString(R.string.servers_in_maintenance));
        }
        row.addView(SurveyViews.text(this, text.toString()));
        row.setOnClickListener(view -> actions("", title, true));
        return row;
    }

    @NonNull
    private View instanceRow(@NonNull NarthexVisit instance) {
        final LinearLayout row = row();
        final String server = instance.server();
        final String name = InstanceProfiles.name(server);
        final String host = ServerAddress.authority(server);
        final String title = name.isEmpty() ? host : name + " (" + host + ")";
        row.addView(InstanceIdentityView.of(this, server, title));
        final StringBuilder text = new StringBuilder(instance.points() == null
                ? getString(R.string.instances_points_unknown)
                : PointsText.format(getResources(), instance.points().floatValue()));
        if (instance.circle() != null && !instance.circle().isEmpty()) {
            text.append('\n').append(getString(R.string.entry_circle, instance.circle()));
        }
        text.append('\n').append(getString(R.string.instances_seen, SurveyViews.date(instance.seenAt())));
        if (ShrineRules.chosen(favourites, server)) text.append('\n').append(getString(R.string.servers_favourite_mark));
        if (MeshHost.holds(this, server)) text.append('\n').append(getString(R.string.servers_mesh_here));
        if (com.project_t48.t8.client.ServerMaintenance.active(server)) {
            text.append('\n').append(getString(R.string.servers_in_maintenance));
        }
        final String problem = instanceProblems.get(server);
        if (problem != null) text.append('\n').append(problem);
        row.addView(SurveyViews.text(this, text.toString()));
        row.setOnClickListener(view -> actions(server, title, false));
        return row;
    }

    /** A row that answers the touch, as a list item. */
    @NonNull
    private LinearLayout row() {
        final LinearLayout row = SurveyViews.column(this);
        final TypedValue ripple = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground, ripple, true);
        row.setBackgroundResource(ripple.resourceId);
        row.setClickable(true);
        row.setFocusable(true);
        final int padding = SurveyViews.dp(this, 8);
        row.setPadding(padding, padding, padding, padding);
        return row;
    }

    /** The actions of one server, as a list; each one runs on that server. */
    private void actions(@NonNull String server, @NonNull String title, boolean main) {
        if (running || arrived) return;
        final List<ServerActions.Action> offered = ServerActions.of(main, ShrineRules.chosen(favourites, server),
                pendingMove, MeshHost.holds(this, server));
        // a bottom panel of choices (part 1 of HiF INTERFACE-V2-PARTIES.md); taking a server out of the list is the
        // destructive one
        final com.project_t48.t8.design.WaveWindow sheet = com.project_t48.t8.design.WaveWindow.sheet(this).title(title);
        for (ServerActions.Action action : offered) {
            sheet.action(ServerActions.label(action), action == ServerActions.Action.DELETE
                    ? com.project_t48.t8.design.WaveWindow.Kind.DESTRUCTIVE
                    : com.project_t48.t8.design.WaveWindow.Kind.NEUTRAL, shown -> {
                shown.dismiss();
                run(action, server, title);
            });
        }
        sheet.action(android.R.string.cancel, com.project_t48.t8.design.WaveWindow.Kind.NEUTRAL, null);
        sheet.show("serveurs : actions");
    }

    private void run(@NonNull ServerActions.Action action, @NonNull String server, @NonNull String title) {
        switch (action) {
            case OPEN:
                startActivity(activityInstanceContent.intent(this, server));
                break;
            case REFRESH:
                if (server.isEmpty()) AppMigration.masterPoints(points -> showServers());
                else refresh(server);
                break;
            case FAVOURITE_ADD:
                toggleFavourite(server);
                break;
            case FAVOURITE_REMOVE:
                // the ephemeral group held there stays reachable: it is left or deleted first
                MeshHost.release(this, server, free -> {
                    if (gone()) return;
                    if (free) toggleFavourite(server);
                    else say(getString(R.string.servers_mesh_held_here));
                });
                break;
            case CREATE_GROUP:
                startActivity(activityServerAction.intent(this, server, activityServerAction.GROUP));
                break;
            case CREATE_EPHEMERAL:
            case OPEN_EPHEMERAL:
                ephemeral(server);
                break;
            case MAKE_MAIN:
                confirm(R.string.migration_title, getString(R.string.servers_make_main_confirm, title),
                        R.string.servers_make_main_yes, WaveWindow.Kind.MAIN, () -> showMoveForm(server),
                        "serveurs : devenir le principal");
                break;
            case DELETE:
                confirm(R.string.servers_action_delete, getString(R.string.servers_delete_confirm, title),
                        R.string.servers_delete_yes, WaveWindow.Kind.DESTRUCTIVE, () -> delete(server),
                        "serveurs : retirer de la liste");
                break;
        }
    }

    /**
     * The account's ephemeral group on {@code server}: one for the whole account (owner, 2026-11-22). Its signals go by
     * the stream of that server: the main server or a favourite that has its stream.
     */
    private void ephemeral(@NonNull String server) {
        if (!server.isEmpty() && !ShrineRules.chosen(liveServers, server)) {
            final WaveWindow window = WaveWindow.create(this).title(R.string.servers_action_ephemeral)
                    .message(R.string.servers_ephemeral_needs_favourite);
            window.action(android.R.string.ok, WaveWindow.Kind.NEUTRAL, null);
            window.show("serveurs : groupe éphémère, favori nécessaire");
            return;
        }
        MeshHost.moveTo(this, server, place -> {
            if (gone()) return;
            if (place != VigilPlace.ELSEWHERE) {
                startActivity(activityServerAction.intent(this, server, activityServerAction.EPHEMERAL));
                showServers();
                return;
            }
            final String current = MeshHost.chosen(this);
            final String where = current.isEmpty() ? getString(R.string.servers_main_server)
                    : InstanceIdentityView.title(current);
            confirm(R.string.servers_action_ephemeral, getString(R.string.servers_ephemeral_elsewhere, where),
                    R.string.servers_ephemeral_open_current, WaveWindow.Kind.MAIN, () -> startActivity(
                            activityServerAction.intent(this, current, activityServerAction.EPHEMERAL)),
                    "serveurs : groupe éphémère ailleurs");
        });
    }

    /** A question of this screen: its answer, then « Annuler ». */
    private void confirm(@StringRes int title, @NonNull CharSequence message, @StringRes int yes,
                         @NonNull WaveWindow.Kind kind, @NonNull Runnable then, @NonNull String what) {
        final WaveWindow window = WaveWindow.create(this).title(title).message(message);
        window.action(yes, kind, dialog -> {
            dialog.dismiss();
            then.run();
        });
        window.action(android.R.string.cancel, WaveWindow.Kind.NEUTRAL, null);
        window.show(what);
    }

    /** Takes a server out of the list (its visit, its favourite, a move kept to it). */
    private void delete(@NonNull String server) {
        MeshHost.release(this, server, free -> {
            if (gone()) return;
            if (!free) {
                say(getString(R.string.servers_mesh_held_here));
                return;
            }
            AppInstances.forget(server);
            AppInstances.dropFavourite(server);
            instanceProblems.remove(server);
            AppMigration.forget(server, this::showInstances);
            readFavourites();
        });
    }

    /** « Temps réel (favori) »: possible while the circle allows one more; dropping one is always possible. */
    private void toggleFavourite(@NonNull String server) {
        final boolean chosen = ShrineRules.chosen(favourites, server);
        if (!chosen && !ShrineRules.canAdd(favourites, allowedLive)) {
            say(getString(allowedLive <= 0 ? R.string.instances_live_none : R.string.instances_live_full));
            return;
        }
        AppInstances.toggleFavourite(server, next -> {
            if (gone()) return;
            if (next.size() == favourites.size()) say(getString(R.string.instances_live_full));
            readFavourites();
        });
    }

    /** The favourites, those with a stream, and what the circle allows, read off the main thread. */
    private void readFavourites() {
        new Thread(() -> {
            final List<String> chosen = AppInstances.favourites();
            final List<String> live = AppInstances.live();
            final int allowed = AppInstances.allowed();
            T8Context.getHandler().post(() -> {
                favourites = chosen;
                liveServers = live;
                allowedLive = allowed;
                showServers();
            });
        }, "t8-favourites").start();
    }

    /** Visits one instance again: its points there are read anew. */
    private void refresh(@NonNull String server) {
        AppMigration.enter(server, new CrossingFlow.Progress() {
            @Override
            public void step(@NonNull CrossingFlow.Step step) {
            }

            @Override
            public void failed(@NonNull CrossingFlow.Step step, @Nullable String reason) {
                if (gone()) return;
                instanceProblems.put(server, EntryText.refusal(StringSource.of(getResources()), step, reason));
                showServers();
            }

            @Override
            public void done(@NonNull CrossingFlow.Visit visit) {
                if (gone()) return;
                instanceProblems.remove(server);
                AppMigration.instances(activityServers.this::showInstances);
            }
        });
    }

    /** The points here, then each instance in turn: one server at a time, in order. */
    private void refreshAll() {
        AppMigration.masterPoints(points -> showServers());
        for (NarthexVisit instance : instances) refresh(instance.server());
    }

    // ------------------------------------------------------------------ the visit to another server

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
        AppMigration.enter(target.url(), new CrossingFlow.Progress() {
            @Override
            public void step(@NonNull CrossingFlow.Step step) {
                if (gone()) return;
                showEntry(EntryText.step(StringSource.of(getResources()), step));
            }

            @Override
            public void failed(@NonNull CrossingFlow.Step step, @Nullable String reason) {
                if (gone()) return;
                entryStart.setEnabled(true);
                showEntry(EntryText.refusal(StringSource.of(getResources()), step, reason));
            }

            @Override
            public void done(@NonNull CrossingFlow.Visit visit) {
                if (gone()) return;
                entryStart.setEnabled(true);
                showEntry(EntryText.visit(StringSource.of(getResources()), visit));
                AppMigration.instances(activityServers.this::showInstances);
            }
        });
    }

    private void showEntry(@NonNull String text) {
        entryStatus.setText(text);
        entryStatus.setVisibility(View.VISIBLE);
    }

    // ------------------------------------------------------------------ the move to another main server

    /** Shows the form of the move, filled with {@code server} when the move starts from its row. */
    private void showMoveForm(@Nullable String server) {
        if (pendingMove || running) return;
        address.setText(server == null ? "" : server);
        form.setVisibility(View.VISIBLE);
        moveOther.setVisibility(View.GONE);
        (server == null ? address : password).requestFocus();
        scroll.post(() -> scroll.smoothScrollTo(0, moveSection.getTop()));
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
        if (!PasswordRule.accepts(chosen)) {
            show(getString(R.string.password_rule, PasswordRule.MIN_LENGTH, PasswordRule.SPECIAL));
            return;
        }
        if (!chosen.equals(confirmation.getText().toString())) {
            show(getString(R.string.migration_passwords_differ));
            return;
        }
        running = true;
        form.setVisibility(View.GONE);
        entry.setVisibility(View.GONE);
        final String code = otp.getText().toString().strip();
        AppMigration.start(target.url(), current, code.isEmpty() ? null : code, chosen, progress());
        // the passwords leave the screen: they are in the flow's hands only
        password.setText("");
        otp.setText("");
        newPassword.setText("");
        confirmation.setText("");
    }

    private void finishKept() {
        running = true;
        retry.setVisibility(View.GONE);
        AppMigration.finishPending(progress());
    }

    @NonNull
    private ExodusFlow.Progress progress() {
        return new ExodusFlow.Progress() {
            @Override
            public void step(@NonNull ExodusFlow.Step step) {
                if (gone()) return;
                show(MigrationText.step(StringSource.of(getResources()), step));
            }

            @Override
            public void failed(@NonNull ExodusFlow.Step step, @Nullable String reason) {
                running = false;
                if (gone()) return;
                show(MigrationText.refusal(StringSource.of(getResources()), step, reason));
                if (step == ExodusFlow.Step.COMPLETE) {
                    // the old server let the account go: only the last step is tried again, never the form
                    pendingMove = true;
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

    private void say(@NonNull String text) {
        fonctionSnackBarService.make(this, text, Snackbar.LENGTH_LONG).show();
    }
}
