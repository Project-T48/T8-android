package com.project_t48.t8.shell;

import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumWs;

/**
 * Ce que le bouton d'état du service global, dans l'en-tête du tiroir, annonce et propose.
 *
 * <h2>Pourquoi</h2>
 * {@code checkServiceGlobal} mêlait quatre branches (« connecté », « fin normale », « échec », « on ne
 * sait pas ») qui recopiaient trois fois le même écouteur « démarrer le service », prenaient leur texte
 * par position dans un tableau de ressources, et fermaient le flux depuis une méthode qui ne devait
 * que mettre un bouton à jour. La décision est ici, sans vue ni service, et se teste.
 *
 * <h2>Trois états, pas quatre</h2>
 * « Fin normale » et « on ne sait pas » affichaient déjà le même texte (« arrêté ») : ils ne
 * diffèrent que par la fermeture du flux, que {@link #mustCloseStream} porte à part.
 */
public enum ServiceUiState {

    /**
     * Le flux est ouvert : le bouton le ferme.
     */
    CONNECTED,

    /**
     * Le flux est fermé, ou pas encore ouvert : le bouton démarre le service.
     */
    STOPPED,

    /**
     * Le flux a échoué : le bouton démarre le service.
     */
    FAILED,

    /**
     * HiF refuses the stream because the keys of the account are unavailable (the key lock, HiF beta-83): T8 reconnects
     * by itself; the button starts the service, like a failure.
     */
    KEYS_UNAVAILABLE;

    /**
     * L'état à afficher.
     *
     * @param ready vrai si le flux est ouvert et sa clé de session reçue
     * @param exit  le motif de fin que le flux vient d'annoncer, ou {@code null} quand l'écran se
     *              contente de relire l'état
     */
    public static ServiceUiState of(boolean ready, @Nullable enumWs exit) {
        return of(ready, exit, false);
    }

    /**
     * @param keysRefused HiF refused the stream for the keys of the account and the keys have not come back yet
     */
    public static ServiceUiState of(boolean ready, @Nullable enumWs exit, boolean keysRefused) {
        if (ready) return CONNECTED;
        if (keysRefused) return KEYS_UNAVAILABLE;
        if (exit == enumWs.failureExitWs) return FAILED;
        return STOPPED;
    }

    /**
     * Vrai si le flux qui vient d'annoncer sa fin doit être refermé de bout en bout (services
     * arrêtés, clé de session effacée). Cela ne regarde pas l'affichage : l'appelant le fait avant de
     * montrer l'état, et seulement pour une fin annoncée.
     *
     * <p>Defect D7 (tests of 2026-11-25): a loss that T7 retries is announced once too (sound, failed state), and the
     * button took it for an end: it closed the stream, stopped the services and erased the session key, and the stream
     * never came back by itself after a restart of HiF. A retried loss leaves the stream to the retries.
     *
     * @param retrying true while T7 retries the stream that was lost
     */
    public static boolean mustCloseStream(boolean ready, @Nullable enumWs exit, boolean retrying) {
        return !ready && !retrying && (exit == enumWs.normalExitWs || exit == enumWs.failureExitWs);
    }
}
