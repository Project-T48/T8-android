package com.project_t48.t8.identity;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.design.ActionButton;
import com.project_t48.t8.design.Backdrop;
import com.project_t48.t8.design.EdgeField;
import com.project_t48.t8.design.FoldCard;
import com.project_t48.t8.design.GlassViews;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.StepList;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.projectt48.T7.vigil.VigilPlace;
import com.project_t48.t8.client.AppAccount;
import com.projectt48.T7.temple.ShrineRules;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.widget.NestedScrollView;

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
import com.projectt48.T7.net.ServerAddress;
import com.project_t48.t8.settings.ServerProblemText;
import com.project_t48.t8.survey.SurveyViews;

import java.util.ArrayList;
import java.util.Arrays;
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
 * ({@link CrossingFlow}, a visit that adds a server) and the move to an address not visited.
 *
 * <p>v2 (HiF INTERFACE-V2-PARTIES.md, part 9; owner, 2026-12-01: « Cartes + puces », « Cartes + étapes cochées »): on
 * the page of the web, a glass card per server (its logo round, its name, its host in a micro-card, chips: Principal,
 * points, circle, Favori, Vigil ici, En maintenance; a problem in red); the visit and the move each in a card that
 * unfolds, their T9 fields, their steps as T9's timeline ({@link StepList}). The flows do not change.
 */
public class activityServers extends activityBase {

    private NestedScrollView scroll;
    private View moveCard;
    private View moveBody;
    private ImageView moveChevron;
    private LinearLayout moveForm;
    private EditText address;
    private EditText password;
    /** The six-digit code of an account with a second factor, asked by the old server at the leave step. */
    private EditText otp;
    private EditText newPassword;
    private EditText confirmation;
    private StepList moveSteps;
    private TextView status;
    private Button retry;
    private Button login;
    private boolean running = false;
    private boolean arrived = false;
    /** A move kept from an earlier attempt: no other move, no visit until it is taken. */
    private boolean pendingMove = false;
    /** The servers: the main one first, then each instance visited. */
    private LinearLayout serverRows;
    private TextView allowance;
    /** Why the last visit of a server failed, shown under its card until the next one. */
    private final Map<String, String> instanceProblems = new HashMap<>();
    private List<NarthexVisit> instances = List.of();
    /** The favourites chosen, those that get their stream now, and how many the circle allows. */
    private List<String> favourites = List.of();
    private List<String> liveServers = List.of();
    private int allowedLive = 0;
    /** The visit to another server. */
    private View entryCard;
    private View entryBody;
    private ImageView entryChevron;
    private EditText entryAddress;
    private Button entryStart;
    private StepList entrySteps;
    private TextView entryStatus;

