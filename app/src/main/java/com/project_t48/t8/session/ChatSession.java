package com.project_t48.t8.session;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.util.function.Predicate;
import com.projectt48.T7.chat.GroupRegistry;
import com.projectt48.T7.chat.UndergroundRegistry;
import com.projectt48.T7.chat.UserDirectory;

/**
 * The state of the conversation that the application holds in memory: who the users met are, which groups are
 * connected and what they contain, the avatars downloaded, the users excluded, and whether the real-time stream is
 * open.
 *
 * <p>It is the state that {@code modelCommonWs} kept in static fields, moved here into objects that can be built,
 * passed and replaced by fakes in a test. Each piece has an owner:
 *
 * <table>
 *   <caption>From modelCommonWs to ChatSession</caption>
 *   <tr><th>old field</th><th>new owner</th></tr>
 *   <tr><td>usersForServices, usersRequestedAt, usersMonitor, onSocketThread</td><td>{@link #users()}</td></tr>
 *   <tr><td>imageUser</td><td>{@link #avatars()}</td></tr>
 *   <tr><td>listUserReported</td><td>{@link #reports()}</td></tr>
 *   <tr><td>groupConnected (and the messages it carries)</td><td>{@link #groups()}</td></tr>
 *   <tr><td>connected</td><td>{@link #isStreamOpen()}</td></tr>
 *   <tr><td>nbMessageGroupUsers</td><td>deleted (never read)</td></tr>
 * </table>
 *
 * <h2>Life cycle</h2>
 * The session lives as long as the process: the stream, the services and the bubble that outlive the activity write
 * and read it without a screen. It is not a {@code ViewModel}, since a background service has no owning screen.
 * {@code T8Context.session()} gives it; it is emptied by {@link #clear()} on sign-out, so that the next account finds
 * nothing of the former one.
 */
public final class ChatSession {

    @NonNull
    private final StreamState stream;
    @NonNull
    private final UserDirectory users;
    @NonNull
    private final GroupRegistry groups;
    @NonNull
    private final AvatarCache avatars;
    @NonNull
    private final UndergroundRegistry reports;
    @NonNull
    private final Predicate<String> hasCommonKey;

    /**
     * @param hasCommonKey tells whether a group's common key is known: without it, a connected group cannot receive a
     *         message yet
     */
    public ChatSession(@NonNull StreamState stream, @NonNull UserDirectory users, @NonNull GroupRegistry groups,
                       @NonNull AvatarCache avatars, @NonNull UndergroundRegistry reports,
                       @NonNull Predicate<String> hasCommonKey) {
        this.stream = stream;
        this.users = users;
        this.groups = groups;
        this.avatars = avatars;
        this.reports = reports;
        this.hasCommonKey = hasCommonKey;
    }

    @NonNull
    public UserDirectory users() {
        return users;
    }

    @NonNull
    public GroupRegistry groups() {
        return groups;
    }

    @NonNull
    public AvatarCache avatars() {
        return avatars;
    }

    @NonNull
    public UndergroundRegistry reports() {
        return reports;
    }

    /**
     * True as long as the real-time stream is open.
     */
    public boolean isStreamOpen() {
        return stream.isOpen();
    }

    public void setStreamOpen(boolean open) {
        stream.setOpen(open);
    }

    /**
     * The group is connected and its common key is known: a message may leave from it.
     */
    public boolean isGroupReady(@Nullable String idGroup) {
        return groups.isConnected(idGroup) && idGroup != null && hasCommonKey.test(idGroup);
    }

    /**
     * Forgets everything that comes from the account: profiles, groups and messages, avatars, reports. Called on
     * sign-out (voluntary, lost session or full reset), so that the next account finds nothing of the former one.
     *
     * <p>The stream's state is not touched: it says whether the transport is open, not whom it serves, and it is the
     * closing of the stream that lowers it.
     */
    public void clear() {
        users.clear();
        groups.clear();
        avatars.clear();
        reports.clear();
    }
}
