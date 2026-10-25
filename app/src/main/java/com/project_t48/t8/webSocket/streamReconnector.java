package com.project_t48.t8.webSocket;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.T8Context;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

/**
 * Le rythme des tentatives de reconnexion du flux, une fois qu'un flux qui marchait est perdu.
 *
 * <p>Cette classe ne sait pas se connecter : elle décide quand {@code webSocketHiF} doit essayer.
 * Les délais doublent (2, 4, 8, 16, 32 puis 60 s, avec une gigue de 20 % pour que les appareils
 * coupés ensemble ne reviennent pas ensemble), et les tentatives sont bornées : au-delà de
 * {@link #MAX_ATTEMPTS} il n'y a plus de minuteur. Seul un retour du réseau — la liaison perdue puis
 * revenue, ou changée de Wi-Fi à 4G — remet alors le compte à zéro et réessaie.
 *
 * <p>Une fermeture voulue ({@link #stop()}) ou un flux qui ne s'est jamais établi n'est jamais
 * relancé : on ne reconnecte que ce qui marchait.
 */
final class streamReconnector {

    private static final String TAG = "streamReconnector";

    /**
     * Les délais entre deux tentatives, en secondes : le dernier se répète.
     */
    private static final long[] DELAYS_S = {2, 4, 8, 16, 32, 60};

    /**
     * Le nombre de tentatives à minuteur, après quoi seul un retour du réseau relance.
     */
    static final int MAX_ATTEMPTS = 8;

    /**
     * Le répit laissé au réseau qui revient, le temps que la résolution des noms soit prête.
     */
    private static final long NETWORK_BACK_DELAY_MS = 1500;

    /**
     * Ce qu'il faut remettre en place quand le flux revient après une perte.
     */
    static final class Recovery {
        final boolean afterLoss;
        final boolean bubbleWasAlive;

        Recovery(boolean afterLoss, boolean bubbleWasAlive) {
            this.afterLoss = afterLoss;
            this.bubbleWasAlive = bubbleWasAlive;
        }
    }

    private final Runnable attempt;

    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor(runnable -> {
        final Thread thread = new Thread(runnable, "t8WsReconnect");
        thread.setDaemon(true);
        return thread;
    });

    private final Object lock = new Object();

    /**
     * Vrai depuis qu'un flux s'est établi et tant que personne ne l'a fermé exprès.
     */
    private boolean wanted = false;
    /**
     * Vrai quand la perte a déjà été annoncée : les échecs des tentatives qui suivent restent muets.
     */
    private boolean announced = false;
    /**
     * Vrai si un flux a été perdu depuis la dernière ouverture réussie.
     */
    private boolean lostBefore = false;
    /**
     * Vrai si la bulle tournait quand le flux est tombé : elle reviendra avec lui.
     */
    private boolean bubbleAlive = false;
    private int attempts = 0;

    @Nullable
    private ScheduledFuture<?> pending;
    @Nullable
    private ConnectivityManager.NetworkCallback callback;
    @Nullable
    private Network known;
    private boolean networkLost = false;

    /**
     * @param attempt ce que fait une tentative : rouvrir le flux. Appelée sur le fil du minuteur.
     */
    streamReconnector(@NonNull Runnable attempt) {
        this.attempt = attempt;
    }

    /**
     * Le flux est établi (la clé privée de session est arrivée) : on le veut ouvert, et les tentatives
     * repartent de zéro.
     *
     * @return ce qu'il y a à remettre en place si ce flux fait suite à une perte
     */
    @NonNull
    Recovery established() {
        synchronized (lock) {
            final Recovery recovery = new Recovery(lostBefore, bubbleAlive);
            wanted = true;
            resetLocked();
            return recovery;
        }
    }

    /**
     * Le flux a été fermé exprès, ou ne doit plus l'être : plus aucune tentative.
     */
    void stop() {
        synchronized (lock) {
            wanted = false;
            resetLocked();
        }
    }

    /**
     * Une relance demandée par l'utilisateur ou par l'écran : le compte des tentatives repart de zéro
     * et un minuteur en attente est abandonné — la connexion en cours le remplace.
     */
    void manualStart() {
        synchronized (lock) {
            attempts = 0;
            cancelPendingLocked();
        }
    }

    /**
     * Relance tout de suite, quel que soit l'état du flux : la perte n'est pas annoncée, on la veut.
     */
    void restart(boolean bubbleWasAlive) {
        synchronized (lock) {
            wanted = true;
            announced = true;
            lostBefore = true;
            bubbleAlive |= bubbleWasAlive;
            attempts = 0;
            scheduleLocked(0);
        }
    }

