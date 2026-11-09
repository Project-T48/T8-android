package com.project_t48.t8.client;

import android.content.Context;

import androidx.annotation.NonNull;

import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.api.resources;

/**
 * Le client de HiF, monté une fois pour toute l'application.
 *
 * <p>Trois lignes suffisent à brancher T7 : une adresse, un stockage, et les deux transports
 * d'Android. Tout ce que faisaient les trente-cinq {@code javaCall*} et {@code webSocketHiF} —
 * chiffrer chaque paramètre, poser les en-têtes, ouvrir l'enveloppe de réponse, tenir la session —
 * vit maintenant dans T7 et se partage avec les autres hôtes.
 *
 * <pre>{@code
 * var outcome = t8Client.get(context).accounts().login(email, password);
 * if (outcome.successful()) { ... } else { afficher(outcome.reason()); }
 * }</pre>
 *
 * <p><strong>Les appels bloquent</strong> : ils partent sur le réseau. Ils doivent être faits hors
 * du thread principal — l'application a déjà ses exécuteurs pour cela. T7 ne s'en charge pas, faute
 * de connaître la notion de thread d'affichage de son hôte.
 */
public final class t8Client {

    /**
     * Le client et l'adresse qui l'a bâti, publiés ensemble : deux champs lus séparément pouvaient
     * donner l'ancien client avec la nouvelle adresse pendant qu'un autre fil les remplaçait.
     */
    private record Holder(String url, clientT7 client) {
    }

    private static volatile Holder holder;

    private t8Client() {
    }

    /**
     * Le client partagé. Bâti au premier appel : son pool de connexions n'a d'intérêt que réutilisé.
     *
     * <p>L'adresse vient des réglages — l'application laisse choisir entre alpha, bêta et release.
     * Elle était codée en dur ici, ce qui rendait ce choix sans effet ; le client se reconstruit
     * donc quand elle change. En {@code https://} obligatoirement : T7 refuse une adresse en clair,
     * le chiffrement de la charge transportant sa propre clé.
     */
    public static clientT7 get(@NonNull Context context) {
        final String base = fonctionUserPreferences.getBaseUrl();

        Holder current = holder;
        if (current == null || !base.equals(current.url())) {
            synchronized (t8Client.class) {
                current = holder;
                if (current == null || !base.equals(current.url())) {
                    final clientT7 client = new clientT7(
                            base,
                            new sessionStorageAndroid(context),
                            new httpCallOkHttp(),
                            new wsConnectionOkHttp());
                    // les incidents techniques (réseau, HTTP, déchiffrement) : journal et écran d'erreur
                    client.incidents(com.project_t48.t8.fonction.CallFailureText::incident);
                    current = new Holder(base, client);
                    holder = current;
                }
            }
        }
        return current.client();
    }

    /**
     * The files of HiF's resource server, on the same base address as every other call: the one place
     * the application takes that address from. Pure, so it is safe to call on the main thread.
     */
    @NonNull
    public static resources resources(@NonNull Context context) {
        return get(context).resources();
    }
}
