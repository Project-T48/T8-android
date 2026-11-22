package com.project_t48.t8.identity;

import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;

import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T7.part.meshDocument;

/**
 * The device key of this installation for the identity (HiF IDENTITY.md §5.7): an Ed25519 key made on the phone and
 * never sent, whose public half the master lists in the card. It signs the consent to an emergency migration.
 *
 * <p>Its own key, not the one of the serverless groups: those files have their own writer, and the two keys need not
 * be the same (HiF only checks that the consent is signed by a key of the card). Encrypted, erased at logout: the next
 * login by password registers a new one, which replaces the old one in the card.
 */
public final class IdentityDevice {

    private IdentityDevice() {
    }

    /** The key, made now if the phone has none. */
    @WorkerThread
    @NonNull
    public static synchronized meshDocument.key key() {
        final String kept = fonctionUserPreferences.getIdentityDevice();
        if (kept != null) {
            try {
                return meshDocument.key.of(meshDocument.fromBase64url(kept));
            } catch (IllegalArgumentException unreadable) {
                // a file of another version: a new key replaces it
            }
        }
        final meshDocument.key created = meshDocument.key.generate();
        fonctionUserPreferences.setIdentityDevice(meshDocument.base64url(created.seed()));
        return created;
    }
}
