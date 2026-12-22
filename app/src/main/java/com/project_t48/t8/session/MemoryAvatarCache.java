package com.project_t48.t8.session;

import android.graphics.Bitmap;

import androidx.annotation.Nullable;

/**
 * The in-memory avatar cache: the most recently displayed images, within a budget of bytes.
 *
 * <p>Before, a table without a bound kept the avatar of each user met, and memory grew with the number of contacts
 * (MO-04). Now the total of the images is bounded (one sixteenth of the application's heap by default) and the least
 * recently displayed are forgotten first; a forgotten avatar is downloaded again at the next display, like an avatar
 * never seen.
 *
 * <p>Accesses are synchronised on the table (see {@link ByteLruCache}): a read reorders the entries, it can no longer
 * be done without a lock.
 */
public final class MemoryAvatarCache implements AvatarCache {

    /**
     * The default budget: one sixteenth of the heap the system grants the application.
     */
    private static final long DEFAULT_SHARE = 16;

    private final ByteLruCache<Bitmap> avatars;

    public MemoryAvatarCache() {
        this(Runtime.getRuntime().maxMemory() / DEFAULT_SHARE);
    }

    /**
     * @param maxBytes the total bytes of images the cache may keep
     */
    public MemoryAvatarCache(long maxBytes) {
        avatars = new ByteLruCache<>(maxBytes, Bitmap::getByteCount);
    }

    @Override
    @Nullable
    public Bitmap get(@Nullable String idUser) {
        return avatars.get(idUser);
    }

    @Override
    public void put(@Nullable String idUser, @Nullable Bitmap avatar) {
        avatars.put(idUser, avatar);
    }

    @Override
    public void remove(@Nullable String idUser) {
        avatars.remove(idUser);
    }

    @Override
    public void clear() {
        avatars.clear();
    }
}