    @NonNull
    public static Intent intent(@NonNull Context context) {
        return new Intent(context, activityServers.class);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Backdrop.install(this,this.getWindow().getDecorView(), true);
        setContentView(R.layout.activity_servers);
        final Look look = Look.of(this);
        findViewById(R.id.servers_title).setBackground(look.micro(true));
        ((TextView) findViewById(R.id.servers_help)).setTextColor(look.color(R.color.v2_text_secondary));
        scroll = findViewById(R.id.servers_scroll);
        serverRows = findViewById(R.id.servers_list);
        allowance = findViewById(R.id.servers_allowance);
        allowance.setBackground(look.micro(false));
        final Button refreshAll = findViewById(R.id.servers_refresh_all);
        ActionButton.dress(refreshAll, WaveWindow.Kind.NEUTRAL);
        refreshAll.setOnClickListener(view -> refreshAll());

        // ---- the visit to another server
        entryCard = findViewById(R.id.servers_card_entry);
        entryCard.setBackground(look.card(false));
        entryBody = findViewById(R.id.servers_entry_body);
        entryChevron = findViewById(R.id.servers_entry_chevron);
        FoldCard.wire(findViewById(R.id.servers_entry_header), entryBody, entryChevron, false);
        entryAddress = findViewById(R.id.servers_entry_address);
        EdgeField.dress(entryAddress);
        entryStart = findViewById(R.id.servers_entry_start);
        ActionButton.dress(entryStart, WaveWindow.Kind.MAIN);
        entryStart.setOnClickListener(view -> visit());
        entrySteps = findViewById(R.id.servers_entry_steps);
        entryStatus = findViewById(R.id.servers_entry_status);
        entryStatus.setBackground(look.micro(false));

        // ---- the move to another main server
        moveCard = findViewById(R.id.servers_card_move);
        moveCard.setBackground(look.card(false));
        moveBody = findViewById(R.id.servers_move_body);
        moveChevron = findViewById(R.id.servers_move_chevron);
        FoldCard.wire(findViewById(R.id.servers_move_header), moveBody, moveChevron, false);
        moveForm = findViewById(R.id.servers_move_form);
        address = findViewById(R.id.servers_move_address);
        password = findViewById(R.id.servers_move_password);
        otp = findViewById(R.id.servers_move_otp);
        newPassword = findViewById(R.id.servers_move_new_password);
        confirmation = findViewById(R.id.servers_move_confirmation);
        for (EditText field : new EditText[]{address, password, otp, newPassword, confirmation}) EdgeField.dress(field);
        final Button start = findViewById(R.id.servers_move_start);
        ActionButton.dress(start, WaveWindow.Kind.MAIN);
        start.setOnClickListener(view -> begin());
        moveSteps = findViewById(R.id.servers_move_steps);
        status = findViewById(R.id.servers_move_status);
        status.setBackground(look.micro(false));
        retry = findViewById(R.id.servers_move_retry);
        ActionButton.dress(retry, WaveWindow.Kind.MAIN);
        retry.setOnClickListener(view -> finishKept());
        login = findViewById(R.id.servers_move_login);
        ActionButton.dress(login, WaveWindow.Kind.MAIN);
        login.setOnClickListener(view -> sessionLogout.returnToLogin(this));

        // the main server no longer answers: the emergency migration, and the old master's choices later (§5.7)
        final Button emergency = findViewById(R.id.servers_emergency);
        ActionButton.dress(emergency, WaveWindow.Kind.NEUTRAL);
        emergency.setOnClickListener(view -> {
            if (!running && !arrived) startActivity(activityEmergency.intent(this, false));
        });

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

        // a move or a receipt kept from an earlier attempt: only what is left is asked, to that server (review of
        // 2026-12-08: the form is never shown again, its fields would not be read)
        AppMigration.pending(kept -> {
            if (kept == null || gone()) return;
            pendingMove = true;
            moveForm.setVisibility(View.GONE);
            unfold(moveBody, moveChevron, true);
            // the account is leaving this server: no visit from it until the move is taken
            entryCard.setVisibility(View.GONE);
            show(getString(R.string.migration_kept, ServerAddress.authority(kept)));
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

    // ------------------------------------------------------------------ the cards that unfold

    private void unfold(@NonNull View body, @NonNull ImageView chevron, boolean open) {
        FoldCard.set((View) chevron.getParent(), body, chevron, open);
    }

    // ------------------------------------------------------------------ the servers

    private void showInstances(@NonNull List<NarthexVisit> known) {
        instances = known;
        showServers();
    }

    /** The main server first, with the points it knows, then each instance visited; each card opens its actions. */
    private void showServers() {
        if (gone()) return;
        serverRows.removeAllViews();
        serverRows.addView(mainCard(), GlassViews.wide(this, R.dimen.v2_space_s));
        if (instances.isEmpty()) {
            allowance.setText(R.string.instances_none);
        } else {
            // what the circle allows in real time; every other instance is read on demand
            allowance.setText(InstanceText.allowance(StringSource.of(getResources()), favourites.size(), allowedLive));
        }
        allowance.setVisibility(View.VISIBLE);
        for (NarthexVisit instance : instances) {
            serverRows.addView(instanceCard(instance), GlassViews.wide(this, R.dimen.v2_space_s));
        }
    }

    @NonNull
    private View mainCard() {
        final LinearLayout card = GlassViews.card(this, true);
        final String here = ServerAddress.authority(fonctionUserPreferences.getBaseUrl());
        // the main server's identity as its card gave it (HiF beta-61): logo, name, description
        final String mainAddress = MainOrigin.address();
        final String mainName = InstanceProfiles.name(mainAddress);
        final String title = getString(R.string.instances_master, mainName.isEmpty() ? here : mainName + " (" + here + ")");
        card.addView(InstanceIdentityView.of(this, mainAddress, mainName.isEmpty() ? here : mainName,
                mainName.isEmpty() ? null : here));
        final List<String> chips = new ArrayList<>();
        chips.add(getString(R.string.servers_chip_main));
        chips.add(PointsText.format(getResources(), (float) AppAccount.state().points()));
        if (MeshHost.holds(this, "")) chips.add(getString(R.string.servers_chip_mesh));
        if (com.project_t48.t8.client.ServerMaintenance.active()) chips.add(getString(R.string.servers_chip_maintenance));
        addChips(card, chips);
        // the public address its administration set, when the address typed is another way to reach it
        final MainOrigin.Read origin = MainOrigin.known();
        if (MainOrigin.differs(origin, fonctionUserPreferences.getBaseUrl())) {
            card.addView(line(getString(R.string.instances_master_origin, InstanceChoices.label(origin.origin())),
                    R.color.v2_text_secondary), GlassViews.wide(this, R.dimen.v2_space_s));
        }
        card.setOnClickListener(view -> actions("", title, true));
        return card;
    }

    @NonNull
    private View instanceCard(@NonNull NarthexVisit instance) {
        final LinearLayout card = GlassViews.card(this, true);
        final String server = instance.server();
        final String name = InstanceProfiles.name(server);
        final String host = ServerAddress.authority(server);
        final String title = name.isEmpty() ? host : name + " (" + host + ")";
        card.addView(InstanceIdentityView.of(this, server, name.isEmpty() ? host : name, name.isEmpty() ? null : host));
        final List<String> chips = new ArrayList<>();
        chips.add(instance.points() == null ? getString(R.string.instances_points_unknown)
                : PointsText.format(getResources(), instance.points().floatValue()));
        if (instance.circle() != null && !instance.circle().isEmpty()) {
            chips.add(getString(R.string.entry_circle, instance.circle()));
        }
        if (ShrineRules.chosen(favourites, server)) chips.add(getString(R.string.servers_chip_favourite));
        if (MeshHost.holds(this, server)) chips.add(getString(R.string.servers_chip_mesh));
        if (com.project_t48.t8.client.ServerMaintenance.active(server)) {
            chips.add(getString(R.string.servers_chip_maintenance));
        }
        addChips(card, chips);
        card.addView(line(getString(R.string.instances_seen, SurveyViews.date(instance.seenAt())),
                R.color.v2_text_secondary), GlassViews.wide(this, R.dimen.v2_space_s));
        final String problem = instanceProblems.get(server);
        if (problem != null) card.addView(line(problem, R.color.v2_error), GlassViews.wide(this, R.dimen.v2_space_xs));
        card.setOnClickListener(view -> actions(server, title, false));
        return card;
    }

    private void addChips(@NonNull LinearLayout card, @NonNull List<String> chips) {
        final ChipGroup group = GlassViews.chips(this, chips);
        if (group != null) card.addView(group, GlassViews.wide(this, R.dimen.v2_space_s));
    }

    @NonNull
    private TextView line(@NonNull String text, int color) {
        final TextView view = GlassViews.text(this, R.style.TextAppearance_T8_V2_Small, text);
        view.setTextColor(Look.of(this).color(color));
        return view;
    }

    /** The actions of one server, as a list; each one runs on that server. */
    private void actions(@NonNull String server, @NonNull String title, boolean main) {
        if (running || arrived) return;
        final List<ServerActions.Action> offered = ServerActions.of(main, ShrineRules.chosen(favourites, server),
                pendingMove, MeshHost.holds(this, server));
        // a bottom panel of choices (part 1 of HiF INTERFACE-V2-PARTIES.md); taking a server out of the list is the
        // destructive one
        final WaveWindow sheet = WaveWindow.sheet(this).title(title);
        for (ServerActions.Action action : offered) {
            sheet.action(ServerActions.label(action), action == ServerActions.Action.DELETE
                    ? WaveWindow.Kind.DESTRUCTIVE : WaveWindow.Kind.NEUTRAL, shown -> {
                shown.dismiss();
                run(action, server, title);
            });
        }
        sheet.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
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
        window.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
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

    /** Checks the address, then visits the other server, its steps as T9's timeline. */
    private void visit() {
        final ServerAddress.Result target = ServerAddress.check(entryAddress.getText().toString());
        EdgeField.invalid(entryAddress, !target.valid());
        if (!target.valid()) {
            showEntry(getString(ServerProblemText.of(target.problem())));
            return;
        }
        if (target.url().equals(fonctionUserPreferences.getBaseUrl())) {
            showEntry(getString(R.string.entry_refused_self));
            return;
        }
        entryStart.setEnabled(false);
        entryStatus.setVisibility(View.GONE);
        entrySteps.steps(Arrays.asList(getResources().getStringArray(R.array.entry_steps)));
        entrySteps.setVisibility(View.VISIBLE);
        AppMigration.enter(target.url(), new CrossingFlow.Progress() {
            @Override
            public void step(@NonNull CrossingFlow.Step step) {
                if (gone()) return;
                entrySteps.at(step.ordinal(), EntryText.step(StringSource.of(getResources()), step));
            }

            @Override
            public void failed(@NonNull CrossingFlow.Step step, @Nullable String reason) {
                if (gone()) return;
                entryStart.setEnabled(true);
                entrySteps.failed(step.ordinal(), EntryText.refusal(StringSource.of(getResources()), step, reason));
            }

            @Override
            public void done(@NonNull CrossingFlow.Visit visit) {
                if (gone()) return;
                entryStart.setEnabled(true);
                entrySteps.finished();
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

    /** Unfolds the move, filled with {@code server} when the move starts from its card. */
    private void showMoveForm(@Nullable String server) {
        if (pendingMove || running) return;
        address.setText(server == null ? "" : server);
        moveForm.setVisibility(View.VISIBLE);
        unfold(moveBody, moveChevron, true);
        (server == null ? address : password).requestFocus();
        scroll.post(() -> scroll.smoothScrollTo(0, moveCard.getTop()));
    }

    /** Checks what was typed, then runs the six steps. */
    private void begin() {
        final ServerAddress.Result target = ServerAddress.check(address.getText().toString());
        EdgeField.invalid(address, !target.valid());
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
        EdgeField.invalid(password, current.isEmpty());
        if (current.isEmpty()) {
            show(getString(R.string.migration_missing_password));
            return;
        }
        EdgeField.invalid(newPassword, !PasswordRule.accepts(chosen));
        if (!PasswordRule.accepts(chosen)) {
            show(getString(R.string.password_rule, PasswordRule.MIN_LENGTH, PasswordRule.SPECIAL));
            return;
        }
        final boolean same = chosen.equals(confirmation.getText().toString());
        EdgeField.invalid(confirmation, !same);
        if (!same) {
            show(getString(R.string.migration_passwords_differ));
            return;
        }
        startSteps();
        final String code = otp.getText().toString().strip();
        final String otpTyped = code.isEmpty() ? null : code;
        AppMigration.start(target.url(), current, otpTyped, chosen, false,
                progress(reason -> ExclusionAgreement.ask(this, reason, ServerAddress.authority(target.url()), () -> {
                    startSteps();
                    AppMigration.start(target.url(), current, otpTyped, chosen, true, progress(refused -> false));
                })));
        // the passwords leave the screen: they are in the flow's hands only
        password.setText("");
        otp.setText("");
        newPassword.setText("");
        confirmation.setText("");
    }

    /** The six steps in place of the form. */
    private void startSteps() {
        running = true;
        moveForm.setVisibility(View.GONE);
        entryCard.setVisibility(View.GONE);
        status.setVisibility(View.GONE);
        moveSteps.steps(Arrays.asList(getResources().getStringArray(R.array.migration_steps)));
        moveSteps.setVisibility(View.VISIBLE);
    }

    private void finishKept() {
        running = true;
        retry.setVisibility(View.GONE);
        status.setVisibility(View.GONE);
        moveSteps.steps(Arrays.asList(getResources().getStringArray(R.array.migration_steps)));
        moveSteps.setVisibility(View.VISIBLE);
        AppMigration.finishPending(progress(reason -> false));
    }

    /** @param asked does this refusal ask the account something, a window over the screen? */
    @NonNull
    private ExodusFlow.Progress progress(@NonNull java.util.function.Predicate<String> asked) {
        return new ExodusFlow.Progress() {
            @Override
            public void step(@NonNull ExodusFlow.Step step) {
                if (gone()) return;
                moveSteps.at(step.ordinal(), MigrationText.step(StringSource.of(getResources()), step));
            }

            @Override
            public void failed(@NonNull ExodusFlow.Step step, @Nullable String reason) {
                running = false;
                if (gone()) return;
                moveSteps.failed(step.ordinal(), MigrationText.refusal(StringSource.of(getResources()), step, reason));
                asked.test(reason);
                if (step == ExodusFlow.Step.COMPLETE) {
                    // the old server let the account go: only the last step is tried again, never the form
                    keptOnly();
                } else if (step == ExodusFlow.Step.MOVE) {
                    // the receipt stays kept unless the old server refused it for good (review of 2026-12-08)
                    AppMigration.pending(kept -> {
                        if (gone()) return;
                        if (kept != null) keptOnly();
                        else formAgain();
                    });
                } else {
                    formAgain();
                }
            }

            private void keptOnly() {
                pendingMove = true;
                retry.setVisibility(View.VISIBLE);
            }

            private void formAgain() {
                moveForm.setVisibility(View.VISIBLE);
                entryCard.setVisibility(View.VISIBLE);
            }

            @Override
            public void done(@NonNull String server) {
                running = false;
                arrived = true;
                if (gone()) return;
                moveSteps.finished();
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
