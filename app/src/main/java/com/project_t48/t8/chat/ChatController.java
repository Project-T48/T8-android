package com.project_t48.t8.chat;

import static com.project_t48.t8.model.modelCommonWs.addMessageToGroup;
import static com.project_t48.t8.model.modelCommonWs.getMapGroupConnected;
import static com.project_t48.t8.model.modelCommonWs.getMapMessageGroups;
import static com.project_t48.t8.model.modelCommonWs.getUserService;

import android.content.Context;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterMessageGroup;
import com.project_t48.t8.appelReseau.callDownloadImageUrl;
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

/**
 * Le chat d'un panneau : la liste des messages du groupe affiché, la saisie, les pièces jointes et
 * l'historique. C'est la façade que le service du chat (et la bulle) utilise ; chaque rôle est tenu par un
 * composant à part, que le contrôleur crée, relie et ferme :
 *
 * <ul>
 *   <li>{@link ChatComposer} — le champ, le bouton d'envoi, les brouillons, l'annonce de saisie ;</li>
 *   <li>{@link AttachmentComposer} — les pièces jointes, du sélecteur et de la caméra ;</li>
 *   <li>{@link ChatHistoryLoader} — les anciens messages, en haut de la liste ;</li>
 *   <li>{@link MessageActions} — voter, modifier, enregistrer un message ;</li>
 *   <li>{@link MediaPreviewPopup} — l'aperçu d'une image ;</li>
 *   <li>{@link MessageExpiry} — la durée d'affichage des messages.</li>
 * </ul>
 *
 * <p>Il ne se construit que par {@link #create} et se ferme par {@link #release()} : la bulle qui le porte
 * le fait en se retirant.
 */
public class ChatController {

    /**
     * La durée d'affichage d'un message, par auteur : celle de son cercle. Lue par les fils du flux comme
     * par l'affichage ; l'adaptateur et le minuteur des lignes la partagent.
     */
    private final MessageExpiry expiry = new MessageExpiry(idUser -> {
        final fonctionCompilCircleRule rule = new fonctionCompilCircleRule(idUser, null);
        return new MessageExpiry.Limit(rule.getTimeDisplayMessageRule(), rule.isResolved());
    });

    /**
     * Le contexte de la vue, rendu par {@link #release()}.
     *
     * <p>Il était statique et réassigné par chaque constructeur : deux conversations ouvertes se
     * partageaient donc le contexte de la dernière, et le contexte survivait à la vue. Il est annoncé
     * « nullable » parce qu'il l'est : après la fermeture de la bulle, plus rien ne l'utilise.
     */
    @Nullable
    private volatile Context context;
    /**
     * Vrai après {@link #release()} : le contrôleur ne répond plus à rien. Lu par les fils du flux comme par
     * l'affichage.
     */
    private volatile boolean released = false;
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
    private final RecyclerView messagesContainer;
    /**
     * The Adapter.
     */
    private volatile adapterMessageGroup adapter;
    /**
     * Le groupe affiché : écrit sur le fil d'affichage, lu par les fils du flux.
     */
    private volatile modelGroup currentModelGroup;

    /**
     * Crée le contrôleur d'un panneau de chat. Il vit jusqu'à {@link #release()}, que l'appelant doit
     * faire quand le panneau disparaît (la bulle le fait en se retirant).
     *
     * @param context le contexte de la bulle
     * @param parent  le panneau du chat (la liste des messages, la saisie, les pièces jointes)
     */
    public static ChatController create(@NonNull Context context, @NonNull View parent) {
        return new ChatController(context, parent);
    }

