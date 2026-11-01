package com.project_t48.t8.session;

import android.graphics.Bitmap;

import androidx.annotation.Nullable;

import java.util.concurrent.ConcurrentHashMap;

/**
 * Le cache d'avatars en mémoire : une table concurrente, sans borne.
 *
 * <p>Sans borne parce que c'était le comportement de l'ancien {@code modelCommonWs} : la mémoire croît
 * avec le nombre de contacts rencontrés (MO-04). La table garde les lectures sans verrou.
 */
public final class MemoryAvatarCache implements AvatarCache {

    private final ConcurrentHashMap<String, Bitmap> avatars = new ConcurrentHashMap<>();

    @Override
    @Nullable
    public Bitmap get(@Nullable String idUser) {
        // la table n'accepte pas de clé nulle
        return idUser == null ? null : avatars.get(idUser);
    }

    @Override
    public void put(@Nullable String idUser, @Nullable Bitmap avatar) {
        if (idUser != null && avatar != null) avatars.put(idUser, avatar);
    }

    @Override
    public void remove(@Nullable String idUser) {
        if (idUser != null) avatars.remove(idUser);
    }

    @Override
    public void clear() {
        avatars.clear();
    }
}
