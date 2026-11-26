package com.project_t48.t8.client;

import android.content.Context;

import androidx.annotation.NonNull;

import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.api.resources;
import com.projectt48.T7.api.restAccounts;
import com.projectt48.T7.net.Network;

/**
 * Le client de HiF, monté une fois pour toute l'application.
 *
 * <p>Trois lignes suffisent à brancher T7 : une adresse, un stockage, et le réseau de l'application
 * ({@link #network()}). Tout ce que faisaient les trente-cinq {@code javaCall*} et {@code webSocketHiF} —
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
    private record Holder(String url, clientT7 client, restAccounts rest) {
    }

    /** Le realm des comptes T8 dans T10. */
    public static final String REALM = "HiF";

    private static volatile Holder holder;

    /**
     * The one network of the application (HiF T8-VERS-T7.md, phase 1): every client of every server, the uploads,
     * the map, and the display libraries that borrow its OkHttp client share its pool of connections.
     */
    private static final Network NETWORK = Network.create(new LogcatJournal());

    /** The network of the application, for each {@code clientT7} it builds and the libraries that need a client. */
    @NonNull
    public static Network network() {
        return NETWORK;
    }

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
        return holderOf(context).client();
    }

    /** La connexion par T10-rest, sur le même serveur et le même stockage que {@link #get}. */
    @NonNull
    public static restAccounts rest(@NonNull Context context) {
        return holderOf(context).rest();
    }

    /** Le client de HiF et celui de T10-rest, bâtis ensemble pour l'adresse des réglages. */
    private static Holder holderOf(@NonNull Context context) {
        final String base = fonctionUserPreferences.getBaseUrl();

        Holder current = holder;
        if (current == null || !base.equals(current.url())) {
            synchronized (t8Client.class) {
                current = holder;
                if (current == null || !base.equals(current.url())) {
                    final sessionStorageAndroid storage = new sessionStorageAndroid(context);
                    final clientT7 client = new clientT7(base, storage, NETWORK);
                    // les incidents techniques (réseau, HTTP, déchiffrement) : journal et écran d'erreur
                    client.incidents(com.project_t48.t8.fonction.CallFailureText::incident);
                    // HiF en mode d'urgence ou en maintenance : « serveur en maintenance », vu sur chaque réponse et
                    // sur le flux, avec la fin annoncée par l'administration
                    client.maintenance().listener((active, retryAfter) ->
                            ServerMaintenance.changed(active, retryAfter, client.maintenance().until()));
                    // the minimum version of T8 (HiF APRES-TESTS.md §13): sent on every call, a refusal shows the
                    // update screen
                    client.obsolete().clientVersion(com.project_t48.t8.BuildConfig.VERSION_CODE);
                    client.obsolete().listener(ServerVersion::refused);
                    // the public address of the server, read on its card (HiF APRES-TESTS.md §22): sent on every call,
                    // so that another server answering at this address refuses instead of answering; read again now
                    client.origin().expect(MainOrigin.expected(base));
                    final Context app = context.getApplicationContext();
                    com.project_t48.t8.fonction.UiExecutors.io().execute(() -> {
                        try {
                            MainOrigin.refresh(app, base, client);
                        } catch (RuntimeException e) {
                            android.util.Log.w("t8Client", "adresse publique du serveur : " + e);
                        }
                    });
                    // la connexion par T10-rest, et la rouverture de ses sessions (jeton t10r_) branchée dès le
                    // premier appel : après un redémarrage de l'application, le premier 401 doit déjà la trouver
                    final restAccounts rest = client.rest(REALM);
                    // each refusal of T10-rest with its HTTP status and code, in Logcat (tag T7) and for the error
                    // screen (HiF JOURNAL-CONNEXION.md, C)
                    rest.incidents(com.project_t48.t8.fonction.CallFailureText::incident);
                    current = new Holder(base, client, rest);
                    holder = current;
                }
            }
        }
        return current;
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