    /**
     * Le flux est perdu pour une raison qui peut passer : programme la tentative suivante, et surveille
     * le retour du réseau.
     *
     * @param bubbleWasAlive vrai si la bulle tournait au moment de la perte
     * @return faux si le flux n'a pas à être relancé — il n'a jamais marché, ou on l'a fermé exprès —,
     * et que l'appelant doit donc traiter la perte comme définitive
     */
    boolean lost(boolean bubbleWasAlive) {
        synchronized (lock) {
            if (!wanted) return false;

            lostBefore = true;
            bubbleAlive |= bubbleWasAlive;
            registerNetworkCallbackLocked();
            if (attempts < MAX_ATTEMPTS) scheduleLocked(nextDelayMs());
            return true;
        }
    }

    /**
     * Vrai la première fois que la perte d'une série est annoncée à l'utilisateur : les tentatives
     * qui échouent ensuite ne rejouent ni le son d'échec ni les écrans d'erreur.
     */
    boolean claimAnnouncement() {
        synchronized (lock) {
            if (announced) return false;
            announced = true;
            return true;
        }
    }

    /**
     * Abandonne les minuteurs : la relance est impossible pour l'instant (l'application n'a plus le
     * droit de démarrer le service au premier plan). Un retour du réseau réessaiera.
     */
    void giveUp() {
        synchronized (lock) {
            attempts = MAX_ATTEMPTS;
            cancelPendingLocked();
        }
    }

    // =====================================================================
    // Interne
    // =====================================================================

    private void resetLocked() {
        announced = false;
        lostBefore = false;
        bubbleAlive = false;
        attempts = 0;
        cancelPendingLocked();
        unregisterNetworkCallbackLocked();
    }

    private long nextDelayMs() {
        final long base = DELAYS_S[Math.min(attempts, DELAYS_S.length - 1)] * 1000;
        return base + ThreadLocalRandom.current().nextLong(base / 5 + 1);
    }

    private void scheduleLocked(long delayMs) {
        cancelPendingLocked();
        attempts++;
        pending = timer.schedule(this::fire, delayMs, TimeUnit.MILLISECONDS);
    }

    private void cancelPendingLocked() {
        if (pending != null) {
            pending.cancel(false);
            pending = null;
        }
    }

    private void fire() {
        synchronized (lock) {
            pending = null;
            if (!wanted) return;
        }
        try {
            attempt.run();
        } catch (RuntimeException e) {
            // une tentative qui échoue sans même ouvrir le flux n'appellera pas onError : la suivante
            // se programme ici
            Log.w(TAG, "tentative de reconnexion : " + e);
            lost(false);
        }
    }

    /**
     * Le réseau est revenu : la série repart du début, après un court répit.
     */
    private void networkBack() {
        synchronized (lock) {
            if (!wanted) return;
            attempts = 0;
            scheduleLocked(NETWORK_BACK_DELAY_MS);
        }
    }

    private void registerNetworkCallbackLocked() {
        if (callback != null) return;

        final Context context = T8Context.getAppContext();
        final ConnectivityManager manager = context != null
                ? (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE) : null;
        if (manager == null) return;

        final ConnectivityManager.NetworkCallback created = new ConnectivityManager.NetworkCallback() {
            @Override
            public void onAvailable(@NonNull Network network) {
                // à l'inscription, le système rappelle le réseau déjà là : ce n'est pas un retour. Seul
                // compte un réseau revenu après avoir été perdu, ou un autre réseau que celui connu.
                final boolean back;
                synchronized (lock) {
                    back = networkLost || (known != null && !network.equals(known));
                    known = network;
                    networkLost = false;
                }
                if (back) networkBack();
            }

            @Override
            public void onLost(@NonNull Network network) {
                synchronized (lock) {
                    networkLost = true;
                }
            }
        };
        try {
            known = null;
            networkLost = false;
            manager.registerDefaultNetworkCallback(created);
            callback = created;
        } catch (RuntimeException e) {
            Log.w(TAG, "surveillance du réseau impossible : " + e);
        }
    }

    private void unregisterNetworkCallbackLocked() {
        final ConnectivityManager.NetworkCallback registered = callback;
        if (registered == null) return;

        callback = null;
        final Context context = T8Context.getAppContext();
        final ConnectivityManager manager = context != null
                ? (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE) : null;
        if (manager == null) return;
        try {
            manager.unregisterNetworkCallback(registered);
        } catch (RuntimeException ignored) {
            // déjà retiré
        }
    }
}