    private ChatController(Context context, @NonNull View parent) {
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
     * Ferme le contrôleur : la bulle qui le portait n'existe plus. Les composants rendent leurs vues et
     * leur contexte, la liste lâche son adaptateur, et les appels et rappels qui arrivent après ne font
     * plus rien. Sans effet la seconde fois.
     *
     * <p>Le contrôleur retenait le contexte et les écouteurs de ses vues aussi longtemps que la bulle ;
     * c'est maintenant à elle de le fermer en se retirant.
     */
    public void release() {
        if (released) return;
        released = true;
        adapter = null;
        currentModelGroup = null;
        context = null;
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            composer.release();
            attachments.release();
            history.release();
            actions.release();
            preview.release();
            messagesContainer.setAdapter(null);
        });
    }

    /**
     * Remove user from all group.
     *
     * @param idUser the id user
     */
    public void removeUserFromPreCallFromAllGroup(@NonNull String idUser) {
        final adapterMessageGroup messages = adapter;
        if (messages != null) messages.removeUserPresCall(idUser);
    }

    /**
     * Remove all message.
     */
    public void removeAllMessage() {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            final adapterMessageGroup messages = adapter;
            if (messages != null) messages.notifyDataSetChanged();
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
        if (released || idMessage == null) return;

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
                final adapterMessageGroup messages = adapter;
                if (messages != null && shown != null && idGroupOfMessage != null
                        && idGroupOfMessage.equals(shown.getIdGroup())) {
                    messages.notifyItemChanged(position);
                }
            });
            return;
        }
    }

    public modelGroup getCurrentGroup() {
        return this.currentModelGroup;
    }

    private void actualizeList() {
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
        if (released) return;
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            // fermé entre l'appel et l'exécution : rien à afficher
            final Context ctx = context;
            if (released || ctx == null) return;

            new fonctionModificationInterface(ctx, null).playCircleAnimation(parent, parent.getBackground(), null, false, true, () -> {

            });
            fonctionUserPreferences.ApplyThemeForView(parent, -1);
            currentModelGroup = group;

            actualizeList();
            getUserService(fonctionUserPreferences.getIdUserCurrent());

            new callDownloadImageUrl(ctx, getCurrentGroup().getBackground(), fonctionModificationInterface.convertDpToPx(ctx, 300), fonctionModificationInterface.convertDpToPx(ctx, 300), messagesContainer).executeOrder();

            messagesContainer.setAdapter(getAdapter(messagesContainer));
            composer.onGroupOpened();
            attachments.onGroupOpened();
        });
    }

    /**
     * Ajoute à la liste un message arrivé du flux, en bas. La ligne d'attente d'un rechargement est retirée
     * par l'adaptateur quand ce qu'elle attend arrive : en annoncer le retrait ici, sans la retirer de la
     * liste, désaccordait RecyclerView.
     */
    private void displayMessage(@NonNull adapterMessageGroup messages, @NonNull modelMessageGroup message) {
        messages.add(messagesContainer, message, false);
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
        final Context ctx = context;
        if (adapter == null && messagesContainer != null && ctx != null) {
            final adapterMessageGroup created = new adapterMessageGroup(ctx, this::getCurrentGroup, expiry, preview, actions, messagesContainer);
            created.setInterfaceOnLoadMoreListener(history);
            adapter = created;
        }
        return adapter;
    }

    /**
     * Include message group.
     *
     * @param messageGroup the message group
     */
    public void includeMessageGroup(@NonNull modelMessageGroup messageGroup) {
        if (released) return;
        // un auteur encore inconnu est demandé au passage, sans attendre sur ce fil : le message
        // s'affiche quand même, la ligne montrera un auteur provisoire
        getUserService(messageGroup.getIdUser());

        final modelGroup shown = getCurrentGroup();
        if (shown != null && shown.getIdGroup() != null && shown.getIdGroup().equals(messageGroup.getIdGroup())) {
            final adapterMessageGroup messages = adapter;
            if (messages != null) displayMessage(messages, messageGroup);
        } else {
            if (messageGroup.getTagMessage() == enumWs.notificationMessageWs)
                addMessageToGroup(messageGroup.getIdGroup(), false, messageGroup);
        }
    }
}
