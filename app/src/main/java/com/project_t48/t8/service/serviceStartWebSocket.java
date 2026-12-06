package com.project_t48.t8.service;


import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.media.MediaPlayer;
import android.os.IBinder;


import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.client.t8Call;
import com.projectt48.T6.enums.enumRefReport;
import com.projectt48.T6.enums.enumWs;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.NightMode;
import com.project_t48.t8.fonction.ReportedText;
import com.projectt48.T6.model.modelReportedUser;
import com.project_t48.t8.fonction.StringSource;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.interfaces.interfaceNotificationWs;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelReportedWsResponse;
import com.projectt48.T6.model.modelUserUpdate;
import com.project_t48.t8.webSocket.webSocketHiF;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * The type Service start web socket.
 */
public class serviceStartWebSocket extends Service implements interfaceNotificationWs {
    /**
     * The constant ACTION_Stop.
     */
    public static final String ACTION_Stop = "ACTION_Stop_serviceStartWebSocket";
    /**
     * The constant ACTION_Restart.
     */
    public static final String ACTION_Restart = "ACTION_Restart_serviceStartWebSocket";

    /**
     * The constant idUserReported24h.
     */
    public static MediaPlayer player;

    /**
     * Le service lui-même, retenu par commodité.
     *
     * <p>Ce champ était statique : une référence de classe vers un service, qui survivait donc à
     * son arrêt et retenait tout ce qu'il portait. Toutes ses utilisations sont dans des méthodes
     * d'instance, rien n'imposait qu'il le soit.
     */
    private Context context;
    /**
     * The Service running notification id.
     */
    /**
     * La session de chat du processus : les signalements reçus du flux y sont rangés, les profils lus.
     */
    private final ChatSession session = T8Context.session();
    /**
     * Posé par onDestroy : un événement du flux arrivé ensuite ne doit pas reposer la notification
     * de premier plan, qui resterait orpheline.
     */
    private volatile boolean destroyed = false;


    /**
     * On bind binder.
     *
     * @param arg0 the arg 0
     * @return the binder
     */
    public IBinder onBind(Intent arg0) {
        // TODO Auto-generated method stub
        return null;
    }

    /**
     * On create.
     */
    public void onCreate() {
        // ce que le service gonfle (le dialogue de compte à rebours, le bandeau) suit le réglage « Design » :
        // un service n'a pas l'AppCompat d'une activité, son contexte reçoit donc le thème et la nuit
        context = NightMode.themed(this);
    }

    /**
     * Stop service.
     */
    protected void stopService() {
        // the bubble keeps the single permanent notification if it still runs (part 10)
        stopForeground(STOP_FOREGROUND_REMOVE);
        com.project_t48.t8.notify.PresenceNotice.streamDown(this);
    }

    /**
     * On destroy.
     */
    public void onDestroy() {
        super.onDestroy();
        destroyed = true;
        // ce service ne doit plus rien recevoir du flux, ni être retenu par lui
        webSocketHiF.detachMessageService(this);
        // the streams of the favourite instances live with this service, as the main one
        com.project_t48.t8.instances.InstanceStreams.stopAll();
        // the single permanent notification stays while the bubble runs (part 10)
        com.project_t48.t8.notify.PresenceNotice.streamDown(this);
    }

