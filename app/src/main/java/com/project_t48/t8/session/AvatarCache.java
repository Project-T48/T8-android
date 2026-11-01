package com.project_t48.t8.session;

import android.graphics.Bitmap;

import androidx.annotation.Nullable;

/**
 * Les avatars déjà téléchargés, par identifiant d'utilisateur, pour que deux lignes du même auteur
 * (ou une notification) ne le téléchargent pas deux fois.
 *
 * <p>Lu par l'affichage, écrit par les téléchargements : une implémentation doit être sûre vis-à-vis
 * d'accès concurrents.
 */
public interface AvatarCache {

    /**
     * L'avatar de l'utilisateur s'il est en mémoire, sinon {@code null} (aussi pour un identifiant nul :
     * un profil partiellement chargé n'a pas encore d'avatar).
     */
    @Nullable
    Bitmap get(@Nullable String idUser);

    /**
     * Range l'avatar, qui remplace le précédent. Sans effet si l'identifiant ou l'image manque.
     */
    void put(@Nullable String idUser, @Nullable Bitmap avatar);

    /**
     * Oublie l'avatar d'un utilisateur : sa photo a changé, ou était absente et l'image de remplacement
     * s'est rangée à sa place. Les écrans le retéléchargent à l'affichage suivant, depuis l'adresse que
     * porte son profil.
     */
    void remove(@Nullable String idUser);

    /**
     * Oublie tous les avatars : la session change de compte.
     */
    void clear();
}
