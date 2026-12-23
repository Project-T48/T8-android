package com.project_t48.t8.adapter;

import android.app.Activity;
import android.content.Intent;
import android.provider.Settings;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.activity.activityPermission;
import com.project_t48.t8.fonction.fonctionActionGroupSuivi;
import com.project_t48.t8.fonction.fonctionDisposeProgressButton;
import com.project_t48.t8.fonction.fonctionProtectedUser;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.fragment.fragmentGroup;
import com.project_t48.t8.service.serviceGroup;
import com.project_t48.t8.service.serviceStartWebSocket;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelRequestGroup;
import com.projectt48.T6.model.modelUserWs;

import java.util.function.Consumer;

/**
 * What the buttons of a row of the group list do: open a followed group, purge it, leave it, open its author's sheet,
 * accept or ban a membership request.
 *
 * <p>These actions lived in the adapter's bindings, which passed three collaborators through it (the screen that
 * opens the group, the error callback, and itself so that the action removes or replaces its row). Here the screen is
 * only known through {@link Host}, and what the action changes in the list is returned by a callback passed to the
 * call: the class knows neither the adapter nor its positions, and a row is found by its identifier when the server's
 * answer arrives.
 */
public final class GroupRowActions {

    /**
     * What the actions ask of the screen that carries the list.
     */
    public interface Host {

        /**
         * Opens the followed group in the chat. Called when the chat service is running: what comes before
         * (permission to display over other applications, starting the service) is settled by {@link
         * GroupRowActions#open}.
         */
        void openGroup(@NonNull String idGroup);

        /**
         * Tells the user about a failure, from any thread.
         */
        void showError(@NonNull String message);
    }

    private final Activity activity;
    private final Host host;
    /**
     * The chat session: the stream state (to open a group) and the profiles (for the author's sheet).
     */
    private final ChatSession session;

    public GroupRowActions(@NonNull Activity activity, @NonNull Host host, @NonNull ChatSession session) {
        this.activity = activity;
        this.host = host;
        this.session = session;
    }

    /**
     * Opens the followed group in the chat.
     *
     * <p>The group opens in a bubble on top of other applications: without this authorisation, the service gives up.
     * What it is for is explained, instead of demanding it at startup. If the chat service is not started yet, this
     * touch starts it with the group's identifier: its bubble exists as soon as it is created, and the group opens
     * the first time (it used to take two touches).
     */
    public void open(@NonNull modelGroup group) {
        open(group, "");
    }

    /**
     * The same for a group of {@code server} ({@code ""}: the main server): a favourite's group opens in its pane of
     * the bubble (HiF DISCUSSION.md phase 3).
     */
    public void open(@NonNull modelGroup group, @NonNull String server) {
        // bug of 2026-12-01 (« la bubble ne s'affiche pas en cliquant sur un groupe »): every way out of the touch is
        // written in Logcat (T8Bubble), and none is silent any more
        final String tag = com.project_t48.t8.bubble.BubbleLaunch.TAG;
        final String id = group.getIdGroup();
        if (!Settings.canDrawOverlays(activity)) {
            android.util.Log.i(tag, "toucher du groupe " + id + " : permission de superposition absente, expliquée");
            activityPermission.explainOverlay(activity);
            return;
        }
        if (id == null) {
            android.util.Log.w(tag, "toucher d'un groupe sans identifiant : rien à ouvrir");
            return;
        }
        if (!server.isEmpty()) {
            // its own stream decides, not the main server's: a favourite's group opens while the main server is away
            if (com.project_t48.t8.instances.InstanceStreams.isOpen(server)) {
                android.util.Log.i(tag, "toucher du groupe " + id + " du favori " + server + " : bulle demandée");
                T8Context.getAppContext().startService(new Intent(T8Context.getAppContext(), serviceGroup.class)
                        .putExtra(serviceGroup.EXTRA_SERVER, server)
                        .putExtra(fragmentGroup.EXTRA_ID_GROUP, id));
            } else {
                android.util.Log.i(tag, "toucher du groupe " + id + " du favori " + server + " : son flux est fermé");
                fonctionSnackBarService.make(activity, activity.getString(R.string.bubble_stream_cut),
                        Snackbar.LENGTH_SHORT).show();
            }
            return;
        }
        final boolean streamService = fonctionProtectedUser.isMyServiceRunning(serviceStartWebSocket.class,
                T8Context.getAppContext());
        if (!streamService || !session.isStreamOpen()) {
            // it returned without a word: the touch seemed lost
            android.util.Log.i(tag, "toucher du groupe " + id + " : flux " + (streamService ? "pas encore ouvert"
                    : "arrêté") + ", pas de bulle");
            fonctionSnackBarService.make(activity, activity.getString(R.string.bubble_stream_cut),
                    Snackbar.LENGTH_SHORT).show();
            return;
        }
        if (!fonctionProtectedUser.isMyServiceRunning(serviceGroup.class, T8Context.getAppContext())) {
            android.util.Log.i(tag, "toucher du groupe " + id + " : la bulle est posée, puis s'ouvrira sur lui");
            final Intent start = new Intent(T8Context.getAppContext(), serviceGroup.class);
            start.putExtra(fragmentGroup.EXTRA_ID_GROUP, id);
            T8Context.getAppContext().startService(start);
        } else {
            android.util.Log.i(tag, "toucher du groupe " + id + " : la bulle posée s'ouvre sur lui");
            host.openGroup(id);
        }
    }

