package com.project_t48.t8.activity;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.alerts.AlertsFragment;
import com.project_t48.t8.alerts.AppAlertInbox;
import com.project_t48.t8.alerts.AppErrors;
import com.project_t48.t8.client.sessionLogout;
import com.project_t48.t8.design.Backdrop;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionSecureDataForSQL;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUser;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.fragment.fragmentGroup;
import com.project_t48.t8.fragment.fragmentTimeline;
import com.project_t48.t8.fragment.fragmentUser;
import com.project_t48.t8.interfaces.interfaceUpdateActivity;
import com.project_t48.t8.newgroup.NewGroupFragment;
import com.project_t48.t8.session.ChatSession;
import com.project_t48.t8.settings.SettingsFragment;
import com.project_t48.t8.shell.BackPressRule;
import com.project_t48.t8.shell.MainNavigation;
import com.project_t48.t8.shell.MainNavigation.Tab;
import com.project_t48.t8.shell.MainTabs;
import com.project_t48.t8.shell.MeFragment;
import com.project_t48.t8.shell.ServerStatusPoller;
import com.project_t48.t8.shell.ServiceStatePill;
import com.project_t48.t8.shell.SystemBars;
import com.project_t48.t8.webSocket.webSocketHiF;
import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelUserUpdate;
import com.projectt48.T7.herald.HeraldInbox;

/**
 * The main screen (HiF INTERFACE-V2-PARTIES.md, part 3; owner, 2026-11-30): on the web page background, a top bar
 * (the title in a pill, « + » on the groups, the service state pill) and four tabs at the bottom — « Groupes », « Fil
 * », « Alertes », « Moi » — in place of the drawer. It only wires the pieces of the {@code shell} package: the
 * navigation ({@link MainNavigation}), the tab bar ({@link MainTabs}), the pill ({@link ServiceStatePill}), « Moi »
 * ({@link MeFragment}), the server polling.
 */
