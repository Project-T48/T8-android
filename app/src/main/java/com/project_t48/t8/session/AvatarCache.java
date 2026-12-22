package com.project_t48.t8.session;

import android.graphics.Bitmap;

import androidx.annotation.Nullable;

/**
 * The avatars already downloaded, by user identifier, so that two rows of the same author (or a notification) do not
 * download it twice.
 *
 * <p>Read by the display, written by the downloads: an implementation must be safe with respect to concurrent access.
 */
public interface AvatarCache {

    /**
     * The user's avatar if it is in memory, otherwise {@code null} (also for a null identifier: a partially loaded
     * profile has no avatar yet).
     */
    @Nullable
    Bitmap get(@Nullable String idUser);

    /**
     * Files the avatar, which replaces the previous one. Without effect if the identifier or the image is missing.
     */
    void put(@Nullable String idUser, @Nullable Bitmap avatar);

    /**
     * Forgets a user's avatar: their photo has changed, or was missing and the replacement image was filed in its
     * place. The screens download it again at the next display, from the address their profile carries.
     */
    void remove(@Nullable String idUser);

    /**
     * Forgets all the avatars: the session changes account.
     */
    void clear();
}
