package com.project_t48.t8.fonction;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.Key;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

/**
 * Chiffre les secrets de T8 au repos : jetons de session, clé privée du flux, clés des groupes.
 *
 * <p>La clé AES-256 vit dans l'Android Keystore : elle ne sort pas de l'appareil, et ne suit pas
 * une sauvegarde ou un transfert — les valeurs chiffrées d'un autre appareil y sont illisibles, ce
 * qui est voulu. Le chiffrement est AES/GCM ; chaque valeur porte son propre vecteur
 * d'initialisation, et une étiquette (le nom de l'emplacement) est liée aux données : une valeur
 * recopiée d'un emplacement à un autre ne se déchiffre plus.
 *
 * <p>{@code androidx.security-crypto} n'est plus maintenue : cette classe n'utilise que
 * {@code javax.crypto} et le Keystore, sans dépendance.
 *
 * <h2>Format</h2>
 * {@code t8s1:} suivi de la base 64 de {@code [longueur du IV][IV][texte chiffré + étiquette GCM]}.
 * Le préfixe distingue une valeur chiffrée d'une valeur écrite en clair par une ancienne version,
 * que les appelants lisent encore avant de la rechiffrer.
 *
 * <p>Si le Keystore refuse, {@link #seal} rend {@code null} : l'appelant ne doit alors rien écrire
 * en clair.
 */
public final class fonctionSecretCipher {

    private static final String TAG = "fonctionSecretCipher";

    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "t8_secrets_v1";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_BITS = 128;
    private static final int IV_BYTES = 12;

    /**
     * Début de toute valeur chiffrée par cette classe.
     */
    static final String PREFIX = "t8s1:";

    @Nullable
    private static SecretKey cachedKey;

    private fonctionSecretCipher() {
    }

    /**
     * Cette valeur a-t-elle été chiffrée par {@link #seal} ?
     */
    public static boolean isSealed(@Nullable String stored) {
        return stored != null && stored.startsWith(PREFIX);
    }

    /**
     * Chiffre une valeur.
     *
     * @param label l'emplacement de la valeur — il doit être le même au déchiffrement
     * @return la valeur chiffrée, ou {@code null} si le Keystore ne peut pas servir
     */
    @Nullable
    public static String seal(@NonNull String plain, @NonNull String label) {
        try {
            final Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, key());
            cipher.updateAAD(label.getBytes(StandardCharsets.UTF_8));
            final byte[] iv = cipher.getIV();
            final byte[] encrypted = cipher.doFinal(plain.getBytes(StandardCharsets.UTF_8));

            final byte[] out = new byte[1 + iv.length + encrypted.length];
            out[0] = (byte) iv.length;
            System.arraycopy(iv, 0, out, 1, iv.length);
            System.arraycopy(encrypted, 0, out, 1 + iv.length, encrypted.length);
            return PREFIX + Base64.encodeToString(out, Base64.NO_WRAP);
        } catch (GeneralSecurityException | IOException | RuntimeException e) {
            // une clé du Keystore devenue inutilisable est rechargée au prochain essai
            forgetKey();
            Log.w(TAG, "chiffrement impossible : " + e);
            return null;
        }
    }

    /**
     * Déchiffre une valeur chiffrée par {@link #seal}.
     *
     * @return la valeur, ou {@code null} si elle est illisible — altérée, venue d'un autre
     * emplacement ou d'un autre appareil, ou clé perdue
     */
    @Nullable
    public static String open(@NonNull String stored, @NonNull String label) {
        if (!isSealed(stored)) return null;
        try {
            final byte[] raw = Base64.decode(stored.substring(PREFIX.length()), Base64.NO_WRAP);
            if (raw.length <= 1 + IV_BYTES || (raw[0] & 0xff) != IV_BYTES) return null;

            final Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, key(), new GCMParameterSpec(GCM_TAG_BITS, raw, 1, IV_BYTES));
            cipher.updateAAD(label.getBytes(StandardCharsets.UTF_8));
            final byte[] plain = cipher.doFinal(raw, 1 + IV_BYTES, raw.length - 1 - IV_BYTES);
            return new String(plain, StandardCharsets.UTF_8);
        } catch (GeneralSecurityException | IOException | RuntimeException e) {
            forgetKey();
            Log.w(TAG, "déchiffrement impossible : " + e);
            return null;
        }
    }

    /**
     * La clé du Keystore, créée à la première utilisation.
     */
    @NonNull
    private static synchronized SecretKey key() throws GeneralSecurityException, IOException {
        if (cachedKey != null) return cachedKey;

        final KeyStore keyStore = KeyStore.getInstance(ANDROID_KEYSTORE);
        keyStore.load(null);
        final Key existing = keyStore.getKey(KEY_ALIAS, null);
        if (existing instanceof SecretKey) {
            cachedKey = (SecretKey) existing;
            return cachedKey;
        }

        final KeyGenerator generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE);
        generator.init(new KeyGenParameterSpec.Builder(KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build());
        cachedKey = generator.generateKey();
        return cachedKey;
    }

    private static synchronized void forgetKey() {
        cachedKey = null;
    }
}
