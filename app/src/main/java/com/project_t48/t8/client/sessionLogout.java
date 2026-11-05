package com.project_t48.t8.client;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;

import androidx.annotation.NonNull;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.activity.activityFirst;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.service.serviceGroup;
import com.project_t48.t8.service.serviceStartWebSocket;
import com.project_t48.t8.webSocket.webSocketHiF;

/**
 * La déconnexion volontaire de l'utilisateur.
 *
 * <p>Elle ferme le flux, efface le jeton de session par la déconnexion de T7 — qui garde le jeton
 * d'appareil, lequel désigne l'appareil et non une session —, puis efface ce que T8 tient de
 * secret : la clé privée du flux et les clés des groupes. L'identité courante est oubliée, de sorte
 * que le prochain lancement passe par l'écran de connexion.
 *
 * <p>La session de chat est vidée ensuite : les profils, les avatars et les signalements qu'elle tient
 * sont ceux du compte quitté, et ne doivent pas être servis à celui qui se connectera ensuite dans le
 * même processus. Le flux est fermé avant, pour qu'il n'y écrive plus.
 *
 * <p>Enfin les données non secrètes du compte sont effacées du disque ({@link AccountDataPurge}) : les
 * listes de groupes, les informations du compte, les images en cache, les envois en attente. Les réglages
 * de l'appareil restent (voir {@link AccountData} pour la liste, et pourquoi).
 *
 * <p>Une remise à zéro complète, jeton d'appareil compris, est celle de
 * {@link fonctionUserPreferences#removeAllPreferences(Context)}.
 *
 * <p>Le réseau n'est pas touché : T7 ne fait que vider son stockage local (le jeton n'est pas révoqué
 * côté serveur). L'appel peut donc se faire depuis le fil d'affichage ; les effacements lourds partent
 * sur un autre fil.
 */
public final class sessionLogout {

    private sessionLogout() {
    }

    public static void run(@NonNull Context context) {
        webSocketHiF.stop();
        t8Client.get(context).accounts().logout();
        fonctionUserPreferences.purgeSecrets();
        fonctionUserPreferences.setIdUserCurrent(null);
        T8Context.session().clear();
        // les données non secrètes du compte (groupes, informations, images en cache, envois en attente) :
        // le compte suivant sur ce téléphone ne doit rien en trouver. Après le vidage de la session, que
        // le flux n'alimente plus.
        AccountDataPurge.run(context, true);
    }

    /**
     * Après {@link #run} : arrête les services de discussion, rend la main à l'écran de connexion (toute la
     * pile des écrans est vidée) et ferme l'activité courante. C'est ce que fait la déconnexion du menu, et ce
     * qui suit un changement de serveur (voir {@code SettingsFragment}).
     */
    public static void returnToLogin(@NonNull Activity activity) {
        activity.stopService(new Intent(activity, serviceGroup.class));
        activity.stopService(new Intent(activity, serviceStartWebSocket.class));
        activity.startActivity(new Intent(activity, activityFirst.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK));
        activity.finish();
    }
}
