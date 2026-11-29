package com.project_t48.t8.activity;

import android.content.Intent;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.MenuItem;
import android.view.View;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.core.content.ContextCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.client.sessionLogout;
import com.projectt48.T6.enums.enumWs;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionSecureDataForSQL;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUser;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.fragment.fragmentGroup;
import com.project_t48.t8.newgroup.NewGroupFragment;
import com.project_t48.t8.fragment.fragmentTimeline;
import com.project_t48.t8.fragment.fragmentUser;
import com.project_t48.t8.interfaces.interfaceUpdateActivity;
import com.projectt48.T6.model.modelUserUpdate;
import com.project_t48.t8.service.serviceGroup;
import com.project_t48.t8.service.serviceStartWebSocket;
import com.project_t48.t8.session.ChatSession;
import com.project_t48.t8.settings.SettingsFragment;
import com.project_t48.t8.shell.BackPressRule;
import com.project_t48.t8.shell.DrawerController;
import com.project_t48.t8.shell.InfoBannerController;
import com.project_t48.t8.shell.ServerStatusPoller;
import com.project_t48.t8.shell.ServiceStateButton;
import com.project_t48.t8.shell.SystemBars;
import com.project_t48.t8.shell.UserHeader;
import com.project_t48.t8.webSocket.webSocketHiF;

/**
 * L'écran principal : la barre d'outils, le tiroir et le fragment affiché. Il ne fait que câbler les
 * contrôleurs du paquet {@code shell}, qui portent chacun un rôle (tiroir, bandeau, en-tête, bouton du
 * service, sondage du serveur).
 */
