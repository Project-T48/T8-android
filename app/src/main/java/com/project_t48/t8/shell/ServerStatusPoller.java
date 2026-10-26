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
 * Le sondage régulier du serveur, pendant que l'écran principal est visible.
 *
 * <p>Demander ses versions au serveur suffit à savoir qu'il répond : le sondage HEAD de chaque URL
 * que faisait {@code verificationInternet} n'apprenait rien de plus. La réponse sert deux fois : la
 * version du serveur est gardée pour le démarrage suivant, et si elle est plus récente que
 * l'application, l'écran en est averti.
 *
 * <p>Le minuteur vit avec l'écran : il part à {@code onResume}, s'arrête à {@code onPause} (sondé en
 * arrière-plan, il réveillait le réseau pour un écran que personne ne voit) et ne repart pas après
 * {@code onDestroy}. Ce qu'il faut annoncer (une erreur une fois par série, une version une fois) se
 * décide dans {@link ServerPollState}.
 */
public final class ServerStatusPoller implements DefaultLifecycleObserver {

    /**
     * Ce que l'écran fait des constats du sondage.
     */
    public interface Listener {

        /**
         * Un tour de minuteur commence. Appelé sur le fil du minuteur, avant la demande au serveur :
         * c'est là que l'écran rafraîchit ce qui n'attend pas le serveur (les points).
         */
        void onTick();

        /**
         * Le serveur annonce une version de l'application plus récente que la sienne, que l'écran
         * n'avait pas encore annoncée. Appelé sur le fil d'affichage.
         */
        void onNewVersion();

        /**
         * Le serveur ne répond plus, pour la première fois depuis sa dernière réponse. Appelé sur le
         * fil d'affichage.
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
     * @param context  celui de l'application : le sondage ne retient pas l'écran
     * @param listener reçoit les constats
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
     * Arme le minuteur. Le premier tour a lieu une période plus tard, pas tout de suite : l'écran
     * vient de se construire avec les valeurs du démarrage.
     */
    private void start() {
        // onResume revient à chaque retour sur l'écran : sans cette ligne chaque retour empilait un
        // minuteur de plus, qu'aucun appel n'arrêtait
        stop();
        final long period = ServerPollState.periodMillis(fonctionUserPreferences.getTimeRefresh());
        timer = new Timer("t8Refresh", true);             // en fil démon : il n'empêche pas l'arrêt du processus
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
                        // la réponse peut arriver après la fermeture de l'écran : pas de dialogue sur une fenêtre morte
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
