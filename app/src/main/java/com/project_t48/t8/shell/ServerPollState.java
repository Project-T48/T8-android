package com.project_t48.t8.shell;

/**
 * Ce que le sondage du serveur retient d'un passage à l'autre pour ne rien annoncer deux fois, et la
 * période entre deux passages.
 *
 * <h2>Pourquoi</h2>
 * Sondé toutes les trente secondes, le serveur répondait mal de deux façons (AC-04) : hors ligne,
 * chaque tentative empilait la même carte d'erreur ; tant que l'application était plus ancienne que le
 * serveur, la fenêtre « nouvelle version » revenait à chaque sondage. Les deux règles tiennent ici,
 * sans réseau ni écran, et se testent.
 *
 * <p>L'état est celui d'un écran : il repart à zéro avec lui. C'est voulu pour l'erreur (le bandeau
 * qui la porte repart vide) ; pour la version, la fenêtre peut donc revenir une fois après une
 * rotation, trente secondes plus tard.
 *
 * <p>Pas de verrou : l'état n'est touché que par le fil d'affichage, où {@code t8Call} rend ses
 * réponses.
 */
public final class ServerPollState {

    /**
     * La période par défaut, quand le réglage n'en donne pas de valable.
     */
    static final int DEFAULT_SECONDS = 30;

    private static final int NO_VERSION = -1;

    private boolean lastFailed;
    private int announcedVersion = NO_VERSION;

    /**
     * La période du sondage, en millisecondes.
     *
     * @param refreshSeconds le réglage de l'utilisateur ; zéro ou moins (réglage absent, ou abîmé :
     *                       une période négative faisait lever {@code Timer.scheduleAtFixedRate})
     *                       donne la période par défaut
     */
    public static long periodMillis(int refreshSeconds) {
        return (refreshSeconds <= 0 ? DEFAULT_SECONDS : refreshSeconds) * 1000L;
    }

    /**
     * Le serveur a répondu : une panne ultérieure sera de nouveau annoncée.
     */
    public void onSuccess() {
        lastFailed = false;
    }

    /**
     * Le serveur n'a pas répondu.
     *
     * @return vrai si cet échec est à annoncer : c'est le premier depuis la dernière réponse
     */
    public boolean onFailure() {
        if (lastFailed) return false;
        lastFailed = true;
        return true;
    }

    /**
     * Décide si la fenêtre « nouvelle version » est à montrer, et note qu'elle l'a été.
     *
     * @param installed le numéro de version de l'application
     * @param server    le numéro de version que le serveur vient d'annoncer
     * @return vrai si le serveur est plus récent et que cette version-là n'a pas déjà été annoncée
     */
    public boolean announceVersion(int installed, int server) {
        if (installed >= server || announcedVersion == server) return false;
        announcedVersion = server;
        return true;
    }
}
