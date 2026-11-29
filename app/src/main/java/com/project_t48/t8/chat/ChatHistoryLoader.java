package com.project_t48.t8.chat;

import android.content.Context;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.adapter.MessageListAdapter;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionLoadMessages;
import com.project_t48.t8.fonction.fonctionLoadUsers;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.interfaces.interfaceOnLoadMoreListener;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelRequestGroup;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.function.Supplier;
import com.projectt48.T7.chat.MessageMerge;

/**
 * Charge les anciens messages du groupe affiché, quand la liste est remontée jusqu'en haut.
 *
 * <p>L'adaptateur de la liste prévient ce chargeur ({@link #onLoadMore()}) ; il pose une ligne d'attente
 * en tête, demande les messages du groupe, et n'ajoute à la liste que ceux qu'elle n'a pas. Un échec ne
 * retire que la ligne d'attente : la connexion en temps réel appartient au service, pas à l'écran.
 */
public final class ChatHistoryLoader implements interfaceOnLoadMoreListener {

    private static final String TAG = "ChatHistoryLoader";

    /**
     * Ce que l'écran fait de l'arrivée des profils d'auteurs : rien, ils alimentent le cache.
     */
    private static final fonctionLoadUsers.listener IGNORE_PROFILES = new fonctionLoadUsers.listener() {
        @Override
        public void FinishedUserForGroup(@Nullable String idGroup, @Nullable enumRefKeyCommon keyCommon,
                                         @Nullable ArrayList<modelGroup> groups) {
        }

        @Override
        public void FinishedUserForRequestGroup(@Nullable ArrayList<modelRequestGroup> requestGroupUsers) {
        }
    };

    /**
     * La session de chat : la liste des messages du groupe, et les profils des auteurs qui arrivent.
     */
    private final ChatSession session;
    private final RecyclerView messagesContainer;
    private final Supplier<modelGroup> currentGroup;
    private final Supplier<MessageListAdapter> adapterSource;
    /** The server of the chat: its messages and its authors are read there (HiF DISCUSSION.md phase 3). */
    private final Supplier<ChatServer> server;
    /**
     * Lu par les rappels réseau, rendu sur le fil d'affichage.
     */
    @Nullable
    private volatile Context context;

    /**
     * @param session           la session de chat
     * @param messagesContainer la liste des messages, où la ligne d'attente est annoncée
     * @param currentGroup      le groupe affiché, ou {@code null}
     * @param adapter           l'adaptateur de la liste, ou {@code null} tant qu'il n'existe pas
     */
    public ChatHistoryLoader(@NonNull Context context, @NonNull ChatSession session,
                             @NonNull RecyclerView messagesContainer,
                             @NonNull Supplier<modelGroup> currentGroup,
                             @NonNull Supplier<MessageListAdapter> adapter,
                             @NonNull Supplier<ChatServer> server) {
        this.server = server;
        this.context = context;
        this.session = session;
        this.messagesContainer = messagesContainer;
        this.currentGroup = currentGroup;
        this.adapterSource = adapter;
    }

    /**
     * Rend le contexte : un chargement en cours qui se termine après ne touche plus l'écran.
     */
    public void release() {
        context = null;
    }

    @Override
    public void onLoadMore() {
        final MessageListAdapter adapter = adapterSource.get();
        if (adapter != null && adapter.isReloading()) {
            fonctionCallHandlerSecure.runOnUiThread(() -> {
                adapter.addReload(messagesContainer);
                load();
            });
        }
    }

    private void load() {
        final Context ctx = context;
        final MessageListAdapter adapter = adapterSource.get();
        final modelGroup group = currentGroup.get();
        if (ctx == null || adapter == null || group == null || !adapter.isReloading()) return;

        final ArrayList<String> idGroups = new ArrayList<>();
        idGroups.add(group.getIdGroup());
        final ChatServer here = server.get();
        if (here.address().isEmpty()) {
            new fonctionLoadMessages(ctx, idGroups, this::onLoaded, this::onFailed).send();
            return;
        }
        // an instance's pane: its own messages, read on it
        final String idGroup = group.getIdGroup();
        here.call(client -> client.messages().ofGroups(idGroups),
                new com.project_t48.t8.client.t8Call.onResult<java.util.List<modelMessageGroup>>() {
                    @Override
                    public void onSuccess(java.util.List<modelMessageGroup> messages) {
                        final HashMap<String, ArrayList<modelMessageGroup>> byGroup = new HashMap<>();
                        byGroup.put(idGroup, new ArrayList<>());
                        if (messages != null) {
                            for (modelMessageGroup message : messages) {
                                if (message != null) byGroup.computeIfAbsent(message.getIdGroup(), key -> new ArrayList<>()).add(message);
                            }
                        }
                        onLoaded(byGroup);
                    }

                    @Override
                    public void onFailure(@Nullable String reason) {
                        onFailed(reason);
                    }
                });
    }

    private void onLoaded(@NonNull HashMap<String, ArrayList<modelMessageGroup>> messagesByGroup) {
        final Context ctx = context;
        final MessageListAdapter adapter = adapterSource.get();
        final modelGroup group = currentGroup.get();
        if (ctx == null || adapter == null || group == null) return;

        final String idGroup = group.getIdGroup();
        final ArrayList<modelMessageGroup> received = messagesByGroup.get(idGroup);

        // les profils alimentent le cache d'affichage ; l'écran n'attend rien de leur arrivée, les
        // messages sont déjà là. Les auteurs de cette page seulement, chacun une fois.
        final ArrayList<String> authors = MessageMerge.authorsOf(received);
        if (!authors.isEmpty() && !server.get().address().isEmpty()) {
            // an instance's authors are asked of it, through the directory of its pane
            session.users().request(authors);
        } else if (!authors.isEmpty()) {
            try {
                new fonctionLoadUsers(ctx, session, IGNORE_PROFILES, authors, idGroup).send();
            } catch (RuntimeException e) {
                // un profil manquant ne doit pas empêcher d'afficher la page : l'erreur se lit au journal
                Log.w(TAG, "profils des auteurs non demandés", e);
            }
        }

        final ArrayList<modelMessageGroup> current = session.groups().messages(idGroup);
        if (received == null || current == null) {
            fonctionSnackBarService.make(ctx, ctx.getResources().getString(R.string.error_load_message_title), Snackbar.LENGTH_LONG).show();
            adapter.removeReload();
            return;
        }

        // le serveur rend tous les messages du groupe, pas une page : on ne garde que ceux que la
        // liste n'a pas, sans quoi chaque rechargement la doublait.
        // addAll retire la ligne d'attente, annonce l'insertion et lève l'indicateur de chargement :
        // celui-ci restait levé, et le rechargement ne repartait plus
        adapter.addAll(MessageMerge.missing(MessageMerge.idsOf(current), received), true);
    }

    private void onFailed(@Nullable String reason) {
        final Context ctx = context;
        final MessageListAdapter adapter = adapterSource.get();
        if (ctx == null || adapter == null) return;

        // un chargement raté pendant un simple défilement ne coupe pas le chat : la connexion en temps
        // réel appartient au service. La ligne d'attente ne doit pas rester après un échec ; seul
        // l'indicateur d'attente est retiré.
        adapter.removeReload();
        fonctionSnackBarService.make(ctx, ctx.getResources().getString(R.string.error_text_url_server), Snackbar.LENGTH_LONG).show();
    }
}
