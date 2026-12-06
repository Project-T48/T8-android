package com.project_t48.t8.chat;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.media.MediaFailure;
import com.projectt48.T7.api.resources;

import java.util.ArrayList;
import java.util.List;

/**
 * What the chat shows behind the messages of a group (owner, 2026-12-01: « le bug du background non défini sur les
 * groupes », HiF BUGS-2026-12-01.md §2).
 *
 * <p>A group whose background is not defined — HiF drops a {@code null} column from its JSON, so T6 keeps {@code ""} —
 * used to be read anyway: T7 maps a path with nothing usable to its « missing » default image
 * ({@code resources.locate}), which loads fine, so the « image introuvable » picture became the background of the
 * whole conversation. A picture that failed (a file never uploaded, a server out of reach) showed the same picture.
 * Now the list keeps its own background (none: the ambiance of the screen shows through) unless the group's picture
 * really arrives, for the group still shown.
 *
 * <p>Pure: tested alone. Logcat of the chain: {@link #TAG}.
 */
public final class GroupBackground {

    /** The Logcat tag of the background of a group. */
    public static final String TAG = "T8Background";

    private GroupBackground() {
    }

    /**
     * Does this recorded path designate a picture of the group's own? Not when it is empty or a bare folder, the cases
     * where T7 answers its « missing » image, nor when it is one of HiF's default images
     * ({@value resources#DEFAULT_ROOT}): the « missing » one, and the default background T7 records for a group created
     * without a picture ({@code GroupActions.DEFAULT_BACKGROUND}). That one covered the Backdrop of the bubble for every
     * group made without a picture (owner, 2026-12-06: « la bubble n'affiche pas par défaut le backdrop »). Same
     * reading of the path as T7 ({@code resources.userFileUrl}, {@code defaultImageUrl}): both slashes separate, empty,
     * {@code .} and {@code ..} segments are dropped.
     */
    public static boolean defined(@Nullable String path) {
        final List<String> segments = segmentsOf(path);
        if (segments.isEmpty()) return false;
        final String root = segments.get(0);
        // a default image is never the group's own picture: the screen's Backdrop shows instead
        if (resources.DEFAULT_ROOT.equals(root)) return false;
        // a user file needs a folder under RessourceUser and a name: « RessourceUser » alone is a bare folder
        return !(resources.USER_ROOT.equals(root) && segments.size() < 2);
    }

    /**
     * The key of a background asked for: the group and its path. A picture that arrives for another key (another
     * group opened meanwhile, or the same group with a new background) is dropped.
     */
    @NonNull
    public static String key(@Nullable String idGroup, @Nullable String path) {
        return (idGroup == null ? "" : idGroup) + '\n' + (path == null ? "" : path);
    }

    /** The words of the log for a picture that did not come. */
    @NonNull
    public static String failure(@NonNull MediaFailure failure) {
        return switch (failure) {
            case NOT_FOUND -> "le serveur n'a pas ce fichier (jamais déposé, ou supprimé)";
            case UNAUTHORIZED -> "le serveur refuse la session";
            case TRANSIENT -> "le serveur n'a pas répondu après les nouveaux essais";
            case UNREADABLE -> "le fichier reçu n'est pas une image lisible";
        };
    }

    private static List<String> segmentsOf(@Nullable String path) {
        final List<String> segments = new ArrayList<>();
        if (path == null) return segments;
        for (String segment : path.replace('\\', '/').split("/")) {
            if (segment.trim().isEmpty() || segment.equals(".") || segment.equals("..")) continue;
            segments.add(segment);
        }
        return segments;
    }
}
