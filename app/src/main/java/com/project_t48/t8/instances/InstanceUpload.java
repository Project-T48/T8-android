package com.project_t48.t8.instances;

import androidx.annotation.NonNull;
import androidx.annotation.WorkerThread;

import com.project_t48.t8.fonction.fonctionAttachMedia;
import com.project_t48.t8.fonction.fonctionCompilCircleRule;
import com.project_t48.t8.fonction.fonctionIdUtil;
import com.projectt48.T6.enums.enumLength;
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.api.resources;
import com.projectt48.T7.records.result;
import com.projectt48.T7.records.uploadResult;

import java.io.File;
import java.util.Locale;


/**
 * Sends a photo or a video to a group of another instance (HiF DISCUSSION.md phase 4, owner, 2026-11-17): the file
 * goes to THAT instance's resource server with the account's session there, then the message is recorded there with
 * its media. The file first: a message is never recorded with a media that did not arrive. The instance checks its
 * own group and circle rules (size, kind, duration) and refuses what they forbid.
 */
final class InstanceUpload {

    /** Refusals said by the view: no name can be stored, the file is above the server's limit. */
    static final String REFUSED = "mediaRefused";
    static final String TOO_LARGE = "mediaTooLarge";


    private InstanceUpload() {
    }

    /** The extension with its dot, lower case ({@code ".jpg"}); {@code ""} without one. Pure. */
    @NonNull
    static String extensionOf(@NonNull String name) {
        final int dot = name.lastIndexOf('.');
        return dot < 0 || dot == name.length() - 1 ? "" : name.substring(dot).toLowerCase(Locale.ROOT);
    }

    /** Sends {@code file} as a message of its own in {@code idGroup} on {@code server}; the id of the message. */
    @WorkerThread
    @NonNull
    static result<String> send(@NonNull String server, @NonNull String idGroup, @NonNull File file,
                               @NonNull String name) {
        final String fileName = resources.sanitizeFileName(name);
        if (fileName == null || fileName.isEmpty() || !file.isFile()) return result.failure(REFUSED);
        if (resources.isTooLarge(file.length())) return result.failure(TOO_LARGE);
        // the session there, opened if needed (a quick call); the upload itself runs outside the link, so that the
        // other calls to that instance do not wait for a long file
        final result<String> who = AppInstances.callNow(server, (client, idUser) -> result.success(idUser));
        final AppInstances.Entry entry = AppInstances.existing(server);
        final String token = entry == null ? null : entry.session().sessionToken();
        if (!who.successful() || who.value() == null) return result.failure(who.reason());
        if (entry == null || token == null || token.isBlank()) return result.failure("session");
        final String idMessage = fonctionIdUtil.generate(enumLength.idMedium);
        final String idMedia = fonctionIdUtil.generate(enumLength.idMedium);
        final String dir = fonctionAttachMedia.subDir(idGroup, idMessage);

        final uploadResult uploaded = upload(entry.client(), dir, fileName, file);
        if (!uploaded.successful()) return result.failure("upload-" + uploaded.status());
        final String path = uploaded.path() != null ? uploaded.path() : resources.userFilePath(who.value(), dir, fileName);
        if (path == null) return result.failure(REFUSED);

        return AppInstances.callNow(server, (client, idUser) -> {
            final long date = System.currentTimeMillis();
            final result<String> recorded = client.messages().send(idGroup, idUser, idMessage, "", true, date);
            if (!recorded.successful()) return recorded;
            final result<String> attached = client.messages().attachMedia(idMessage, idMedia, idUser, fileName,
                    "T8 android sending", extensionOf(fileName), path,
                    fonctionCompilCircleRule.imageSizeMegabytes(file.length()), date);
            return attached.successful() ? result.success(idMessage) : result.failure(attached.reason());
        });
    }

    /**
     * Sends {@code file} to {@code server}'s resource server under the account's folder there ({@code dir/name}); the
     * path that instance records. For what is not a message (a group's background).
     */
    @WorkerThread
    @NonNull
    static result<String> file(@NonNull String server, @NonNull String dir, @NonNull String name, @NonNull File file) {
        final String fileName = resources.sanitizeFileName(name);
        if (fileName == null || fileName.isEmpty() || !file.isFile()) return result.failure(REFUSED);
        if (resources.isTooLarge(file.length())) return result.failure(TOO_LARGE);
        final result<String> who = AppInstances.callNow(server, (client, idUser) -> result.success(idUser));
        final AppInstances.Entry entry = AppInstances.existing(server);
        final String token = entry == null ? null : entry.session().sessionToken();
        if (!who.successful() || who.value() == null) return result.failure(who.reason());
        if (entry == null || token == null || token.isBlank()) return result.failure("session");
        final uploadResult uploaded = upload(entry.client(), dir, fileName, file);
        if (!uploaded.successful()) return result.failure("upload-" + uploaded.status());
        final String path = uploaded.path() != null ? uploaded.path() : resources.userFilePath(who.value(), dir, fileName);
        return path == null ? result.failure(REFUSED) : result.success(path);
    }

    /**
     * T7 sends it through that instance's client (HiF T8-VERS-T7.md, phase 1): its session token, the version of
     * T8 and the guard of that instance (another server answering there refuses with a 421).
     */
    @NonNull
    private static uploadResult upload(@NonNull clientT7 client, @NonNull String dir, @NonNull String fileName,
                                       @NonNull File file) {
        return client.resources().upload(dir, fileName, file, mediaTypeOf(fileName), null).result();
    }

    @NonNull
    private static String mediaTypeOf(@NonNull String fileName) {
        final String extension = extensionOf(fileName);
        final String type = switch (extension) {
            case ".jpg", ".jpeg" -> "image/jpeg";
            case ".png" -> "image/png";
            case ".webp" -> "image/webp";
            case ".gif" -> "image/gif";
            case ".heic" -> "image/heic";
            case ".mp4" -> "video/mp4";
            case ".webm" -> "video/webm";
            case ".3gp" -> "video/3gpp";
            case ".mov" -> "video/quicktime";
            default -> "application/octet-stream";
        };
        return type;
    }
}
