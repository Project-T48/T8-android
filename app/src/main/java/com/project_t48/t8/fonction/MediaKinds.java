package com.project_t48.t8.fonction;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * What a file is, from its extension: an image, a video or a sound. The one place where the application
 * decides it; the reader of a message ({@code modelMediaContentRead}) and the upload (the media type of
 * the file part) both ask here.
 *
 * <p>The extension wins over the kind a message declares: the declared kind is the server's guess from a
 * short list of extensions (HiF classifies only {@code jpg}, {@code jpeg}, {@code png} and a few videos,
 * every other file comes back declared as an image), so a {@code .mov} or a {@code .flac} would be
 * misread if the declaration were trusted.
 *
 * <p>The lists are a superset of what HiF's resource server stores ({@code ResourceTypes}): a name HiF
 * refuses (415) is still classified, so that the application shows it consistently if it ever meets one.
 * The extension is compared in lower case and without the dot ({@code ".MOV"}, {@code "mov"} and
 * {@code "clip.Mov"} are the same).
 *
 * <p>What the application can <em>display</em> depends on the device (a HEIC photo needs Android 9 or
 * more, an Opus sound or a QuickTime movie depends on the codecs): a file that cannot be decoded shows
 * the "missing image" in a tile, or the error of the video tile, and never raises. Sounds have no tile
 * in the chat: they are classified so that they are left out of it, whatever kind the message declares.
 */
public final class MediaKinds {

    /**
     * The family of a file.
     */
    public enum Kind {
        IMAGE, VIDEO, AUDIO,
        /**
         * An extension the application does not know (or none).
         */
        UNKNOWN
    }

    static final Set<String> IMAGES = Set.of(
            "jpg", "jpeg", "png", "webp", "gif", "bmp",
            // photos of recent phones (iPhone, many Android cameras): HEIF container
            "heic", "heif");

    static final Set<String> VIDEOS = Set.of(
            "3gp", "mp4", "m4v", "mkv", "ts", "webm",
            // QuickTime: iPhone and many cameras
            "mov");

    static final Set<String> AUDIOS = Set.of(
            "mp3", "aac", "m4a", "ogg", "oga", "wav",
            // lossless, voice recordings and messengers
            "flac", "opus", "amr");

    /**
     * The media type sent with the file part of an upload, for the extensions the platform's table may
     * not know (or know under another name): the same as HiF's table, which answers with these types.
     * HiF itself ignores the type of the part; it is what proxies and logs see.
     */
    private static final Map<String, String> MIME = Map.ofEntries(
            Map.entry("jpg", "image/jpeg"), Map.entry("jpeg", "image/jpeg"),
            Map.entry("png", "image/png"), Map.entry("gif", "image/gif"),
            Map.entry("webp", "image/webp"), Map.entry("bmp", "image/bmp"),
            Map.entry("heic", "image/heic"), Map.entry("heif", "image/heif"),
            Map.entry("mp4", "video/mp4"), Map.entry("m4v", "video/mp4"),
            Map.entry("3gp", "video/3gpp"), Map.entry("webm", "video/webm"),
            Map.entry("mov", "video/quicktime"), Map.entry("mkv", "video/x-matroska"),
            Map.entry("ts", "video/mp2t"),
            Map.entry("mp3", "audio/mpeg"), Map.entry("aac", "audio/aac"),
            Map.entry("m4a", "audio/mp4"), Map.entry("wav", "audio/wav"),
            Map.entry("flac", "audio/flac"), Map.entry("amr", "audio/amr"),
            // Ogg Opus is an Ogg file (RFC 7845): the same media type as an Ogg file
            Map.entry("ogg", "audio/ogg"), Map.entry("oga", "audio/ogg"), Map.entry("opus", "audio/ogg"));

    private MediaKinds() {
    }

    /**
     * The extension of a name or an extension, lower case and without the dot: {@code "IMG_1.HEIC"},
     * {@code ".HEIC"} and {@code "heic"} give {@code "heic"}. Empty when there is none.
     */
    @NonNull
    public static String extensionOf(@Nullable String nameOrExtension) {
        if (nameOrExtension == null) return "";
        final String trimmed = nameOrExtension.trim();
        final int dot = trimmed.lastIndexOf('.');
        return (dot >= 0 ? trimmed.substring(dot + 1) : trimmed).toLowerCase(Locale.ROOT);
    }

    /**
     * The family of a file.
     *
     * @param nameOrExtension a file name, or an extension with or without the dot
     */
    @NonNull
    public static Kind kindOf(@Nullable String nameOrExtension) {
        final String extension = extensionOf(nameOrExtension);
        if (IMAGES.contains(extension)) return Kind.IMAGE;
        if (VIDEOS.contains(extension)) return Kind.VIDEO;
        if (AUDIOS.contains(extension)) return Kind.AUDIO;
        return Kind.UNKNOWN;
    }

    /**
     * The media type of a file, or {@code null} when the extension is not one of the known kinds (the
     * caller then asks the platform).
     *
     * @param nameOrExtension a file name, or an extension with or without the dot
     */
    @Nullable
    public static String mimeOf(@Nullable String nameOrExtension) {
        return MIME.get(extensionOf(nameOrExtension));
    }
}