    /**
     * On start command int.
     *
     * @param intent  the intent
     * @param flags   the flags
     * @param startId the start id
     * @return the int
     */
    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        registerForegroundService();
        startWebSocket();
        return START_STICKY;
    }

    /**
     * Start web socket.
     */
    void startWebSocket() {
        String idUser = fonctionUserPreferences.getIdUserCurrent();
        String idMachine = fonctionUserPreferences.getIdGenerate();
        // relancé par le système (START_STICKY) après une déconnexion, le service n'a plus de compte : ouvrir un
        // flux sans utilisateur échouait en boucle, la notification de premier plan restant affichée
        if (idUser == null || idUser.isEmpty() || idMachine == null || idMachine.isEmpty()) {
            stopService();
            stopSelf();
            return;
        }
        webSocketHiF.Connect(idUser, idMachine, this);
        // the favourite instances, within what the circle allows (none for now: 0 everywhere)
        com.project_t48.t8.instances.InstanceStreams.sync(idMachine);
    }

    /**
     * Joue un son de notification. Le lecteur précédent est libéré et le suivant créé sur le même fil, celui de
     * l'affichage : libéré depuis le fil du flux pendant qu'un son se créait, un lecteur pouvait rester sans
     * jamais être libéré.
     */
    public static void playSound(@NotNull Context context, int raw) {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            if (player != null) player.release();
            player = new fonctionT8Dialog(context, null).NotificationSonore(raw);
        });
    }

    /**
     * Display notification.
     *
     * @param message the message
     */
    /** The state changed: the single permanent notification reads it again (part 10). */
    private void displayNotification() {
        if (destroyed) return;
        com.project_t48.t8.notify.PresenceNotice.refresh(this);
    }

    /**
     * Takes the foreground with the single permanent notification of T8 (HiF INTERFACE-V2-PARTIES.md §16, part 10):
     * the state of the pill, the bubble's line when it runs, and their buttons, shared with the bubble's service.
     */
    void registerForegroundService() {
        startForeground(com.project_t48.t8.notify.PresenceNotice.ID,
                com.project_t48.t8.notify.PresenceNotice.streamUp(this));
    }

// si l'user n'est pas inscrit alors on contacte les serveur HiF pour obtenir l'user grace a un appel blocant hor thread


    @Override
    public void notificationWs(@NotNull enumWs wsEnum, @Nullable modelReportedWsResponse report, @Nullable modelUserUpdate update) {
        if (wsEnum == enumWs.failureExitWs || wsEnum == enumWs.normalExitWs) {
            displayNotification();
            playSound(Objects.requireNonNull(context), R.raw.echec_ws);
        } else if (wsEnum == enumWs.registeredPrivateKeyWs) {
            // the only « connecté » sound of a connection (C9 of HiF BULLE-V2.md): the bubble no longer plays its own
            android.util.Log.i("T8Sound", "son « connecté » : session du flux ouverte");
            playSound(Objects.requireNonNull(context), R.raw.connexion_ws);
            displayNotification();
        } else if (wsEnum == enumWs.notificationReportWs) {
            // un signalement sans contenu, ou sans utilisateur signalé, n'a rien à afficher
            if (report != null && report.getRefReport() != null && report.getReportedUser() != null) {
                if (report.getRefReport() == enumRefReport.user) {
                    session.reports().put(report.getReportedUser());

                    String idUser = fonctionUserPreferences.getIdUserCurrent();
                    String textMessage;
                    if (idUser == null || !idUser.equals(report.getReportedUser().getIdUserReported())) {

                        // l'auteur du signalement n'est jamais nommé : le nommer l'exposait aux
                        // représailles de la personne signalée
                        final String idReported = report.getReportedUser().getIdUserReported();
                        // le profil se demande hors du fil du flux, qui ne peut pas attendre la
                        // réponse ; l'affichage, lui, revient sur le fil d'affichage
                        t8Call.run(() -> {
                            final var reportedUser = session.users().await(idReported);
                            final String text = context.getString(R.string.reported_other_user,
                                    reportedUser != null ? reportedUser.getName() : "");
                            fonctionCallHandlerSecure.runOnUiThread(() ->
                                    fonctionSnackBarService.make(context, text, Snackbar.LENGTH_SHORT).show());
                        });
                    } else {
                        // HiF decided where the account stands (the thirteenth circle, HiF APRES-TESTS.md §11): T8 only
                        // says it. The connection stays: the application no longer closes and restarts
                        final modelReportedUser own = report.getReportedUser();
                        final StringSource texts = StringSource.of(context);
                        textMessage = own.isBannedAt(System.currentTimeMillis())
                                ? ReportedText.bannedShort(texts, own.getBanLevel())
                                : texts.string(R.string.reported_reason);
                        fonctionCallHandlerSecure.runOnUiThread(() ->
                                fonctionSnackBarService.make(context, textMessage, Snackbar.LENGTH_LONG).show());
                    }
                }
            }
        }
    }

}

