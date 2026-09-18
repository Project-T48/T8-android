package com.project_t48.t8.client;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;

import com.projectt48.T7.interfaces.sessionStorage;

/**
 * Où T8 range les jetons que lui remet le serveur.
 *
 * <p>T7 ne décide pas de cet endroit : il décrit le besoin, l'hôte choisit. Ici, un fichier de
 * préférences dédié plutôt que celui de l'application — un secret de session n'a rien à faire au
 * milieu des réglages d'affichage, et un effacement de session ne doit pas emporter le reste.
 *
 * <h2>Ce que ce stockage ne protège pas</h2>
 * Les préférences sont lisibles par quiconque obtient un accès root ou une sauvegarde non chiffrée
 * de l'appareil. Le jeton de session n'y survit qu'une semaine d'inactivité, et le serveur le
 * révoque à chaud, mais un chiffrement au repos serait mieux. Il n'est pas mis ici faute d'une
 * solution maintenue côté Android — {@code androidx.security-crypto} ne l'est plus. À trancher
 * avant mise en production.
 */
public final class sessionStorageAndroid implements sessionStorage {

    private static final String FILE = "t7-session";
    private static final String KEY_SESSION = "sessionToken";
    private static final String KEY_DEVICE = "deviceToken";

    private final SharedPreferences preferences;

    public sessionStorageAndroid(Context context) {
        this.preferences = context.getApplicationContext()
                .getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    @Override
    @Nullable
    public String sessionToken() {
        return preferences.getString(KEY_SESSION, null);
    }

    @Override
    public void sessionToken(@Nullable String token) {
        write(KEY_SESSION, token);
    }

    @Override
    @Nullable
    public String deviceToken() {
        return preferences.getString(KEY_DEVICE, null);
    }

    @Override
    public void deviceToken(@Nullable String token) {
        write(KEY_DEVICE, token);
    }

    /**
     * Écriture synchrone : T7 relit le jeton à l'appel suivant, qui peut partir d'un autre thread
     * dans la milliseconde. {@code apply()} ne garantirait pas qu'il soit déjà là.
     */
    private void write(String key, @Nullable String value) {
        final SharedPreferences.Editor editor = preferences.edit();
        if (value == null) editor.remove(key);
        else editor.putString(key, value);
        editor.commit();
    }
}
