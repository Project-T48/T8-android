package com.project_t48.t8.model;

import android.graphics.Bitmap;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.fonctionAttachMedia;
import com.project_t48.t8.fonction.fonctionDecodeBitmap;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.modelMedia;
import com.projectt48.T6.model.modelMediaSend;
import com.projectt48.T6.model.modelMessageGroup;

import java.io.File;
import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The type Model media content read.
 */
public class modelMediaContentRead implements Serializable {
    /**
     * The Url.
     */
    private String url = "", /**
     * The Desc.
     */
    Desc = "", /**
     * The Extension media.
     */
    extensionMedia = "", /**
     * The Id message.
     */
    idMessage = "", /**
     * The Id media.
     */
    idMedia = "";
    /**
     * The Type.
     */
    private int Type = 0, /**
     * The Position.
     */
    position = 0;
    /**
     * The Bitmap.
     */
    @Nullable
    private transient Bitmap bitmap = null;
    /**
     * The Download.
     */
    private boolean download = false;

    /**
     * Instantiates a new Model media content read.
     */
    public modelMediaContentRead() {

    }

    /**
     * Un média image, tel que {@link #getType()} le rend.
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
     * la ligne n'affiche que ce qu'elle sait montrer. L'adresse rendue par {@link #getUrl()} est
     * relative au serveur de ressources, sans barre initiale, et déjà encodée.
     *
     * <p>L'historique d'un groupe rend l'adresse enregistrée par le serveur
     * ({@code RessourceUser/<idUser>/<dossier>/<nom>}). Un message annoncé en direct par le flux porte
     * encore le chemin du fichier sur l'appareil de l'auteur, qui ne dit rien au lecteur : l'adresse
     * est alors recalculée selon la règle de l'envoi ({@link fonctionAttachMedia#remotePath}).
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

            final modelMediaContentRead read = new modelMediaContentRead();
            read.setUrl(encode(remote));
            read.setType(video ? TYPE_VIDEO : TYPE_IMAGE);
            read.setExtensionMedia(extension);
            read.setIdMessage(message.getIdMessage() != null ? message.getIdMessage() : "");
            read.setIdMedia(send.getIdSend() != null ? send.getIdSend() : "");
            read.setPosition(send.getPosition());
            reads.add(read);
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
        return fonctionAttachMedia.remotePath(fonctionAttachMedia.MAIN_DIR, message.getIdUser(),
                fonctionAttachMedia.subDir(message.getIdGroup(), message.getIdMessage()), name);
    }

    private static boolean isEmpty(@Nullable String value) {
        return value == null || value.isEmpty();
    }

    /**
     * Encode chaque élément du chemin : un nom de fichier peut porter un {@code #}, un {@code ?} ou
     * un {@code %} qui couperaient l'adresse. Les éléments vides et les {@code .} / {@code ..} sont
     * écartés, de sorte qu'une valeur du flux ne remonte pas l'arborescence du serveur.
     */
    @NonNull
    static String encode(@NonNull String path) {
        final StringBuilder url = new StringBuilder();
        for (String segment : path.split("/")) {
            if (segment.isEmpty() || segment.equals(".") || segment.equals("..")) continue;
            if (url.length() > 0) url.append('/');
            // octet par octet en UTF-8 : URLEncoder n'accepte un jeu de caractères qu'à partir de l'API 33,
            // et écrit l'espace « + », qui n'en est pas un dans un chemin
            for (byte b : segment.getBytes(StandardCharsets.UTF_8)) {
                final int c = b & 0xFF;
                if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9')
                        || c == '-' || c == '.' || c == '_' || c == '~') {
                    url.append((char) c);
                } else {
                    url.append('%').append(Character.toUpperCase(Character.forDigit(c >> 4, 16)))
                            .append(Character.toUpperCase(Character.forDigit(c & 0xF, 16)));
                }
            }
        }
        return url.toString();
    }

    /**
     * Le plus grand côté, en pixels, de l'image lue : de quoi remplir un écran, pas la pleine résolution
     * d'une photo.
     */
    private static final int PREVIEW_SIDE = 1024;

    /**
     * L'image enregistrée du média, décodée en réduction, ou celle déjà en mémoire à défaut de
     * fichier. Lire ne mémorise rien : le fichier est décodé à chaque appel, ce qui se fait donc hors
     * du fil d'affichage.
     *
     * @param nameFile the name file
     * @param id_Group the id group
     * @return the bitmap save
     */
    @Nullable
    public Bitmap getBitmapSave(String nameFile, String id_Group) {
        // le même dossier que la purge : fonctionUserPreferences en est la seule source
        File mediaStorageDir = fonctionUserPreferences.getGroupMediaDirectory(id_Group);
        if (mediaStorageDir == null || nameFile == null) return getBitmapForMessage();

        File mediaFile = new File(mediaStorageDir.getPath() + File.separator + nameFile);
        if (mediaFile.exists() && mediaFile.length() > 0) {
            return fonctionDecodeBitmap.decodeSampledBitmapFromResource(mediaFile.getPath(), PREVIEW_SIDE, PREVIEW_SIDE);
        } else {
            return getBitmapForMessage();
        }

    }

    /**
     * Gets type.
     *
     * @return the type
     */
    public int getType() {
        return Type;
    }

    /**
     * Sets type.
     *
     * @param type the type
     */
    public void setType(int type) {
        Type = type;
    }

    /**
     * Gets url.
     *
     * @return the url
     */
    public String getUrl() {
        return url;
    }

    /**
     * Sets url.
     *
     * @param url the url
     */
    public void setUrl(String url) {
        this.url = url;
    }

    /**
     * Gets desc.
     *
     * @return the desc
     */
    public String getDesc() {
        return Desc;
    }

    /**
     * Sets desc.
     *
     * @param desc the desc
     */
    public void setDesc(String desc) {
        Desc = desc;
    }

    /**
     * Gets position.
     *
     * @return the position
     */
    public int getPosition() {
        return position;
    }

    /**
     * Sets position.
     *
     * @param position the position
     */
    public void setPosition(int position) {
        this.position = position;
    }

    /**
     * Is download boolean.
     *
     * @return the boolean
     */
    public boolean isDownload() {
        return download;
    }

    /**
     * Sets download.
     *
     * @param download the download
     */
    public void setDownload(boolean download) {
        this.download = download;
    }

    /**
     * Gets extension media.
     *
     * @return the extension media
     */
    public String getExtensionMedia() {
        return extensionMedia;
    }

    /**
     * Sets extension media.
     *
     * @param extensionMedia the extension media
     */
    public void setExtensionMedia(String extensionMedia) {
        this.extensionMedia = extensionMedia;
    }

    /**
     * Gets id message.
     *
     * @return the id message
     */
    public String getIdMessage() {
        return idMessage;
    }

    /**
     * Sets id message.
     *
     * @param idMessage the id message
     */
    public void setIdMessage(String idMessage) {
        this.idMessage = idMessage;
    }

    /**
     * Gets bitmap for message.
     *
     * @return the bitmap for message
     */
    public Bitmap getBitmapForMessage() {
        return bitmap;
    }

    /**
     * Sets bitmap for message.
     *
     * @param bitmap the bitmap
     */
    public void setBitmapForMessage(Bitmap bitmap) {
        this.bitmap = bitmap;
    }

    /**
     * Gets id media.
     *
     * @return the id media
     */
    public String getIdMedia() {
        return idMedia;
    }

    /**
     * Sets id media.
     *
     * @param idMedia the id media
     */
    public void setIdMedia(String idMedia) {
        this.idMedia = idMedia;
    }
}
