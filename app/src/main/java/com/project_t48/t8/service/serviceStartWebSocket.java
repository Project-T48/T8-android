package com.project_t48.t8.service;

import static android.app.PendingIntent.FLAG_IMMUTABLE;

import android.annotation.SuppressLint;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.media.MediaPlayer;
import android.os.IBinder;
import android.provider.Settings;

import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.activity.activityFirst;
import com.project_t48.t8.client.t8Call;
import com.projectt48.T6.enums.enumRefReport;
import com.projectt48.T6.enums.enumWs;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.NightMode;
import com.project_t48.t8.fonction.ReportedText;
import com.project_t48.t8.fonction.StringSource;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUser;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.interfaces.interfaceNotificationWs;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelReportedWsResponse;
import com.projectt48.T6.model.modelUserUpdate;
import com.project_t48.t8.webSocket.webSocketHiF;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;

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
    private final String Service_Running_Notification_ID = "t8_937";
    /**
     * The Final id service.
     */
    private final int FINAL_ID_Service = 44;

    private volatile NotificationCompat.Builder notificationPresLaunch;
    /**
     * Posé par onDestroy : un événement du flux arrivé ensuite ne doit pas reposer la notification
     * de premier plan, qui resterait orpheline.
     */
    private volatile boolean destroyed = false;
    /**
     * The Manager.
     */
    private NotificationManagerCompat manager;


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

        stopForeground(true);
        if (manager != null) manager.cancel(FINAL_ID_Service);
    }

    /**
     * On destroy.
     */
    public void onDestroy() {
        super.onDestroy();
        destroyed = true;
        // ce service ne doit plus rien recevoir du flux, ni être retenu par lui
        webSocketHiF.detachMessageService(this);
        // le service peut être détruit avant tout onStartCommand : le gestionnaire n'existe alors pas
        if (manager != null) manager.cancel(FINAL_ID_Service);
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
        displayNotification(getString(R.string.notification_global_searching));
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
    @SuppressLint({"RestrictedApi", "MissingPermission"})
    private synchronized void displayNotification(String message) {
        // appelé aussi depuis le fil du flux : le constructeur n'est pas fait pour deux fils à la fois,
        // et le service peut avoir été détruit entre-temps
        final NotificationCompat.Builder builder = notificationPresLaunch;
        if (destroyed || builder == null || manager == null) return;

        // les actions sont posées une fois pour toutes à la construction (registerForegroundService) :
        // le drapeau « premier lancement » qui les ajoutait ici les perdait dès que onStartCommand
        // reconstruisait le constructeur
        builder.setContentText(message);
        manager.notify(FINAL_ID_Service, builder.build());
    }

    /**
     * Create notification channel.
     */
    private void createNotificationChannel() {
        manager = NotificationManagerCompat.from(T8Context.getAppContext());
        if (manager.getNotificationChannel(Service_Running_Notification_ID) == null) {
            NotificationChannel serviceChannel = new NotificationChannel(Service_Running_Notification_ID, getString(R.string.notification_channel_websocket), NotificationManager.IMPORTANCE_LOW);
            manager.createNotificationChannel(serviceChannel);
        }
    }

    /**
     * Register foreground service.
     */
    void registerForegroundService() {
        createNotificationChannel();
        NotificationCompat.BigTextStyle bigTextStyle = new NotificationCompat.BigTextStyle();
        Bitmap largeIconBitmap = BitmapFactory.decodeResource(getResources(), R.drawable.t8);
        final NotificationCompat.Builder builder = new NotificationCompat.Builder(this, Service_Running_Notification_ID).setContentTitle(getString(R.string.notification_title_websocket)).setSmallIcon(R.drawable.question_answer).setStyle(bigTextStyle).setColor(ContextCompat.getColor(this, R.color.color_Blue_Light)).setWhen(System.currentTimeMillis()).setLargeIcon(largeIconBitmap);

        // les deux actions, dès la première notification : startForeground() la publie avant tout
        // displayNotification(). Les actions diffèrent par leur action d'intention, d'où deux
        // PendingIntent distincts malgré le même code de requête.
        Intent stopIntent = new Intent(this, NotificationRecever.class);
        stopIntent.setAction(ACTION_Stop);
        builder.addAction(R.drawable.exit_app, getString(R.string.notification_global_stop),
                PendingIntent.getBroadcast(this, 0, stopIntent, FLAG_IMMUTABLE));

        Intent restartIntent = new Intent(this, NotificationRecever.class);
        restartIntent.setAction(ACTION_Restart);
        builder.addAction(R.drawable.update, getString(R.string.notification_global_restart),
                PendingIntent.getBroadcast(this, 0, restartIntent, FLAG_IMMUTABLE));

        notificationPresLaunch = builder;
        startForeground(FINAL_ID_Service, builder.build());
    }

// si l'user n'est pas inscrit alors on contacte les serveur HiF pour obtenir l'user grace a un appel blocant hor thread


    @Override
    public void notificationWs(@NotNull enumWs wsEnum, @Nullable modelReportedWsResponse report, @Nullable modelUserUpdate update) {
        if (wsEnum == enumWs.failureExitWs || wsEnum == enumWs.normalExitWs) {
            displayNotification(getString(R.string.notification_global_lost));
            playSound(Objects.requireNonNull(context), R.raw.echec_ws);
        } else if (wsEnum == enumWs.registeredPrivateKeyWs) {
            playSound(Objects.requireNonNull(context), R.raw.connexion_ws);
            displayNotification(getString(R.string.notification_global_connected));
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
                        // on regarde combient de signalement possede  l'user en ajoutant son signalement a la liste
                        final int banHours = fonctionUser.timeReported(session.reports().find(fonctionUserPreferences.getIdUserCurrent()));

                        // sans le nom du signaleur ; la durée suit désormais la phrase qui l'annonce
                        textMessage = ReportedText.exit(StringSource.of(context), banHours);
                        // deux chemins peuvent y mener (le décompte, ou le repli ci-dessous) : une fois suffit
                        final AtomicBoolean exited = new AtomicBoolean(false);
                        Runnable exitApp = () -> {
                            if (!exited.compareAndSet(false, true)) return;
                            Intent intent = new Intent(context, activityFirst.class);
                            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            stopService();
                            context.startActivity(intent);
                        };
                        fonctionCallHandlerSecure.runOnUiThread(() -> {
                            // un service n'a pas de fenêtre : le dialogue se pose en superposition
                            // (voir dialogTimerCount), ce qui exige la permission de l'utilisateur. Sans
                            // elle show() lève BadTokenException et fait tomber le service : on quitte
                            // alors sans décompte.
                            try {
                                if (!Settings.canDrawOverlays(context)) {
                                    exitApp.run();
                                    return;
                                }
                                new fonctionT8Dialog(context).dialogTimerCount(10, context.getString(R.string.reported_title), textMessage, true, exitApp);
                            } catch (RuntimeException e) {
                                exitApp.run();
                            }
                        });
                    }
                }
            }
        }
    }

}

