package com.project_t48.t8.shell;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.model.modelVersionModule;

import java.util.Timer;
import java.util.TimerTask;

/**
 * The regular polling of the server, while the main screen is visible.
 *
 * <p>Asking the server for its versions is enough to know that it answers: the HEAD poll of each URL that {@code
 * verificationInternet} did taught nothing more. The answer serves twice: the server's version is kept for the next
 * start, and if it is more recent than the application, the screen is told.
 *
 * <p>The timer lives with the screen: it starts at {@code onResume}, stops at {@code onPause} (polled in the
 * background, it woke the network for a screen no one sees) and does not start again after {@code onDestroy}. What
 * must be announced (an error once per series, a version once) is decided in {@link ServerPollState}.
 */
public final class ServerStatusPoller implements DefaultLifecycleObserver {

    /**
     * What the screen does with the polling's findings.
     */
    public interface Listener {

        /**
         * A timer round begins. Called on the timer's thread, before the request to the server: this is where the
         * screen refreshes what does not wait for the server (the points).
         */
        void onTick();

        /**
         * The server announces a version of the application more recent than its own, which the screen had not
         * announced yet. Called on the display thread.
         */
        void onNewVersion();

        /**
         * The server no longer answers, for the first time since its last answer. Called on the display thread.
         */
        void onUnreachable();
    }

    private final Context context;
    private final Listener listener;
    private final ServerPollState state = new ServerPollState();

    @Nullable
    private Timer timer;
    @Nullable
    private TimerTask task;
    private boolean released;

    /**
     * @param context  the application's: the polling does not retain the screen
     * @param listener receives the findings
     */
    public ServerStatusPoller(@NonNull Context context, @NonNull Listener listener) {
        this.context = context.getApplicationContext();
        this.listener = listener;
    }

    @Override
    public void onResume(@NonNull LifecycleOwner owner) {
        start();
    }

    @Override
    public void onPause(@NonNull LifecycleOwner owner) {
        stop();
    }

    @Override
    public void onDestroy(@NonNull LifecycleOwner owner) {
        released = true;
        stop();
        owner.getLifecycle().removeObserver(this);
    }

    /**
     * Arms the timer. The first round takes place one period later, not at once: the screen has just been built with
     * the values from startup.
     */
    private void start() {
        // onResume comes back at each return to the screen: without this line each return stacked one more timer,
        // which no call stopped
        stop();
        final long period = ServerPollState.periodMillis(fonctionUserPreferences.getTimeRefresh());
        timer = new Timer("t8Refresh", true);             // as a daemon thread: it does not prevent the process from stopping
        task = new TimerTask() {
            @Override
            public void run() {
                listener.onTick();
                poll();
            }
        };
        timer.scheduleAtFixedRate(task, period, period);
    }

    private void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
    }

    private void poll() {
        t8Call.run(() -> t8Client.get(context).server().versions(),
                new t8Call.onResult<modelVersionModule>() {

                    @Override
                    public void onSuccess(modelVersionModule versions) {
                        state.onSuccess();
                        fonctionUserPreferences.setNewVersionModule(versions);
                        // the answer may arrive after the screen has closed: no dialog on a dead window
                        if (released) return;
                        final int installed = fonctionUserPreferences.getActualVersionModule().getVersionT8();
                        if (state.announceVersion(installed, versions.getVersionT8())) listener.onNewVersion();
                    }

                    @Override
                    public void onFailure(@Nullable String raison) {
                        if (!released && state.onFailure()) listener.onUnreachable();
                    }
                });
    }
}