public class activitySecond extends activityBase implements
        interfaceUpdateActivity, fonctionSecureDataForSQL.displayError {

    /**
     * La session de chat du processus, que l'écran donne aux contrôleurs du tiroir et lit pour les signalements.
     */
    private final ChatSession session = T8Context.session();
    /**
     * Le tiroir et son icône dans la barre d'outils.
     */
    private DrawerController drawer;
    /**
     * Le bouton d'état du service global, dans l'en-tête du tiroir.
     */
    private ServiceStateButton serviceButton;
    /**
     * Le nom et les points de l'utilisateur, dans l'en-tête du tiroir.
     */
    private UserHeader userHeader;
    /**
     * Le bandeau d'information de T8 (erreurs, nouveautés).
     */
    private InfoBannerController banner;
    /**
     * L'instant (horloge monotone) du dernier appui sur retour annoncé par le message « appuyez encore ».
     */
    private long lastBackPress = BackPressRule.NEVER;

    /**
     * Met à jour le bouton d'état du service global. Appelé par le flux à l'ouverture et à chaque fin
     * annoncée ({@code error} dit laquelle), et par l'écran quand il se construit ({@code null}).
     *
     * @param error le motif de fin annoncé par le flux, ou {@code null}
     */
    @Override
    public void checkServiceGlobal(@Nullable enumWs error) {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            if (serviceButton != null) serviceButton.show(error);
        });
    }

    /**
     * Applique un changement de profil reçu du flux : l'en-tête du tiroir, puis le profil affiché.
     */
    @Override
    public void updateUserInApp(@NonNull modelUserUpdate userUpdate) {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            if (userHeader != null) userHeader.onUserUpdate(userUpdate);
            FragmentManager fragmentManager = this.getSupportFragmentManager();

            Fragment f = fragmentManager.findFragmentById(R.id.content_frame);
            if (f instanceof fragmentUser) {
                ((fragmentUser) f).notifyUserChange(userUpdate);
            }
        });
    }

    /**
     * Les cercles de l'utilisateur ont changé (AD-143) : si le profil est affiché, ses onglets relisent
     * le cercle. Venu du fil du flux, le travail passe au fil d'affichage, et se perd si l'écran est
     * déjà fermé ; un profil ouvert plus tard relit de toute façon les préférences.
     */
    @Override
    public void notifyCircleChange() {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            if (isFinishing() || isDestroyed()) return;
            // the points were read with the rights: the header shows them with the new circle
            if (userHeader != null) userHeader.refreshPoints();
            final Fragment f = getSupportFragmentManager().findFragmentById(R.id.content_frame);
            if (f instanceof fragmentUser) ((fragmentUser) f).notifyCircleChange();
        });
    }

    /**
     * L'écran principal s'écarte des barres système lui-même (RS-34) : voir {@code SystemBars}.
     */
    @Override
    protected boolean drawsBehindSystemBars() {
        return true;
    }

    /** The drawer's Alerts entry follows the alerts not seen yet while the screen is shown. */
    private final com.projectt48.T7.herald.HeraldInbox.Listener alertCount = this::showUnreadAlerts;

    @Override
    protected void onStart() {
        super.onStart();
        final com.projectt48.T7.herald.HeraldInbox inbox = com.project_t48.t8.alerts.AppAlertInbox.get();
        inbox.addListener(alertCount);
        // the file may hold what the stream filed while the screen was away, or belong to the account now open
        inbox.refresh();
    }

    @Override
    protected void onStop() {
        com.project_t48.t8.alerts.AppAlertInbox.get().removeListener(alertCount);
        super.onStop();
    }

    private void showUnreadAlerts() {
        if (drawer != null) drawer.showUnreadAlerts(com.project_t48.t8.alerts.AppAlertInbox.get().unread());
    }

    @Override
    protected void onPause() {
        super.onPause();
        // un dialogue ne reste pas par-dessus une autre application ; la base le ferme aussi à la destruction
        dismissDialog();
    }

    @Override
    protected void onDestroy() {
        // seulement si l'écouteur est encore le nôtre : une activité recréée s'attache avant que
        // l'ancienne soit détruite
        webSocketHiF.detachListenerForActivity(this);
        super.onDestroy();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);
        // l'attache vivait dans le constructeur, que le système peut appeler sans jamais créer l'écran
        webSocketHiF.attachListenerForActivity(this);
        setContentView(R.layout.activity_second_panel);
        final DrawerLayout root = findViewById(R.id.layoutSecondPanel);
        // le contenu s'écarte des barres, de l'encoche et du clavier ; le tiroir se tient à ses propres encarts
        SystemBars.padContent(root, findViewById(R.id.secondPanelContent));

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                handleBackPressed();
            }
        });

        // la liste des groupes n'est posée qu'à la première création : après une rotation ou un passage en
        // mode sombre, le système restaure l'écran affiché (réglages, profil...), qu'elle ne doit pas remplacer
        if (savedInstanceState == null) {
            // si le service enregistre un report de l'user l'appli redemarre en mode 13eme cercle .
            // the purchases tab when the bubble asked for it (G8)
            if (!openAsked(getIntent())) show(new fragmentGroup(), "fragmentSelectGroupDefault");
        }

        fonctionUser.checkReportUserActual(this, session.reports().find(fonctionUserPreferences.getIdUserCurrent()), true);

        // l'écran se construit tout de suite : l'animation d'ouverture n'est qu'un effet, et si elle ne se
        // terminait pas (activité mise en pause) le tiroir n'existait jamais
        buildScreen();
        new fonctionModificationInterface(this, this).playCircleAnimation(root, root.getBackground(), null, true,
                true, () -> {
                });
        // le sondage du serveur suit la vie de l'écran : il part à onResume, s'arrête à onPause
        getLifecycle().addObserver(new ServerStatusPoller(this, new ServerStatusPoller.Listener() {
            @Override
            public void onTick() {
                // HiF never announces a change of points without a change of circle (a vote, a reward): read them
                // here, then show them (defect D1 of the tests of 2026-11-23)
                final android.content.Context app = getApplicationContext();
                final String idUser = fonctionUserPreferences.getIdUserCurrent();
                com.project_t48.t8.client.t8Call.run(() -> {
                    com.project_t48.t8.fonction.CircleRightsSync.refreshPoints(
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
        // les notifications se proposent une fois l'application ouverte, et un refus ne bloque rien
        if (savedInstanceState == null) activityPermission.askNotificationsOnce(this);
    }

    /**
     * Construit la barre d'outils, le tiroir, son en-tête et le bandeau d'information.
     */
    private void buildScreen() {
        final Toolbar toolbar = new fonctionModificationInterface(this, this).setupToolbar(0, 0,
                ContextCompat.getColor(this, R.color.color_Red_Light),
                getString(R.string.app_name), null, false, false, null);

        drawer = new DrawerController(this, toolbar, this::onDestination);
        final View header = drawer.getHeader();
        serviceButton = new ServiceStateButton(header.findViewById(R.id.nav_header_check_global_service), session);
        userHeader = new UserHeader(header, session);
        banner = new InfoBannerController(this);
        checkServiceGlobal(null);
    }

    /**
     * Ce que fait chaque entrée du tiroir.
     */
    private void onDestination(@NonNull DrawerController.Destination destination) {
        switch (destination) {
            case SELECT_GROUP:
                show(new fragmentGroup(), "fragmentSelectGroup");
                break;
            case NEW_GROUP:
                show(NewGroupFragment.newInstance(), "NewChatGroupActivity");
                break;
            case MESH:
                show(new com.project_t48.t8.mesh.MeshFragment(), "MeshFragment");
                break;
            case NEWS:
                show(new fragmentTimeline(), "Timeline_news");
                break;
            case ALERTS:
                show(new com.project_t48.t8.alerts.AlertsFragment(), "AlertsFragment");
                break;
            case INSTANCES:
                startActivity(com.project_t48.t8.instances.activityInstanceContent.intent(this, null));
                break;
            case SERVERS:
                startActivity(com.project_t48.t8.identity.activityServers.intent(this));
                break;
            case SETTINGS:
                show(new SettingsFragment(), "SettingsFragment");
                break;
            case ACCOUNT:
                show(fragmentUser.CustomInstance(), "FragmentResumeUser");
                break;
            case LOGOUT:
                confirmLogout();
                break;
        }
    }

    /** What the screen opens on, when not the groups (G8: the purchases tab, from the bubble). */
    private static final String EXTRA_OPEN = "t8.open";
    private static final String OPEN_PURCHASES = "purchases";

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
        if (intent == null || !OPEN_PURCHASES.equals(intent.getStringExtra(EXTRA_OPEN))) return false;
        intent.removeExtra(EXTRA_OPEN);
        show(fragmentUser.purchases(), "FragmentResumeUser");
        return true;
    }

    /** Shows the groups screen: a form that just created a group goes back to it (defect D11). */
    public void showGroups() {
        show(new fragmentGroup(), "fragmentSelectGroup");
    }

    /**
     * Remplace le fragment affiché, avec l'animation d'écran.
     */
    private void show(@NonNull Fragment fragment, @NonNull String key) {
        // le tiroir rappelle à sa fermeture : l'écran a pu passer en arrière-plan entre-temps, et une transaction
        // validée après l'enregistrement de son état lève IllegalStateException
        if (isFinishing() || isDestroyed() || getSupportFragmentManager().isStateSaved()) return;
        new fonctionModificationInterface(this, this).replaceFragmentWithAnimation(fragment, key, R.anim.slide_start, R.anim.slide_end);
    }

    /**
     * Relit le solde de points dans l'en-tête, depuis n'importe quel fil.
     */
    private void updateUserPoints() {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            if (userHeader != null) userHeader.refreshPoints();
        });
    }

    /**
     * Demande confirmation, puis déconnecte : la session et les clés de cet appareil sont effacées, les
     * services de discussion arrêtés, et l'écran de connexion reprend la main.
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

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (drawer != null && drawer.onOptionsItemSelected(item)) {
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    /**
     * Le retour arrière : deux appuis pour quitter.
     *
     * <p>Ceci vivait dans {@code onBackPressed}, qui n'est plus appelé quand l'appareil est en
     * navigation par gestes — la méthode ne servait donc plus sur la plupart des téléphones
     * récents. Elle appelait par ailleurs {@code super.onBackPressed()} en première ligne :
     * l'activité se terminait avant que le double appui ait la moindre chance d'être détecté.
     */
    private void handleBackPressed() {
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
     * Annonce qu'une version plus récente de l'application existe. La fenêtre est modale et son
     * bouton quitte l'application : une application plus ancienne que son serveur n'a plus de raison
     * de rester ouverte.
     */
    private void showNewVersionNotice() {
        fonctionModificationInterface.DisplayDialog(this,
                new fonctionT8Dialog(this).popupInfo(R.string.old_version, R.string.app_new_version, true));
    }

    /**
     * Ajoute une carte d'erreur au bandeau d'information, depuis n'importe quel fil.
     */
    @Override
    public void DisplayError(String message) {
        // avant comme après la construction de l'écran
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            if (banner != null) {
                banner.add(R.drawable.bug_t8_black_192x192, getString(R.string.info_error_title), message, null, null);
            }
        });
    }
}
