package com.project_t48.t8.service;


import android.app.Service;
import android.content.Context;
import android.content.Intent;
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
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.interfaces.interfaceNotificationWs;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelReportedWsResponse;
import com.projectt48.T6.model.modelUserUpdate;
import com.project_t48.t8.webSocket.webSocketHiF;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;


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
     * The service itself, retained for convenience.
     *
     * <p>This field was static: a class reference to a service, which therefore outlived its stop and retained
     * everything it carried. All its uses are in instance methods, nothing required it to be static.
     */
    private Context context;
    /**
     * The Service running notification id.
     */
    /**
     * The chat session of the process: the reports received from the stream are filed there, the profiles read.
     */
    private final ChatSession session = T8Context.session();
    /**
     * Set by onDestroy: a stream event arriving afterwards must not put the foreground notification back, which would
     * stay orphaned.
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
        // what the service inflates (the countdown dialog, the banner) follows the « Design » setting: a service does
        // not have an activity's AppCompat, so its context receives the theme and the night mode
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
        // this service must no longer receive anything from the stream, nor be retained by it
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
        // restarted by the system (START_STICKY) after a sign-out, the service has no account any more: opening a
        // stream without a user failed in a loop, the foreground notification staying displayed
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

// if the user is not registered, the HiF servers are contacted to obtain the user through a blocking call off the
// thread


    @Override
    public void notificationWs(@NotNull enumWs wsEnum, @Nullable modelReportedWsResponse report, @Nullable modelUserUpdate update) {
        if (wsEnum == enumWs.failureExitWs || wsEnum == enumWs.normalExitWs) {
            displayNotification();
            // the only place sounds play, muted with their channel (part 10)
            com.project_t48.t8.notify.Sounds.play(this, com.project_t48.t8.notify.Sounds.Sound.LOST);
            // what on the phone may have cut it, and holds back the notifications meanwhile (owner, 2026-12-06)
            com.project_t48.t8.notify.DeliveryCheck.report(this, "flux perdu (" + wsEnum + ")");
        } else if (wsEnum == enumWs.registeredPrivateKeyWs) {
            // the only « connecté » sound of a connection (C9 of HiF BULLE-V2.md): the bubble no longer plays its own
            android.util.Log.i("T8Sound", "son « connecté » : session du flux ouverte");
            com.project_t48.t8.notify.Sounds.play(this, com.project_t48.t8.notify.Sounds.Sound.CONNECTED);
            displayNotification();
        } else if (wsEnum == enumWs.notificationReportWs) {
            // a report without content, or without a reported user, has nothing to display
            if (report != null && report.getRefReport() != null && report.getReportedUser() != null) {
                // a report of a group or of a media makes an account fall too: its tier is kept whatever was reported
                session.reports().put(report.getReportedUser());
                if (report.getRefReport() == enumRefReport.user) {

                    String idUser = fonctionUserPreferences.getIdUserCurrent();
                    String textMessage;
                    if (idUser == null || !idUser.equals(report.getReportedUser().getIdUserReported())) {

                        // the author of the report is never named: naming them exposed them to reprisals from the
                        // reported person
                        final String idReported = report.getReportedUser().getIdUserReported();
                        // the profile is requested off the stream's thread, which cannot wait for the answer; the
                        // display comes back to the display thread
                        t8Call.run(() -> {
                            final var reportedUser = session.users().await(idReported);
                            final String text = context.getString(R.string.reported_other_user,
                                    reportedUser != null ? reportedUser.getName() : "");
                            fonctionCallHandlerSecure.runOnUiThread(() ->
                                    fonctionSnackBarService.make(context, text, Snackbar.LENGTH_SHORT).show());
                        });
                    } else {
                        // HiF decided where the account stands (its tier, HiF UNDERGROUND.md §6.2): T8 only
                        // says it. The connection stays: the application no longer closes and restarts
                        final modelReportedUser own = report.getReportedUser();
                        final StringSource texts = StringSource.of(context);
                        textMessage = own.isHeldAt(System.currentTimeMillis())
                                ? ReportedText.tierShort(texts, own)
                                : texts.string(R.string.reported_reason);
                        fonctionCallHandlerSecure.runOnUiThread(() ->
                                fonctionSnackBarService.make(context, textMessage, Snackbar.LENGTH_LONG).show());
                    }
                }
            }
        }
    }

}

