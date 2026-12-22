package com.project_t48.t8.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.fonction.MediaKinds;
import com.project_t48.t8.fonction.fonctionAttachMedia;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.modelMedia;
import com.projectt48.T6.model.modelMediaSend;
import com.projectt48.T6.model.modelMessageGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * A media of a message, ready to be displayed: where to fetch it on the resource server, and of what kind it is. It
 * is built through {@link #of}, from the message.
 */
public final class modelMediaContentRead {

    private final String url;
    private final int type;

    private modelMediaContentRead(@NonNull String url, int type) {
        this.url = url;
        this.type = type;
    }

    /**
     * An image, as {@link #getType()} returns it.
     */
    public static final int TYPE_IMAGE = 3;
    /**
     * A sound (mp3, flac, opus, amr...), read by the same player as the video.
     */
    public static final int TYPE_SOUND = 4;
    /**
     * A video media.
     */
    public static final int TYPE_VIDEO = 5;
    /**
     * A location sent in the group (HiF CARTE.md §4.1): no file; {@link #getUrl()} is the id of the message, whose
     * location HiF hands over.
     */
    public static final int TYPE_LOCATION = 6;

    /**
     * The media to display in a message's row, in the message's order.
     *
     * <p>A media without a usable name or address, or which is neither an image, nor a video, nor a sound, is set
     * aside: the row only displays what it can show. The kind is taken from the extension ({@link MediaKinds}), which
     * prevails over the declared kind: the server only classifies a few extensions (it calls the rest « image »). A
     * sound (mp3, flac, opus, amr...) has its playing tile, whether it declares itself a sound or not; a declared
     * sound whose extension is unknown is set aside. An image or a video the device cannot decode (HEIC before
     * Android 9, MOV...) keeps its tile and shows the error image or the player's error.
     *
     * <p>A group's history returns the address recorded by the server ({@code
     * RessourceUser/<idUser>/<folder>/<name>}). A message announced live by the stream still carries the file's path
     * on the author's device, which tells the reader nothing: the address is then computed again according to the
     * sending rule ({@link fonctionAttachMedia#remotePath}), which is that of the name the upload really sends.
     *
     * @param message the message, or {@code null}
     * @return the list, empty if the message has no displayable media
     */
    public static List<modelMediaContentRead> of(@Nullable modelMessageGroup message) {
        final List<modelMediaContentRead> reads = new ArrayList<>();
        if (message == null || message.getMediaSends() == null) return reads;

        for (modelMediaSend send : message.getMediaSends()) {
            final modelMedia media = send != null ? send.getMediaSelectedBrut() : null;
            if (media == null) continue;
            // a survey, an event or a survey's results is a card of the chat, drawn by its row, not a media tile
            if (com.project_t48.t8.chat.cards.ChatCard.isCard(media.getMediaType())) continue;
            // a location has no file to read: its tile asks HiF with the id of the message
            if (media.getMediaType() == enumRefMedia.complexMap) {
                if (!isEmpty(message.getIdMessage())) reads.add(new modelMediaContentRead(message.getIdMessage(), TYPE_LOCATION));
                continue;
            }

            final String name = fileName(media);
            final String remote = remotePathOf(message, media, name);
            if (remote == null) continue;

            final MediaKinds.Kind kind = MediaKinds.kindOf(extensionOf(media, name));
            // a sound recognised by its extension has its tile, whatever the announced kind
            if (kind == MediaKinds.Kind.AUDIO) {
                reads.add(new modelMediaContentRead(remote, TYPE_SOUND));
                continue;
            }

            final boolean video = kind == MediaKinds.Kind.VIDEO
                    || (kind != MediaKinds.Kind.IMAGE && media.getMediaType() == enumRefMedia.simpleVideo);
            final boolean known = video || kind == MediaKinds.Kind.IMAGE;
            // a declared sound whose extension says nothing, or a file of which nothing is known: nothing to show
            if (!known && media.getMediaType() == enumRefMedia.simpleSound) continue;

            reads.add(new modelMediaContentRead(remote, video ? TYPE_VIDEO : TYPE_IMAGE));
        }
        return reads;
    }

    /**
     * The file name: that of the media, failing that the last element of its path.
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
     * The extension in lower case and without a dot ({@code ".JPG"} and {@code "jpg"} are the same).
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
     * The media's path on the resource server, or {@code null} if it cannot be established.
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
     * The recorded path of the media on the resource server, as is: neither encoded nor prefixed with HiF's address.
     * {@code ResourceAccess} makes the address to read from it (it encodes each element, sets the {@code ..} aside
     * and never leaves HiF's address).
     */
    @NonNull
    public String getUrl() {
        return url;
    }

    /**
     * The file name: the last element of the recorded path, as is (a sound's tile displays it).
     */
    @NonNull
    public String getName() {
        final int slash = url.lastIndexOf('/');
        return slash >= 0 ? url.substring(slash + 1) : url;
    }

    /**
     * {@link #TYPE_IMAGE}, {@link #TYPE_SOUND}, {@link #TYPE_VIDEO} or {@link #TYPE_LOCATION}.
     */
    public int getType() {
        return type;
    }
}
