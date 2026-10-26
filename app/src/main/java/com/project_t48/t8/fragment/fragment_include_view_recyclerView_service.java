package com.project_t48.t8.fragment;

import static com.project_t48.t8.model.modelCommonWs.addMessageToGroup;
import static com.project_t48.t8.model.modelCommonWs.getMapGroupConnected;
import static com.project_t48.t8.model.modelCommonWs.getMapMessageGroups;
import static com.project_t48.t8.model.modelCommonWs.getUserService;

import android.content.Context;
import android.view.View;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterMessageGroup;
import com.project_t48.t8.appelReseau.callDownloadImageUrl;
import com.project_t48.t8.chat.AttachmentComposer;
import com.project_t48.t8.chat.ChatComposer;
import com.project_t48.t8.chat.ChatHistoryLoader;
import com.project_t48.t8.chat.MediaPreviewPopup;
import com.project_t48.t8.chat.MessageActions;
import com.project_t48.t8.chat.MessageExpiry;
import com.projectt48.T6.enums.enumWs;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionCompilCircleRule;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionPreCachingLayoutManager;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelReportedWsResponse;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * The type Fragment include view recycler view service.
 */
public class fragment_include_view_recyclerView_service {

    /**
     * La durée d'affichage d'un message, par auteur : celle de son cercle. Lue par les fils du flux comme
     * par l'affichage ; l'adaptateur et le minuteur des lignes la partagent.
     */
    private final MessageExpiry expiry = new MessageExpiry(idUser -> {
        final fonctionCompilCircleRule rule = new fonctionCompilCircleRule(idUser, null);
        return new MessageExpiry.Limit(rule.getTimeDisplayMessageRule(), rule.isResolved());
    });

    /**
     * Le contexte de la vue.
     *
     * <p>Il était statique et réassigné par chaque constructeur : deux conversations ouvertes se
     * partageaient donc le contexte de la dernière, et le contexte survivait à la vue.
     */
    @Nullable
    private Context context = null;
    /**
     * The Parent.
     */
    @NonNull
    private final View parent;
    /**
     * Le chargement des anciens messages, quand la liste remonte jusqu'en haut.
     */
    private final ChatHistoryLoader history;
    /**
     * Voter, modifier et enregistrer un message.
     */
    private final MessageActions actions;
    /**
     * L'aperçu d'une image d'un message.
     */
    private final MediaPreviewPopup preview;
    /**
     * Les pièces jointes du message en cours de rédaction : le sélecteur, la caméra, la bande de vignettes.
     */
    private final AttachmentComposer attachments;
    /**
     * La zone de saisie : le champ, le bouton d'envoi, le brouillon de chaque groupe, l'annonce de saisie.
     */
    private final ChatComposer composer;
    /**
     * La liste des messages. Elle était publique et modifiable de partout ; personne ne la lisait de
     * l'extérieur, et l'état du chat ne se change que par les méthodes de cette classe.
     */
    private RecyclerView messagesContainer;
    /**
     * The Adapter.
     */
    private volatile adapterMessageGroup adapter;
    /**
     * Le groupe affiché : écrit sur le fil d'affichage, lu par les fils du flux.
     */
    private volatile modelGroup currentModelGroup;

    /**
     * Instantiates a new Fragment include view recycler view service.
     *
     * @param context            the context
     * @param imgLastUserMessage inutilisé : conservé pour l'appelant de la bulle
     * @param parent             the parent
     */
    public fragment_include_view_recyclerView_service(Context context, ImageView imgLastUserMessage, @NonNull View parent) {
        this.context = context;
        this.messagesContainer = parent.findViewById(R.id.dynamic);
        this.parent = parent;
        actions = new MessageActions(context, this::getCurrentGroup);
        attachments = new AttachmentComposer(context, parent, this::getCurrentGroup,
                (idGroup, idUser, idMessage) -> actions.record(idGroup, idUser, idMessage, "", true, Snackbar.LENGTH_SHORT));
        composer = new ChatComposer(context, parent, this::getCurrentGroup, () -> adapter, new ChatComposer.Listener() {
            @Override
            public boolean hasAttachments() {
                return attachments.hasAttachments();
            }

            @Override
            public void sendAttachments(@NonNull String idMessage) {
                attachments.send(idMessage);
            }

            @Override
            public void recordText(@NonNull String idGroup, @NonNull String idUser, @NonNull String idMessage, @NonNull String text) {
                actions.record(idGroup, idUser, idMessage, text, false, Snackbar.LENGTH_LONG);
            }
        });
        history = new ChatHistoryLoader(context, messagesContainer, this::getCurrentGroup, () -> adapter);
        preview = new MediaPreviewPopup(context);
        setUpList();
    }

    /**
     * Remove user from all group.
     *
     * @param idUser the id user
     */
    public void removeUserFromPreCallFromAllGroup(@NonNull String idUser) {
        if (adapter != null) adapter.removeUserPresCall(idUser);
    }

    /**
     * Remove all message.
     */
    public void removeAllMessage() {
        fonctionCallHandlerSecure.runOnUiThread(() -> {

            if (adapter != null) adapter.notifyDataSetChanged();
        });

    }

