package com.project_t48.t8.client;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.fonctionSecretCipher;
import com.projectt48.T7.interfaces.sessionStorage;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Où T8 range les jetons que lui remet le serveur.
 *
 * <p>T7 ne décide pas de cet endroit : il décrit le besoin, l'hôte choisit. Ici, un fichier de
 * préférences dédié plutôt que celui de l'application — un secret de session n'a rien à faire au
 * milieu des réglages d'affichage, et un effacement de session ne doit pas emporter le reste.
 *
 * <h2>Chiffrement au repos</h2>
 * Les jetons sont chiffrés par une clé de l'Android Keystore ({@link fonctionSecretCipher}) avant
 * d'être écrits : un accès root ou une sauvegarde de l'appareil ne donne plus que des valeurs
 * inutilisables ailleurs. Une valeur écrite en clair par une version précédente est lue telle
 * quelle, puis rechiffrée aussitôt. Si le Keystore refuse, le jeton reste en mémoire pour la
 * durée du processus et n'est jamais écrit en clair — l'utilisateur se reconnectera au prochain
 * lancement.
 *
 * <p>La valeur en clair est gardée en mémoire (partagée entre les instances, que {@code t8Client}
 * reconstruit quand l'adresse du serveur change) : T7 relit le jeton à chaque appel, déchiffrer à
 * chaque fois n'aurait aucun intérêt.
 */
public final class sessionStorageAndroid implements sessionStorage {

    private static final String TAG = "sessionStorageAndroid";

    private static final String FILE = "t7-session";
    private static final String KEY_SESSION = "sessionToken";
    private static final String KEY_DEVICE = "deviceToken";
    /** Le jeton qui rouvre une session perdue sans mot de passe : le plus durable des trois, chiffré comme eux. */
    private static final String KEY_RENEWAL = "renewalToken";

    private static final ConcurrentHashMap<String, String> memory = new ConcurrentHashMap<>();

    private final SharedPreferences preferences;

    public sessionStorageAndroid(Context context) {
        this.preferences = preferencesOf(context);
    }

    private static SharedPreferences preferencesOf(@NonNull Context context) {
        return context.getApplicationContext().getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    /**
     * Efface les trois jetons, en mémoire comme sur disque : le jeton de session, celui de renouvellement et
     * celui de l'appareil. Pour une déconnexion, T7 garde le dernier ; ceci sert à la remise à zéro.
     */
    public static void clear(@NonNull Context context) {
        memory.clear();
        preferencesOf(context).edit().clear().commit();
    }

    @Override
    @Nullable
    public String sessionToken() {
        return read(KEY_SESSION);
    }

    @Override
    public void sessionToken(@Nullable String token) {
        write(KEY_SESSION, token);
    }

    @Override
    @Nullable
    public String deviceToken() {
        return read(KEY_DEVICE);
    }

    @Override
    public void deviceToken(@Nullable String token) {
        write(KEY_DEVICE, token);
    }

    @Override
    @Nullable
    public String renewalToken() {
        return read(KEY_RENEWAL);
    }

    @Override
    public void renewalToken(@Nullable String token) {
        write(KEY_RENEWAL, token);
    }

    @Nullable
    private String read(@NonNull String key) {
        final String known = memory.get(key);
        if (known != null) return known;

        final String stored = preferences.getString(key, null);
        if (stored == null) return null;

        final String plain;
        final boolean legacy = !fonctionSecretCipher.isSealed(stored);
        if (legacy) {
            plain = stored;
        } else {
            // illisible (clé perdue, valeur d'un autre appareil) : traité comme absent. La valeur
            // n'est pas effacée ici — un échec passager du Keystore ne doit pas déconnecter.
            plain = fonctionSecretCipher.open(stored, key);
            if (plain == null) return null;
        }

        memory.put(key, plain);
        // une valeur écrite en clair par une version précédente est rechiffrée dès sa lecture
        if (legacy) write(key, plain);
        return plain;
    }

    /**
     * Écriture synchrone : T7 relit le jeton à l'appel suivant, qui peut partir d'un autre thread
     * dans la milliseconde. {@code apply()} ne garantirait pas qu'il soit déjà là.
     */
    private void write(@NonNull String key, @Nullable String value) {
        final SharedPreferences.Editor editor = preferences.edit();
        if (value == null) {
            memory.remove(key);
            editor.remove(key);
        } else {
            memory.put(key, value);
            final String sealed = fonctionSecretCipher.seal(value, key);
            if (sealed != null) {
                editor.putString(key, sealed);
            } else {
                // jamais en clair : la valeur ne survivra pas au processus
                Log.w(TAG, "jeton non écrit : chiffrement indisponible");
                editor.remove(key);
            }
        }
        editor.commit();
    }
}
