package com.project_t48.t8.client;

import android.content.Context;

import androidx.annotation.NonNull;

import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.webSocket.webSocketHiF;

/**
 * La déconnexion volontaire de l'utilisateur.
 *
 * <p>Elle ferme le flux, efface le jeton de session par la déconnexion de T7 — qui garde le jeton
 * d'appareil, lequel désigne l'appareil et non une session —, puis efface ce que T8 tient de
 * secret : la clé privée du flux et les clés des groupes. L'identité courante est oubliée, de sorte
 * que le prochain lancement passe par l'écran de connexion.
 *
 * <p>Une remise à zéro complète, jeton d'appareil compris, est celle de
 * {@link fonctionUserPreferences#removeAllPreferences(Context)}.
 *
 * <p>Le réseau n'est pas touché : T7 ne fait que vider son stockage local. L'appel peut donc se
 * faire depuis le fil d'affichage.
 */
public final class sessionLogout {

    private sessionLogout() {
    }

    public static void run(@NonNull Context context) {
        webSocketHiF.disconnect();
        t8Client.get(context).accounts().logout();
        fonctionUserPreferences.purgeSecrets();
        fonctionUserPreferences.setIdUserCurrent(null);
    }
}
