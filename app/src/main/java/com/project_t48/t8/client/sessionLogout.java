package com.project_t48.t8.client;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import androidx.annotation.NonNull;

import com.project_t48.t8.T8Context;
import com.project_t48.t8.activity.activityFirst;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.service.serviceGroup;
import com.project_t48.t8.service.serviceStartWebSocket;
import com.project_t48.t8.webSocket.webSocketHiF;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.api.restAccounts;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * La déconnexion volontaire de l'utilisateur.
 *
 * <p>Elle ferme le flux, efface les jetons de session et de renouvellement par la déconnexion de T7 — qui garde le jeton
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
 * <p>Le serveur oublie aussi la session et son jeton de renouvellement ({@code revokeSession}), sur un fil à
 * part : l'appel peut donc se faire depuis le fil d'affichage, comme les effacements lourds qui partent eux
 * aussi sur un autre fil.
 */
public final class sessionLogout {

    /** Le préfixe des jetons de session de T10-rest. */
    private static final String T10_SESSION_PREFIX = "t10s_";

    private sessionLogout() {
    }

    /** Le fil des révocations : la déconnexion part du fil d'affichage, la révocation est un appel réseau. */
    private static final ExecutorService revoker = Executors.newSingleThreadExecutor(runnable -> {
        final Thread thread = new Thread(runnable, "t8Revoke");
        thread.setDaemon(true);
        return thread;
    });

    public static void run(@NonNull Context context) {
        // le client du serveur qui a émis les jetons, pris avant tout : après un changement de serveur, le réglage
        // désigne déjà le suivant, à qui ces jetons ne doivent jamais être envoyés
        final clientT7 client = t8Client.get(context);
        final restAccounts rest = t8Client.rest(context);
        final sessionStorageAndroid storage = new sessionStorageAndroid(context);
        final String sessionToken = storage.sessionToken();
        final String renewalToken = storage.renewalToken();

        webSocketHiF.stop();
        // the streams and sessions on the other instances end with the account (HiF APRES-TESTS.md §20)
        com.project_t48.t8.instances.AppInstances.clear();
        // the links of the serverless groups close, and their files are erased (owner, 2026-11-15)
        com.project_t48.t8.mesh.MeshHost.stop(context);
        client.accounts().logout();
        // sans cela, une copie du jeton de renouvellement resterait valable jusqu'à son échéance. Un échec (réseau
        // coupé) n'empêche pas la déconnexion locale, déjà faite
        revoker.execute(() -> {
            try {
                if (sessionToken != null && sessionToken.startsWith(T10_SESSION_PREFIX)) {
                    // une session de T10 : T10 la ferme et révoque avec elle son jeton de renouvellement
                    rest.revoke(sessionToken);
                } else {
                    client.accounts().revoke(sessionToken, renewalToken);
                }
            } catch (RuntimeException e) {
                Log.w("sessionLogout", "révocation sur le serveur : " + e);
            }
        });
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
