package com.project_t48.t8.settings;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.enumClass.enumUrlBase;
import com.projectt48.T7.net.ServerAddress;

/**
 * Le serveur que T8 appelle, d'après les réglages : l'un des trois serveurs de T8, ou l'adresse que
 * l'utilisateur a saisie pour un serveur à lui.
 *
 * <p>Pure, pour être testée seule. Un serveur « personnalisé » dont l'adresse manque ou ne se lit pas (le
 * fichier de réglages a été modifié à la main) retombe sur {@code fallback} plutôt que de laisser T7 lever
 * une exception à chaque appel : l'écran des réglages ne l'enregistre jamais ainsi.
 */
public final class ServerChoice {

    private ServerChoice() {
    }

    /**
     * Did the installation choose a server of its own (on the master-server screen or in the settings)? A custom one
     * counts only with an address T7 accepts: otherwise {@link #baseUrl} falls back on the default server of the build.
     */
    public static boolean chosen(@Nullable enumUrlBase choice, @Nullable String custom) {
        if (choice == null) return false;
        return choice != enumUrlBase.custom || ServerAddress.check(custom).valid();
    }

    /**
     * Must T8 ask for the master server before any call (owner, 2026-11-22: nothing may call a server before it is
     * chosen)? A new installation (the flag set before the introduction), or nobody signed in and no server of its own:
     * an installation kept from an older T8, or one signed out. A signed-in account without a choice keeps the server
     * it lives on (HiF APRES-TESTS.md §7: existing installations keep their server).
     */
    public static boolean mustAskMaster(boolean pending, boolean chosen, boolean signedIn) {
        return pending || (!chosen && !signedIn);
    }

    /**
     * L'adresse de base HTTPS, terminée par une barre oblique.
     *
     * @param choice   le serveur choisi ; {@code null} pour un fichier qui n'en porte pas
     * @param custom   l'adresse saisie pour {@link enumUrlBase#custom}, ou {@code null}
     * @param fallback le serveur d'une installation qui n'a rien choisi
     */
    @NonNull
    public static String baseUrl(@Nullable enumUrlBase choice, @Nullable String custom, @NonNull enumUrlBase fallback) {
        if (choice == null) return fallback.getValue();
        if (choice != enumUrlBase.custom) return choice.getValue();

        final String url = ServerAddress.check(custom).url();
        return url != null ? url : fallback.getValue();
    }
}
