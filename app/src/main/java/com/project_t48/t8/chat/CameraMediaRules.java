package com.project_t48.t8.chat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumRefMedia;

/**
 * Ce que la règle du cercle de l'utilisateur dit d'un média qu'il veut joindre, pris à la caméra ou choisi dans le
 * sélecteur.
 *
 * <p>Les valeurs de la règle sont données par l'appelant : ce qui se juge ici ne dépend ni du profil ni des
 * préférences. Deux limites, toujours (décision du propriétaire, 2026-11-13) : la <b>taille</b> en Mo pour une image
 * comme pour une vidéo, et la <b>durée</b> en minutes pour une vidéo. HiF applique les mêmes à l'arrivée.
 */
public final class CameraMediaRules {

    /**
     * La décision pour un média.
     */
    public enum Verdict {
        /**
         * Le média est joint au message.
         */
        ACCEPTED,
        /**
         * Le cercle autorise ce genre de média, mais celui-ci dépasse la taille ou la durée permise.
         */
        TOO_LARGE,
        /**
         * Le cercle n'autorise pas ce genre de média.
         */
        NOT_ALLOWED
    }

    private CameraMediaRules() {
    }

    /**
     * @param mediaType        image ou vidéo ; tout autre genre n'est pas autorisé
     * @param sizeMb           la taille du média en Mo, arrondie vers le haut
     * @param durationMin      la durée d'une vidéo en minutes, arrondie vers le haut ; ignorée pour une image
     * @param imageAllowed     le cercle autorise les images
     * @param videoAllowed     le cercle autorise les vidéos
     * @param sizeLimitMb      la taille permise d'un média, en Mo
     * @param durationLimitMin la durée permise d'une vidéo, en minutes
     * @param compressImages   les images sont réduites avant l'envoi : leur taille d'origine n'importe plus
     */
    @NonNull
    public static Verdict check(@Nullable enumRefMedia mediaType, long sizeMb, long durationMin,
                                boolean imageAllowed, boolean videoAllowed,
                                long sizeLimitMb, long durationLimitMin, boolean compressImages) {
        final boolean image = mediaType == enumRefMedia.simpleImage;
        final boolean video = mediaType == enumRefMedia.simpleVideo;
        if (!((image && imageAllowed) || (video && videoAllowed))) return Verdict.NOT_ALLOWED;

        if (image) return sizeMb <= sizeLimitMb || compressImages ? Verdict.ACCEPTED : Verdict.TOO_LARGE;
        return sizeMb <= sizeLimitMb && durationMin <= durationLimitMin ? Verdict.ACCEPTED : Verdict.TOO_LARGE;
    }

    /**
     * L'extension d'un chemin, point compris (« .jpg »), ou une chaîne vide si le fichier n'en a pas.
     * Un point dans un dossier n'est pas une extension.
     */
    @NonNull
    public static String extensionOf(@NonNull String path) {
        final int dot = path.lastIndexOf('.');
        final int separator = Math.max(path.lastIndexOf('/'), path.lastIndexOf('\\'));
        return dot > separator ? path.substring(dot) : "";
    }
}