    /**
     * Erases the messages kept for this group on the phone.
     */
    public void purge(@NonNull modelGroup group) {
        fonctionUserPreferences.purgeGroup(activity, group.getIdGroup());
        fonctionSnackBarService.make(activity, activity.getString(R.string.group_purge_done), Snackbar.LENGTH_LONG).show();
    }

    /**
     * Asks for confirmation, then makes the user leave the group.
     *
     * @param onLeft called on the display thread when the server has accepted the departure; the list removes the
     *         group's row there
     */
    public void leave(@NonNull modelGroup group, @NonNull Runnable onLeft) {
        leave(group, "", onLeft);
    }

    /** The same for a group of {@code server}: left there, with the account's id there. */
    public void leave(@NonNull modelGroup group, @NonNull String server, @NonNull Runnable onLeft) {
        new fonctionT8Dialog(contextFor(server)).PopupGroupFirstAction(group, onLeft, host::showError);
    }

    /**
     * Asks for confirmation, then deletes a group the account created (defect D18: the creator of a private group
     * deletes it, he does not leave it).
     */
    public void delete(@NonNull modelGroup group, @NonNull String server, @NonNull Runnable onDeleted) {
        new fonctionT8Dialog(contextFor(server)).PopupGroupDelete(group, onDeleted, host::showError);
    }

    /** The context of a group's dialogs: the activity, wrapped for a favourite's group so that they act on it. */
    @NonNull
    private android.content.Context contextFor(@NonNull String server) {
        return com.project_t48.t8.chat.ChatServers.context(activity, com.project_t48.t8.chat.ChatServers.of(server));
    }

    /**
     * Opens the public sheet of the group's author, when both profiles (theirs and the visitor's) are known.
     *
     * @param clicked the touched view, whose root carries the sheet
     */
    public void openAuthorSheet(@NonNull View clicked, @Nullable String idAuthor, @Nullable modelGroup group) {
        openAuthorSheet(clicked, idAuthor, group, "");
    }

    /**
     * The same for a group of {@code server}: both profiles are that server's, and the sheet acts on it (following
     * or asking to enter a favourite's group happens there).
     */
    public void openAuthorSheet(@NonNull View clicked, @Nullable String idAuthor, @Nullable modelGroup group,
                                @NonNull String server) {
        final ChatSession sheetSession = server.isEmpty() ? session
                : com.project_t48.t8.instances.InstanceSessions.session(server);
        final String me = server.isEmpty() ? fonctionUserPreferences.getIdUserCurrent()
                : com.project_t48.t8.instances.InstanceSessions.chatServer(server).idUser();
        final modelUserWs mine = sheetSession.users().peek(me);
        final modelUserWs author = sheetSession.users().peek(idAuthor);
        if (mine == null || author == null) return;
        new fonctionT8Dialog(contextFor(server)).dialogInfoPublic(clicked.getRootView(), mine, author, group, null, null);
    }

    /**
     * Accepts or bans the author of a membership request for a private group. The clicked button goes into waiting
     * until the server answers.
     *
     * @param action     {@link enumRefActionGroupSuivi#suivi} to accept, {@link enumRefActionGroupSuivi#banned} to
     *         ban
     * @param position   the position of the row at the moment of the click
     * @param onAnswered called with the updated request when the server has accepted; the list replaces the request
     *         there
     */
    public void answer(@NonNull modelGroup group, @NonNull modelUserWs requester,
                       @NonNull enumRefActionGroupSuivi action,
                       @NonNull fonctionDisposeProgressButton progress, int position,
                       @NonNull Consumer<modelRequestGroup> onAnswered) {
        answer(group, requester, action, progress, position, onAnswered, "");
    }

    /** The same for a request to a group of {@code server}: answered there, with the account's id there. */
    public void answer(@NonNull modelGroup group, @NonNull modelUserWs requester,
                       @NonNull enumRefActionGroupSuivi action,
                       @NonNull fonctionDisposeProgressButton progress, int position,
                       @NonNull Consumer<modelRequestGroup> onAnswered, @NonNull String server) {
        if (action == enumRefActionGroupSuivi.banned) {
            // refusing a request is a ban for HiF: whom and why (HiF BANNISSEMENTS.md)
            com.project_t48.t8.exclusion.ExclusionReason.ask(contextFor(server), requester.getName(),
                    reason -> send(group, requester, action, progress, position, onAnswered, server, reason));
            return;
        }
        send(group, requester, action, progress, position, onAnswered, server, null);
    }

    private void send(@NonNull modelGroup group, @NonNull modelUserWs requester, @NonNull enumRefActionGroupSuivi action,
                      @NonNull fonctionDisposeProgressButton progress, int position,
                      @NonNull Consumer<modelRequestGroup> onAnswered, @NonNull String server, @Nullable String reason) {
        progress.right();
        new fonctionActionGroupSuivi(contextFor(server), requester.getIdUser(), System.currentTimeMillis(), group,
                action, null, progress, position, onAnswered).because(reason).send();
    }
}
