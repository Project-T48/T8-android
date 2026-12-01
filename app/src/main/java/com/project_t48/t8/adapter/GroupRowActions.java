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
 * Ce que font les boutons d'une ligne de la liste des groupes : ouvrir un groupe suivi, le purger, le
 * quitter, ouvrir la fiche de son auteur, accepter ou bannir une demande d'adhésion.
 *
 * <p>Ces actions vivaient dans les liaisons de l'adaptateur, qui passait à travers lui trois
 * collaborateurs (l'écran qui ouvre le groupe, le rappel d'erreur, et lui-même pour que l'action
 * retire ou remplace sa ligne). Ici l'écran n'est connu que par {@link Host}, et ce que l'action change
 * dans la liste est rendu par un rappel passé à l'appel : la classe ne connaît ni l'adaptateur ni ses
 * positions, et une ligne est retrouvée par son identifiant quand la réponse du serveur arrive.
 */
public final class GroupRowActions {

    /**
     * Ce que les actions demandent à l'écran qui porte la liste.
     */
    public interface Host {

        /**
         * Ouvre le groupe suivi dans le chat. Appelée quand le service de chat tourne : ce qui précède
         * (permission d'affichage par-dessus les autres applications, démarrage du service) est réglé
         * par {@link GroupRowActions#open}.
         */
        void openGroup(@NonNull String idGroup);

        /**
         * Dit un échec à l'utilisateur, depuis n'importe quel fil.
         */
        void showError(@NonNull String message);
    }

    private final Activity activity;
    private final Host host;
    /**
     * La session de chat : l'état du flux (pour ouvrir un groupe) et les profils (pour la fiche de
     * l'auteur).
     */
    private final ChatSession session;

    public GroupRowActions(@NonNull Activity activity, @NonNull Host host, @NonNull ChatSession session) {
        this.activity = activity;
        this.host = host;
        this.session = session;
    }

    /**
     * Ouvre le groupe suivi dans le chat.
     *
     * <p>Le groupe s'ouvre dans une bulle par-dessus les autres applications : sans cette autorisation,
     * le service renonce. On explique à quoi elle sert au lieu de la réclamer dès le démarrage. Si le
     * service de chat n'est pas encore démarré, ce toucher le démarre avec l'identifiant du groupe : sa
     * bulle existe dès sa création, et le groupe s'ouvre du premier coup (il fallait toucher deux fois).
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
     * Efface les messages gardés pour ce groupe sur le téléphone.
     */
    public void purge(@NonNull modelGroup group) {
        fonctionUserPreferences.purgeGroup(activity, group.getIdGroup());
        fonctionSnackBarService.make(activity, activity.getString(R.string.group_purge_done), Snackbar.LENGTH_LONG).show();
    }

    /**
     * Demande confirmation, puis fait quitter le groupe.
     *
     * @param onLeft appelé sur le fil d'affichage quand le serveur a accepté le départ ; la liste y
     *               retire la ligne du groupe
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
     * Ouvre la fiche publique de l'auteur du groupe, quand les deux profils (le sien et celui du
     * visiteur) sont connus.
     *
     * @param clicked la vue touchée, dont la racine porte la fiche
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
     * Accepte ou bannit l'auteur d'une demande d'adhésion à un groupe privé. Le bouton cliqué passe en
     * attente jusqu'à la réponse du serveur.
     *
     * @param action     {@link enumRefActionGroupSuivi#suivi} pour accepter, {@link enumRefActionGroupSuivi#banned}
     *                   pour bannir
     * @param position   la position de la ligne à l'instant du clic
     * @param onAnswered appelé avec la demande mise à jour quand le serveur a accepté ; la liste y
     *                   remplace la demande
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
        progress.right();
        new fonctionActionGroupSuivi(contextFor(server), requester.getIdUser(), System.currentTimeMillis(), group,
                action, null, progress, position, onAnswered).send();
    }
}
