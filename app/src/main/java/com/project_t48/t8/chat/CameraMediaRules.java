package com.project_t48.t8.chat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumRefMedia;

/**
 * Ce que la règle du cercle de l'utilisateur dit d'un média qu'il vient de prendre avec la caméra.
 *
 * <p>Les valeurs de la règle sont données par l'appelant : ce qui se juge ici ne dépend ni du profil ni
 * des préférences. Une image se compte en Mo, une vidéo en minutes — comme les médias du sélecteur —
 * et la limite d'une vidéo est celle de la règle, ramenée en minutes.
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
         * Le cercle autorise ce genre de média, mais celui-ci dépasse la limite.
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
     * @param mediaType       image ou vidéo ; tout autre genre n'est pas autorisé
     * @param size            la taille en Mo pour une image, la durée en minutes pour une vidéo
     * @param imageAllowed    le cercle autorise les images
     * @param videoAllowed    le cercle autorise les vidéos
     * @param imageLimitMb    la limite d'une image, en Mo
     * @param videoLimitMin   la limite d'une vidéo, en minutes
     * @param compressImages  les images sont réduites avant l'envoi : leur taille d'origine n'importe plus
     */
    @NonNull
    public static Verdict check(@Nullable enumRefMedia mediaType, long size,
                                boolean imageAllowed, boolean videoAllowed,
                                long imageLimitMb, long videoLimitMin, boolean compressImages) {
        final boolean image = mediaType == enumRefMedia.simpleImage;
        final boolean video = mediaType == enumRefMedia.simpleVideo;
        if (!((image && imageAllowed) || (video && videoAllowed))) return Verdict.NOT_ALLOWED;

        if ((image && size <= imageLimitMb) || (video && size <= videoLimitMin) || (image && compressImages)) {
            return Verdict.ACCEPTED;
        }
        return Verdict.TOO_LARGE;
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