public class activitySecond extends activityBase implements
        interfaceUpdateActivity, fonctionSecureDataForSQL.displayError, MeFragment.Host {

    /** What a rotation keeps: the tab, the open page, its title. */
    private static final String STATE_NAVIGATION = "t8.navigation";
    private static final String STATE_TITLE = "t8.title";

    /**
     * The chat session of the process, which the screen reads for reports.
     */
    private final ChatSession session = T8Context.session();
    /** Where the screen is: a tab, at its root or on one of its pages. */
    private final MainNavigation navigation = new MainNavigation();
    private MainTabs tabs;
    /** The state pill of the global service, in the top bar (G3). */
    private ServiceStatePill statePill;
    private TextView title;
    private View add;
    /** The title shown now (the tab's name, or the page's). */
    @StringRes
    private int shownTitle = R.string.tab_groups;
    /**
     * The instant (monotonic clock) of the last back press announced by the « appuyez encore » message.
     */
    private long lastBackPress = BackPressRule.NEVER;

    /**
     * Updates the state pill of the global service. Called by the stream when it opens and at each announced end
     * ({@code error} says which one).
     *
     * @param error the end reason announced by the stream, or {@code null}
     */
    @Override
    public void checkServiceGlobal(@Nullable enumWs error) {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            if (statePill != null) statePill.show(error);
        });
    }

    /**
     * Applies a profile change received from the stream: the header of « Moi », then the displayed profile.
     */
    @Override
    public void updateUserInApp(@NonNull modelUserUpdate userUpdate) {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final Fragment f = shown();
            if (f instanceof MeFragment me) me.onUserUpdate(userUpdate);
            if (f instanceof fragmentUser user) user.notifyUserChange(userUpdate);
        });
    }

    /**
     * The user's circles have changed (AD-143): if the profile or « Moi » is displayed, it reads the circle again.
     * Coming from the stream thread, the work moves to the display thread, and is lost if the screen is already
     * closed; a screen opened later reads the preferences again anyway.
     */
    @Override
    public void notifyCircleChange() {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) return;
            final Fragment f = shown();
            // the points were read with the rights: the header shows them with the new circle
            if (f instanceof MeFragment me) me.refreshCircle();
            if (f instanceof fragmentUser user) user.notifyCircleChange();
        });
    }

    @Nullable
    private Fragment shown() {
        return getSupportFragmentManager().findFragmentById(R.id.content_frame);
    }

    /**
     * The main screen keeps clear of the system bars itself (RS-34): see {@code SystemBars}.
     */
    @Override
    protected boolean drawsBehindSystemBars() {
        return true;
    }

    /** The tab of the alerts follows the alerts and the errors not seen yet while the screen is shown. */
    private final HeraldInbox.Listener alertCount = this::showUnreadAlerts;
    private final Runnable errorCount = this::showUnreadAlerts;
    /** The tab of the ephemeral group follows the group while the screen is shown. */
    private final com.project_t48.t8.mesh.MeshHost.Observer ephemeralTab = this::showEphemeralTab;

    @Override
    protected void onStart() {
        super.onStart();
        com.project_t48.t8.client.UndergroundMove.resume(this);
        final HeraldInbox inbox = AppAlertInbox.get();
        inbox.addListener(alertCount);
        AppErrors.get().addListener(errorCount);
        // the file may hold what the stream filed while the screen was away, or belong to the account now open
        inbox.refresh();
        showUnreadAlerts();
        com.project_t48.t8.mesh.MeshHost.observe(ephemeralTab);
        showEphemeralTab();
        if (statePill != null) statePill.start();
    }

    @Override
    protected void onStop() {
        AppAlertInbox.get().removeListener(alertCount);
        AppErrors.get().removeListener(errorCount);
        com.project_t48.t8.mesh.MeshHost.forget(ephemeralTab);
        if (statePill != null) statePill.stop();
        super.onStop();
    }

    /**
     * The tab of the ephemeral group: on the bar while the account holds it, gone otherwise (owner, 2026-12-06). Gone
     * while shown, the screen goes back to the groups; made from « + », the group shown becomes its tab.
     */
    private void showEphemeralTab() {
        if (tabs == null) return;
        final boolean held = com.project_t48.t8.mesh.MeshHost.held(this);
        // invitations waiting show the tab too, with their count (owner, 2026-12-07); since the section of four pages
        // the tab is there whenever the server offers the ephemeral groups (owner, 2026-12-08: « Toujours »)
        final int waiting = com.project_t48.t8.mesh.MeshHost.invitations();
        final boolean tab = held || waiting > 0 || com.project_t48.t8.fonction.InstanceContents.meshOffered(this);
        tabs.ephemeral(tab, waiting);
        final boolean showsEphemeral = shown() instanceof com.project_t48.t8.mesh.MeshSectionFragment;
        if (navigation.leavesEphemeral(tab)) {
            showRoot(Tab.GROUPS);
        } else if (navigation.entersEphemeral(held, showsEphemeral)) {
            navigation.root(Tab.EPHEMERAL);
            header(MainTabs.name(Tab.EPHEMERAL));
        }
    }

    private void showUnreadAlerts() {
        // the errors are told on any thread
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            if (tabs != null) tabs.unread(AppAlertInbox.get().unread() + AppErrors.get().unread());
        });
    }

    @Override
    protected void onPause() {
        super.onPause();
        // a dialog does not stay on top of another application; the base also closes it on destruction
        dismissDialog();
    }

    @Override
    protected void onDestroy() {
        // only if the listener is still ours: a recreated activity attaches before the old one is destroyed
        webSocketHiF.detachListenerForActivity(this);
        super.onDestroy();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        // the attachment lived in the constructor, which the system may call without ever creating the screen
        webSocketHiF.attachListenerForActivity(this);
        setContentView(R.layout.activity_second_panel);
        final View root = findViewById(R.id.layoutSecondPanel);
        // the page of the web, its bubbles still (they drift on the entry screens only: owner, 2026-11-30)
        Backdrop.install(this,this.getWindow().getDecorView(), false);
        // the content keeps clear of the bars, the cutout and the keyboard; the tabs hide while the keyboard is open
        SystemBars.padContent(root, root, findViewById(R.id.main_tabs));

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                handleBackPressed();
            }
        });

        // the screen is built at once: the opening animation is only an effect, and if it did not finish (activity
        // paused) the tabs never came to exist
        buildScreen();

        // the group list is only set on first creation: after a rotation or a switch to dark mode, the system
        // restores the displayed screen (settings, profile...), which the list must not replace
        if (savedInstanceState == null) {
            // the purchases tab when the bubble asked for it (G8)
            if (!openAsked(getIntent())) showRoot(Tab.GROUPS);
        } else {
            navigation.restore(savedInstanceState.getInt(STATE_NAVIGATION, 0));
            header(savedInstanceState.getInt(STATE_TITLE, MainTabs.name(navigation.tab())));
        }

        // the account in a tier is told which one, and until when; the one that just came out of the 13th circle too
        fonctionUser.checkReportUserActual(this, session.reports().find(fonctionUserPreferences.getIdUserCurrent()), true);
        if (com.project_t48.t8.client.UndergroundMove.takeCameOut()) {
            com.project_t48.t8.fonction.SafeDialog.show(new fonctionT8Dialog(this)
                    .popupInfo(getString(R.string.underground_left_title), getString(R.string.underground_left_text), false));
        }

        new fonctionModificationInterface(this, this).playCircleAnimation(root, new ColorDrawable(Color.TRANSPARENT),
                null, true, true, () -> {
                });
        // the server polling follows the life of the screen: it starts at onResume, stops at onPause
        getLifecycle().addObserver(new ServerStatusPoller(this, new ServerStatusPoller.Listener() {
            @Override
            public void onTick() {
                // HiF never announces a change of points without a change of circle (a vote, a reward): read them
                // here, then show them (defect D1 of the tests of 2026-11-23)
                final android.content.Context app = getApplicationContext();
                final String idUser = fonctionUserPreferences.getIdUserCurrent();
                com.project_t48.t8.client.t8Call.run(() -> {
                    com.project_t48.t8.client.AppAccount.state().refreshPoints(
                            com.project_t48.t8.client.t8Client.get(app), idUser);
                    updateUserPoints();
                });
            }

            @Override
            public void onNewVersion() {
                showNewVersionNotice();
            }

            @Override
            public void onUnreachable() {
                DisplayError(getString(R.string.error_text_inconnue));
            }
        }));
        // notifications are offered once the application is open, and a refusal blocks nothing
        if (savedInstanceState == null) activityPermission.askNotificationsOnce(this);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_NAVIGATION, navigation.save());
        outState.putInt(STATE_TITLE, shownTitle);
    }

    /**
     * Builds the top bar, the tabs and the state pill.
     */
    private void buildScreen() {
        final Look look = Look.of(this);
        title = findViewById(R.id.main_title);
        title.setBackground(look.micro(true));
        add = findViewById(R.id.main_add);
        add.setBackground(look.micro(true));
        ((android.widget.ImageButton) add).setImageTintList(ColorStateList.valueOf(look.ambiance().accent()));
        add.setOnClickListener(v -> askNew());
        tabs = new MainTabs(this, this::showRoot);
        statePill = new ServiceStatePill(findViewById(R.id.main_state), session);
        checkServiceGlobal(null);
    }

    /** Shows the root of {@code tab} (touched again: its root again). */
    private void showRoot(@NonNull Tab tab) {
        navigation.root(tab);
        switch (tab) {
            case GROUPS -> show(new fragmentGroup(), "fragmentSelectGroup");
            // the section of four pages (owner, 2026-12-08): the group held, else the invitations waiting, else « Créer »
            case EPHEMERAL -> show(com.project_t48.t8.mesh.MeshSectionFragment.of(null), "MeshSectionFragment");
            case NEWS -> show(new fragmentTimeline(), "Timeline_news");
            case ALERTS -> show(new AlertsFragment(), "AlertsFragment");
            case ME -> show(new MeFragment(), "MeFragment");
        }
        header(MainTabs.name(tab));
    }

    /** Shows a page of {@code tab}, above its root: the title says it, a touch on it goes back. */
    private void showPage(@NonNull Tab tab, @NonNull Fragment fragment, @NonNull String key, @StringRes int name) {
        navigation.page(tab);
        show(fragment, key);
        header(name);
    }

    /** The top bar and the tabs, as the navigation says. */
    private void header(@StringRes int name) {
        shownTitle = name;
        tabs.select(navigation.tab());
        title.setText(name);
        final boolean root = navigation.atRoot();
        // a page shows its way back to the root of its tab
        Drawable back = null;
        if (!root) {
            back = ContextCompat.getDrawable(this, R.drawable.arrow_back);
            if (back != null) {
                back = back.mutate();
                back.setTint(Look.of(this).color(R.color.v2_text));
            }
        }
        title.setCompoundDrawablesRelativeWithIntrinsicBounds(back, null, null, null);
        title.setOnClickListener(root ? null : v -> showRoot(navigation.tab()));
        title.setClickable(!root);
        title.setContentDescription(root ? null : getString(R.string.main_back_to, getString(name),
                getString(MainTabs.name(navigation.tab()))));
        add.setVisibility(navigation.tab() == Tab.GROUPS && root ? View.VISIBLE : View.GONE);
    }

    /** « + » on the groups: a new group, or the serverless group. */
    private void askNew() {
        final WaveWindow window = WaveWindow.create(this).title(R.string.main_add);
        window.tile(R.drawable.add, R.string.item_menu_new_group, WaveWindow.Kind.MAIN, dialog -> {
            dialog.dismiss();
            showPage(Tab.GROUPS, NewGroupFragment.newInstance(), "NewChatGroupActivity", R.string.tab_new_group);
        });
        // switched off by the server's administration (HiF beta-106): no entry, unless a group is still held
        final boolean held = com.project_t48.t8.mesh.MeshHost.held(this);
        if (held || com.project_t48.t8.fonction.InstanceContents.meshOffered(this)) {
            window.tile(R.drawable.question_answer, R.string.item_menu_mesh, WaveWindow.Kind.NEUTRAL, dialog -> {
                dialog.dismiss();
                // the section of the ephemeral group has its tab (owner, 2026-12-08): « Créer », or the group held
                showEphemeralPage(com.project_t48.t8.mesh.MeshPages.Page.CREATE);
            });
        }
        window.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
        window.show("nouveau groupe");
    }

    /**
     * What each entry of « Moi » does.
     */
    @Override
    public void onMeEntry(@NonNull MeFragment.Entry entry) {
        switch (entry) {
            case ACCOUNT -> showPage(Tab.ME, fragmentUser.CustomInstance(), "FragmentResumeUser", entry.label);
            case SPACE -> com.project_t48.t8.people.People.openSpace(this,
                    com.project_t48.t8.fonction.fonctionUserPreferences.getIdUserCurrent());
            case PEOPLE -> startActivity(com.project_t48.t8.people.activityPeople.intent(this));
            case EXCLUSIONS -> startActivity(com.project_t48.t8.exclusion.activityExclusions.intent(this));
            case INSTANCES -> startActivity(com.project_t48.t8.instances.activityInstanceContent.intent(this, null));
            case SERVERS -> startActivity(com.project_t48.t8.identity.activityServers.intent(this));
            case SETTINGS -> showPage(Tab.ME, new SettingsFragment(), "SettingsFragment", entry.label);
            case DEPENDENCIES -> startActivity(com.project_t48.t8.settings.activityDependencies.intent(this));
            case LOGOUT -> confirmLogout();
        }
    }

    /** What the screen opens on, when not the groups (G8: the purchases tab, from the bubble). */
    private static final String EXTRA_OPEN = "t8.open";
    private static final String OPEN_PURCHASES = "purchases";
    private static final String OPEN_EPHEMERAL = "ephemeral";

    private static final String OPEN_INVITATIONS = "ephemeralInvitations";

    /** The main screen opened on the invitations to an ephemeral group: their notification leads there (2026-12-07). */
    @NonNull
    public static Intent ephemeralInvitations(@NonNull android.content.Context context) {
        return new Intent(context, activitySecond.class)
                .putExtra(EXTRA_OPEN, OPEN_INVITATIONS)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    }

    /** The page « Demandes » of the ephemeral section (owner, 2026-12-07 and 2026-12-08), from its notification. */
    public void showEphemeralInvitations() {
        showEphemeralPage(com.project_t48.t8.mesh.MeshPages.Page.REQUESTS);
    }

    /** The ephemeral section on {@code page} (a page missing, « Créer » while a group is held, gives the other one). */
    private void showEphemeralPage(@NonNull com.project_t48.t8.mesh.MeshPages.Page page) {
        navigation.root(Tab.EPHEMERAL);
        show(com.project_t48.t8.mesh.MeshSectionFragment.of(page), "MeshSectionFragment");
        header(MainTabs.name(Tab.EPHEMERAL));
    }

    /** The root of the ephemeral tab: the group held, or the creation (after joining from the invitations). */
    public void showEphemeral() {
        showRoot(Tab.EPHEMERAL);
    }

    /** The main screen opened on the tab of the ephemeral group: its notification leads there (owner, 2026-12-06). */
    @NonNull
    public static Intent ephemeral(@NonNull android.content.Context context) {
        return new Intent(context, activitySecond.class)
                .putExtra(EXTRA_OPEN, OPEN_EPHEMERAL)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    }

    /**
     * The main screen opened on the purchases tab of the profile (G8, tests of 2026-11-24): the button of the complex
     * contents leads there when the purchase is missing. Opened from the bubble too, hence its own task.
     */
    @NonNull
    public static Intent purchases(@NonNull android.content.Context context) {
        return new Intent(context, activitySecond.class)
                .putExtra(EXTRA_OPEN, OPEN_PURCHASES)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP);
    }

    @Override
    protected void onNewIntent(@NonNull Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        openAsked(intent);
    }

    /** Opens what the intent asks for; true when it asked for something. */
    private boolean openAsked(@Nullable Intent intent) {
        if (intent == null) return false;
        if (OPEN_INVITATIONS.equals(intent.getStringExtra(EXTRA_OPEN))) {
            intent.removeExtra(EXTRA_OPEN);
            showEphemeralInvitations();
            return true;
        }
        if (OPEN_EPHEMERAL.equals(intent.getStringExtra(EXTRA_OPEN))) {
            intent.removeExtra(EXTRA_OPEN);
            // the group may be gone since the notification: the groups then
            if (com.project_t48.t8.mesh.MeshHost.held(this)) showRoot(Tab.EPHEMERAL);
            else showRoot(Tab.GROUPS);
            return true;
        }
        if (!OPEN_PURCHASES.equals(intent.getStringExtra(EXTRA_OPEN))) return false;
        intent.removeExtra(EXTRA_OPEN);
        // the account is a page of « Moi »
        showPage(Tab.ME, fragmentUser.purchases(), "FragmentResumeUser", R.string.item_menu_compte);
        return true;
    }

    /** Shows the groups screen: a form that just created a group goes back to it (defect D11). */
    public void showGroups() {
        showRoot(Tab.GROUPS);
    }

    /**
     * Replaces the displayed fragment, with the screen animation.
     */
    private void show(@NonNull Fragment fragment, @NonNull String key) {
        // a callback may arrive while the screen is going to the background, and a transaction committed after its
        // state is saved throws IllegalStateException
        if (isFinishing() || isDestroyed() || getSupportFragmentManager().isStateSaved()) return;
        new fonctionModificationInterface(this, this).replaceFragmentWithAnimation(fragment, key, R.anim.slide_start, R.anim.slide_end);
    }

    /**
     * Reads the points balance again in the header of « Moi », from any thread.
     */
    private void updateUserPoints() {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final Fragment f = shown();
            if (f instanceof MeFragment me) me.refreshPoints();
            // the profile shows the same header (part 6)
            if (f instanceof fragmentUser user) user.refreshPoints();
        });
    }

    /**
     * Asks for confirmation, then signs out: the session and the keys of this device are erased, the discussion
     * services stopped, and the login screen takes over.
     */
    private void confirmLogout() {
        fonctionModificationInterface.DisplayDialog(this,
                new fonctionT8Dialog(this).Popup_QuitteAction(this, R.string.logout_title,
                        R.string.logout_message, R.string.logout_yes, R.string.logout_no, this::logout));
    }

    private void logout() {
        sessionLogout.run(this);
        sessionLogout.returnToLogin(this);
    }

    /**
     * Back navigation: a page returns to the root of its tab; at the root, two presses to quit.
     *
     * <p>This lived in {@code onBackPressed}, which is no longer called when the device uses gesture navigation — so
     * the method no longer served on most recent phones. Besides, it called {@code super.onBackPressed()} on its
     * first line: the activity finished before the double press had any chance of being detected.
     */
    private void handleBackPressed() {
        if (navigation.backToRoot()) {
            showRoot(navigation.tab());
            return;
        }
        final long now = SystemClock.elapsedRealtime();
        if (BackPressRule.isSecondPress(lastBackPress, now)) {
            fonctionModificationInterface.DisplayDialog(this,
                    new fonctionT8Dialog(this).Popup_QuitteAction(this, R.string.back_title_exit,
                            R.string.back_info_exit, null));
        } else {
            fonctionSnackBarService.make(this, this.getResources().getString(R.string.back_time_exit), Snackbar.LENGTH_LONG).show();
            lastBackPress = now;
        }
    }

    /**
     * Announces that a more recent version of the application exists. The window is modal and its button quits the
     * application: an application older than its server has no reason to stay open.
     */
    private void showNewVersionNotice() {
        fonctionModificationInterface.DisplayDialog(this,
                new fonctionT8Dialog(this).popupInfo(R.string.old_version, R.string.app_new_version, true));
    }

    /**
     * Files an error with the alerts (owner, 2026-11-30: « réunir avec alert »), from any thread: the « Erreurs »
     * page of the « Alertes » tab, counted on the tab.
     */
    @Override
    public void DisplayError(String message) {
        final String titleText = getString(R.string.info_error_title);
        final String text = message != null ? message : "";
        fonctionCallHandlerSecure.runOnUiThread(() ->
                AppErrors.get().add(titleText, text, System.currentTimeMillis()));
    }
}
