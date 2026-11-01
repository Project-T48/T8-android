package com.project_t48.t8.session;

import android.graphics.Bitmap;

import androidx.annotation.Nullable;

/**
 * Le cache d'avatars en mémoire : les images les plus récemment affichées, dans un budget d'octets.
 *
 * <p>Avant, une table sans borne gardait l'avatar de chaque utilisateur rencontré, et la mémoire croissait
 * avec le nombre de contacts (MO-04). Maintenant le total des images est borné (le seizième du tas de
 * l'application par défaut) et les moins récemment affichées sont oubliées en premier ; un avatar oublié
 * se retélécharge à l'affichage suivant, comme un avatar jamais vu.
 *
 * <p>Les accès sont synchronisés sur la table (voir {@link ByteLruCache}) : une lecture réordonne les
 * entrées, elle ne peut plus se faire sans verrou.
 */
public final class MemoryAvatarCache implements AvatarCache {

    /**
     * Le budget par défaut : le seizième du tas que le système accorde à l'application.
     */
    private static final long DEFAULT_SHARE = 16;

    private final ByteLruCache<Bitmap> avatars;

    public MemoryAvatarCache() {
        this(Runtime.getRuntime().maxMemory() / DEFAULT_SHARE);
    }

    /**
     * @param maxBytes le total d'octets d'images que le cache peut garder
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