    /**
     * Display message report.
     *
     * @param reported the reported
     */
    public void displayMessageReport(@NonNull modelReportedWsResponse reported) {
        // idExtra désigne le message signalé
        final String idMessage = reported.getIdExtra();
        if (idMessage == null) return;

        final Map<String, modelGroup> mapGroupConnected = getMapGroupConnected();
        final Map<String, modelGroup> snapshot;
        synchronized (mapGroupConnected) {
            snapshot = new HashMap<>(mapGroupConnected);
        }

        for (Map.Entry<String, modelGroup> entry : snapshot.entrySet()) {
            final modelGroup group = entry.getValue();
            final ArrayList<modelMessageGroup> tempoList = group != null && group.getInfoMessage() != null
                    ? group.getInfoMessage().getMessageGroups() : null;
            if (tempoList == null) continue;

            int found = -1;
            synchronized (tempoList) {
                for (int i = 0; i < tempoList.size(); i++) {
                    final modelMessageGroup message = tempoList.get(i);
                    if (message != null && idMessage.equals(message.getIdMessage())) {
                        message.setUserReported(true);
                        found = i;
                        break;
                    }
                }
            }
            if (found < 0) continue;

            // c'était l'identifiant du message que l'on comparait à celui du groupe affiché ; c'est le
            // groupe où le message a été trouvé qui doit être celui de l'écran
            final String idGroupOfMessage = entry.getKey();
            final int position = found;
            fonctionCallHandlerSecure.runOnUiThread(() -> {
                final modelGroup shown = getCurrentGroup();
                if (adapter != null && shown != null && idGroupOfMessage != null
                        && idGroupOfMessage.equals(shown.getIdGroup())) {
                    adapter.notifyItemChanged(position);
                }
            });
            return;
        }
    }

    public modelGroup getCurrentGroup() {
        return this.currentModelGroup;
    }

    public void actualizeList() {
        final modelGroup shown = getCurrentGroup();
        if (shown == null) return;
        expiry.refresh(getMapMessageGroups(shown.getIdGroup()));
    }

    /**
     * Display group.
     *
     * @param group the group
     */
    public void displayGroup(modelGroup group) {
        fonctionCallHandlerSecure.runOnUiThread(() -> {

            new fonctionModificationInterface(context, null).playCircleAnimation(parent, parent.getBackground(), null, false, true, () -> {

            });
            fonctionUserPreferences.ApplyThemeForView(parent, -1);
            currentModelGroup = group;

            actualizeList();
            getUserService(fonctionUserPreferences.getIdUserCurrent());

            new callDownloadImageUrl(context, getCurrentGroup().getBackground(), fonctionModificationInterface.convertDpToPx(context, 300), fonctionModificationInterface.convertDpToPx(context, 300), messagesContainer).executeOrder();

            messagesContainer.setAdapter(getAdapter(messagesContainer));
            composer.onGroupOpened();
            attachments.onGroupOpened();
        });
    }

    /**
     * Display message.
     *
     * @param items        the items
     * @param item         the item
     * @param reverseOrder the reverse order
     */
    private void displayMessage(@Nullable ArrayList<modelMessageGroup> items, @Nullable modelMessageGroup item, Boolean reverseOrder) {

        // la ligne d'attente d'un rechargement est retirée par l'adaptateur quand ce qu'elle attend
        // arrive : en annoncer le retrait ici, sans la retirer de la liste, désaccordait RecyclerView
        if (items != null && !items.isEmpty()) {
            adapter.addAll(items, reverseOrder);
        } else if (item != null) {
            adapter.add(messagesContainer, item, reverseOrder);
        }

    }

    /**
     * Règle la liste des messages, une seule fois : ses réglages ne dépendent pas du groupe affiché. Les
     * refaire à chaque groupe ouvert recréait son gestionnaire.
     */
    private void setUpList() {
        // dix lignes détachées gardées pour un aller-retour de défilement : quarante-cinq, avec deux écrans
        // de mise en page d'avance, retenaient pour une conversation de quoi remplir plusieurs écrans
        messagesContainer.setItemViewCacheSize(10);
        messagesContainer.setNestedScrollingEnabled(false);
        // le dernier message est en bas. Le gestionnaire garde ses animations prédictives coupées : la
        // liste est modifiée par le flux, et une insertion annoncée pendant une animation désaccorde
        // RecyclerView. Son espace de mise en page d'avance est celui par défaut (600 px).
        final fonctionPreCachingLayoutManager layoutManager = new fonctionPreCachingLayoutManager(context);
        layoutManager.setOrientation(LinearLayoutManager.VERTICAL);
        layoutManager.setStackFromEnd(true);
        messagesContainer.setLayoutManager(layoutManager);
    }

    /**
     * Gets adapter.
     *
     * @param messagesContainer the messages container
     * @return the adapter
     */
    @Nullable
    public adapterMessageGroup getAdapter(@Nullable RecyclerView messagesContainer) {
        if (adapter == null && messagesContainer != null) {
            adapter = new adapterMessageGroup(Objects.requireNonNull(context), this, expiry, preview, actions, messagesContainer);
            adapter.setInterfaceOnLoadMoreListener(history);
        }
        return adapter;
    }

    /**
     * Include message group.
     *
     * @param messageGroup the message group
     */
    public void includeMessageGroup(@NonNull modelMessageGroup messageGroup) {
        // un auteur encore inconnu est demandé au passage, sans attendre sur ce fil : le message
        // s'affiche quand même, la ligne montrera un auteur provisoire
        getUserService(messageGroup.getIdUser());

        final modelGroup shown = getCurrentGroup();
        if (shown != null && shown.getIdGroup() != null && shown.getIdGroup().equals(messageGroup.getIdGroup())) {
            if (adapter != null) displayMessage(null, messageGroup, false);
        } else {
            if (messageGroup.getTagMessage() == enumWs.notificationMessageWs)
                addMessageToGroup(messageGroup.getIdGroup(), false, messageGroup);
        }
    }
}
