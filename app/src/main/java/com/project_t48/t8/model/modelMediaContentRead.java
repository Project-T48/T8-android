package com.project_t48.t8.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.fonctionAttachMedia;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.modelMedia;
import com.projectt48.T6.model.modelMediaSend;
import com.projectt48.T6.model.modelMessageGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Un média d'un message, prêt à être affiché : où le chercher sur le serveur de ressources, et de
 * quel genre il est. Il se construit par {@link #of}, à partir du message.
 */
public final class modelMediaContentRead {

    private final String url;
    private final int type;

    private modelMediaContentRead(@NonNull String url, int type) {
        this.url = url;
        this.type = type;
    }

    /**
     * Une image, telle que {@link #getType()} la rend.
     */
    public static final int TYPE_IMAGE = 3;
    /**
     * Un média vidéo.
     */
    public static final int TYPE_VIDEO = 5;

    /**
     * Les extensions que l'on sait être des vidéos : l'extension prime sur le type déclaré, que le
     * serveur ne déduit que d'une extension sans point alors que la caméra en envoie une avec.
     */
    private static final Set<String> VIDEO_EXTENSIONS = Set.of("3gp", "mp4", "m4v", "mkv", "mov", "ts", "webm");
    private static final Set<String> IMAGE_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif");

    /**
     * Les médias à afficher dans la ligne d'un message, dans l'ordre du message.
     *
     * <p>Un média sans nom ni adresse exploitable, ou qui n'est ni une image ni une vidéo, est écarté :
     * la ligne n'affiche que ce qu'elle sait montrer.
     *
     * <p>L'historique d'un groupe rend l'adresse enregistrée par le serveur
     * ({@code RessourceUser/<idUser>/<dossier>/<nom>}). Un message annoncé en direct par le flux porte
     * encore le chemin du fichier sur l'appareil de l'auteur, qui ne dit rien au lecteur : l'adresse
     * est alors recalculée selon la règle de l'envoi ({@link fonctionAttachMedia#remotePath}), qui
     * est celle du nom que le dépôt envoie vraiment.
     *
     * @param message le message, ou {@code null}
     * @return la liste, vide si le message n'a aucun média affichable
     */
    public static List<modelMediaContentRead> of(@Nullable modelMessageGroup message) {
        final List<modelMediaContentRead> reads = new ArrayList<>();
        if (message == null || message.getMediaSends() == null) return reads;

        for (modelMediaSend send : message.getMediaSends()) {
            final modelMedia media = send != null ? send.getMediaSelectedBrut() : null;
            if (media == null) continue;

            final String name = fileName(media);
            final String remote = remotePathOf(message, media, name);
            final String extension = extensionOf(media, name);
            final boolean video = VIDEO_EXTENSIONS.contains(extension)
                    || (!IMAGE_EXTENSIONS.contains(extension) && media.getMediaType() == enumRefMedia.simpleVideo);
            final boolean known = video || IMAGE_EXTENSIONS.contains(extension);
            // un son déclaré, ou un fichier dont on ne sait rien : rien à montrer
            if (remote == null || (!known && media.getMediaType() == enumRefMedia.simpleSound)) continue;

            reads.add(new modelMediaContentRead(remote, video ? TYPE_VIDEO : TYPE_IMAGE));
        }
        return reads;
    }

    /**
     * Le nom du fichier : celui du média, à défaut le dernier élément de son chemin.
     */
    @Nullable
    private static String fileName(@NonNull modelMedia media) {
        if (media.getName() != null && !media.getName().isEmpty()) return media.getName();
        final String path = media.getPath();
        if (path == null) return null;
        final String last = path.substring(path.lastIndexOf('/') + 1);
        return last.isEmpty() ? null : last;
    }

    /**
     * L'extension en minuscules et sans point ({@code ".JPG"} et {@code "jpg"} sont la même).
     */
    @NonNull
    private static String extensionOf(@NonNull modelMedia media, @Nullable String name) {
        String extension = media.getExtension();
        if (extension == null || extension.isEmpty()) {
            final int dot = name != null ? name.lastIndexOf('.') : -1;
            extension = dot >= 0 ? name.substring(dot) : "";
        }
        return (extension.startsWith(".") ? extension.substring(1) : extension).toLowerCase(Locale.ROOT);
    }

    /**
     * Le chemin du média sur le serveur de ressources, ou {@code null} s'il ne peut pas être établi.
     */
    @Nullable
    private static String remotePathOf(@NonNull modelMessageGroup message, @NonNull modelMedia media,
                                       @Nullable String name) {
        final String stored = media.getPath() != null ? media.getPath().replaceFirst("^/+", "") : "";
        if (stored.startsWith(fonctionAttachMedia.MAIN_DIR + "/")) return stored;

        if (name == null || isEmpty(message.getIdUser()) || isEmpty(message.getIdGroup())
                || isEmpty(message.getIdMessage())) {
            return null;
        }
        return fonctionAttachMedia.remotePath(message.getIdUser(),
                fonctionAttachMedia.subDir(message.getIdGroup(), message.getIdMessage()), name);
    }

    private static boolean isEmpty(@Nullable String value) {
        return value == null || value.isEmpty();
    }

    /**
     * Le chemin enregistré du média sur le serveur de ressources, tel quel : ni encodé ni préfixé de
     * l'adresse de HiF. {@code ResourceAccess} en fait l'adresse à lire (il encode chaque élément, écarte
     * les {@code ..} et ne sort jamais de l'adresse de HiF).
     */
    @NonNull
    public String getUrl() {
        return url;
    }

    /**
     * {@link #TYPE_IMAGE} ou {@link #TYPE_VIDEO}.
     */
    public int getType() {
        return type;
    }
}
