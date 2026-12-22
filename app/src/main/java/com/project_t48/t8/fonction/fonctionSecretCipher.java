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
 * Encrypts T8's secrets at rest: session tokens, the stream's private key, the groups' keys.
 *
 * <p>The AES-256 key lives in the Android Keystore: it does not leave the device, and does not follow a backup or a
 * transfer — values encrypted on another device are unreadable there, which is intended. The encryption is AES/GCM;
 * each value carries its own initialisation vector, and a label (the name of the slot) is bound to the data: a value
 * copied from one slot to another can no longer be decrypted.
 *
 * <p>{@code androidx.security-crypto} is no longer maintained: this class only uses {@code javax.crypto} and the
 * Keystore, without a dependency.
 *
 * <h2>Format</h2>
 * {@code t8s1:} followed by the base 64 of {@code [IV length][IV][ciphertext + GCM tag]}. The prefix distinguishes an
 * encrypted value from a value written in clear by an old version, which the callers still read before encrypting it
 * again.
 *
 * <p>If the Keystore refuses, {@link #seal} returns {@code null}: the caller must then write nothing in clear.
 */
public final class fonctionSecretCipher {

    private static final String TAG = "fonctionSecretCipher";

    private static final String ANDROID_KEYSTORE = "AndroidKeyStore";
    private static final String KEY_ALIAS = "t8_secrets_v1";
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_TAG_BITS = 128;
    private static final int IV_BYTES = 12;

    /**
     * Start of any value encrypted by this class.
     */
    static final String PREFIX = "t8s1:";

    @Nullable
    private static SecretKey cachedKey;

    private fonctionSecretCipher() {
    }

    /**
     * Was this value encrypted by {@link #seal}?
     */
    public static boolean isSealed(@Nullable String stored) {
        return stored != null && stored.startsWith(PREFIX);
    }

    /**
     * Encrypts a value.
     *
     * @param label the value's slot — it must be the same for decryption
     * @return the encrypted value, or {@code null} if the Keystore cannot be used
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
            // a Keystore key that has become unusable is loaded again at the next attempt
            forgetKey();
            Log.w(TAG, "chiffrement impossible : " + e);
            return null;
        }
    }

    /**
     * Decrypts a value encrypted by {@link #seal}.
     *
     * @return the value, or {@code null} if it is unreadable — altered, coming from another slot or another device,
     *         or key lost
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
     * The Keystore key, created at first use.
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
