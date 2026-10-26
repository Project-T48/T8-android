package com.project_t48.t8.fragment;

import static com.project_t48.t8.model.modelCommonWs.addMessageToGroup;
import static com.project_t48.t8.model.modelCommonWs.getMapGroupConnected;
import static com.project_t48.t8.model.modelCommonWs.getMapMessageGroups;
import static com.project_t48.t8.model.modelCommonWs.getUserService;

import android.content.Context;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.ImageButton;
import android.widget.EditText;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityPermission;
import com.project_t48.t8.adapter.adapterMessageGroup;
import com.project_t48.t8.appelReseau.callDownloadImageUrl;
import com.project_t48.t8.chat.AttachmentComposer;
import com.project_t48.t8.chat.ChatHistoryLoader;
import com.project_t48.t8.chat.MediaPreviewPopup;
import com.project_t48.t8.chat.MessageActions;
import com.project_t48.t8.chat.MessageExpiry;
import com.projectt48.T6.enums.enumLength;
import com.projectt48.T6.enums.enumWs;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionCompilCircleRule;
import com.project_t48.t8.fonction.fonctionIdUtil;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionPreCachingLayoutManager;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelKeyGroupUser;
import com.projectt48.T6.model.modelMediaSend;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelReportedWsResponse;
import com.project_t48.t8.webSocket.webSocketHiF;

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
    private final ImageView addMedia, addCamera;
    /**
     * The Parent.
     */
    @NonNull
    private final View parent;
    private final HashMap<String, String> messageActualGroup = new HashMap<>();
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
     * Les vues du contrôleur : la zone de saisie, la liste des messages, la liste des pièces jointes
     * et le bouton d'envoi. Elles étaient publiques et modifiables de partout ; personne ne les lisait
     * de l'extérieur, et l'état du chat ne se change que par les méthodes de cette classe.
     */
    private EditText message_user;
    private RecyclerView messagesContainer;
    private ImageButton sendButton;
    /**
     * The Adapter.
     */
    private volatile adapterMessageGroup adapter;
    @Nullable
    private String idMessagePresCall;
    /**
     * La règle du cercle relevée à l'ouverture du groupe : le bouton des photos la consulte au clic.
     */
    @Nullable
    private fonctionCompilCircleRule circleRule;
    /**
     * Vrai une fois la caméra câblée : elle l'est une seule fois, au premier groupe où le cercle l'autorise.
     */
    private boolean cameraWired = false;
    /**
     * Vrai le temps de remettre le brouillon dans la saisie : l'écouteur n'annonce alors rien.
     */
    private boolean restoringDraft = false;
    /**
     * L'écouteur de la saisie : un seul, posé une fois à la construction. Recréé à chaque groupe ouvert,
     * il en laissait deux actifs, donc deux annonces de saisie par frappe.
     */
    private final TextWatcher textWatcher = new TextWatcher() {

        @Override
        public void afterTextChanged(Editable s) {
        }

        @Override
        public void beforeTextChanged(CharSequence s, int start, int count, int after) {
        }

        @Override
        public void onTextChanged(@NonNull CharSequence s, int start, int before, int count) {
            if (restoringDraft) return;
            final modelGroup group = getCurrentGroup();
            final adapterMessageGroup messages = adapter;
            if (group == null || messages == null) return;

            // le brouillon est le texte entier de la saisie : y ajouter la saisie répétait le texte à chaque frappe
            final String idGroup = group.getIdGroup();
            messageActualGroup.put(idGroup, s.toString());

            final modelKeyGroupUser key = fonctionUserPreferences.getCommonKey(idGroup);
            if (key == null) return;
            final enumWs tagFutureMessage = messages.getTagFutureMessage(fonctionUserPreferences.getIdUserCurrent());
            if (s.length() > 0 && tagFutureMessage == enumWs.presCallMessageWs) {
                if (idMessagePresCall == null)
                    idMessagePresCall = fonctionIdUtil.generate(enumLength.idMedium);
                modelMessageGroup message = new modelMessageGroup();
                message.setIdGroup(idGroup);
                message.setIdMessage(idMessagePresCall);
                message.setIdUser(fonctionUserPreferences.getIdUserCurrent());
                message.setDate(System.currentTimeMillis());
                message.setMessage(null);
                message.setKeyMessage(key.getPresCall());
                webSocketHiF.sendMsgMessage(message);
            } else if (s.length() == 0 && tagFutureMessage == enumWs.notificationMessageWs) {
                // le texte est vide : l'indicateur de saisie se retire. Effacer un caractère d'un texte
                // qui en garde d'autres ne le retire pas.
                if (idMessagePresCall == null)
                    idMessagePresCall = fonctionIdUtil.generate(enumLength.idMedium);
                modelMessageGroup message = new modelMessageGroup();
                message.setIdGroup(idGroup);
                message.setIdMessage(idMessagePresCall);
                message.setIdUser(fonctionUserPreferences.getIdUserCurrent());
                message.setDate(System.currentTimeMillis());
                message.setMessage(null);
                message.setKeyMessage(key.getDeletePresCall());
                webSocketHiF.sendMsgMessage(message);
                idMessagePresCall = null;
            }
        }
    };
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
        View rootInclude = parent.findViewById(R.id.include);
        View mediaInclude = parent.findViewById(R.id.include_media);
        this.parent = parent;
        sendButton = rootInclude.findViewById(R.id.send_message);
        message_user = rootInclude.findViewById(R.id.message_user);
        addMedia = mediaInclude.findViewById(R.id.add_media_content_by_gallery);
        addCamera = mediaInclude.findViewById(R.id.add_media_content_by_camera);
        actions = new MessageActions(context, this::getCurrentGroup);
        attachments = new AttachmentComposer(context, parent.findViewById(R.id.recyclerSendMediaContentMessage),
                this::getCurrentGroup,
                (idGroup, idUser, idMessage) -> actions.record(idGroup, idUser, idMessage, "", true, Snackbar.LENGTH_SHORT));
        history = new ChatHistoryLoader(context, messagesContainer, this::getCurrentGroup, () -> adapter);
        preview = new MediaPreviewPopup(context);
        wireControls();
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

            if (!messageActualGroup.containsKey(getCurrentGroup().getIdGroup()))
                messageActualGroup.put(getCurrentGroup().getIdGroup(), "");
            actualizeList();
            getUserService(fonctionUserPreferences.getIdUserCurrent());

            new callDownloadImageUrl(context, getCurrentGroup().getBackground(), fonctionModificationInterface.convertDpToPx(context, 300), fonctionModificationInterface.convertDpToPx(context, 300), messagesContainer).executeOrder();

            messagesContainer.setAdapter(getAdapter(messagesContainer));
            // le brouillon du groupe revient dans la saisie sans annoncer de frappe : l'écouteur, qui
            // est le seul, ne dit rien le temps de l'affectation. La saisie d'un autre groupe ne reste pas.
            restoringDraft = true;
            try {
                final String draft = messageActualGroup.get(getCurrentGroup().getIdGroup());
                message_user.setText(draft != null ? draft : "");
            } finally {
                restoringDraft = false;
            }
            refreshRights();
            fonctionUserPreferences.ApplyThemeForView(message_user, -1);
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
     * Câble les contrôles, une seule fois : ils ne dépendent pas du groupe affiché, qui se lit au clic.
     * Les refaire à chaque groupe ouvert empilait les écouteurs de la caméra et de la saisie.
     */
    private void wireControls() {
        addMedia.setOnClickListener((view) -> {
            final fonctionCompilCircleRule rule = circleRule;
            if (rule == null) return;
            if (rule.infoCircleWs(R.integer.IMAGE, false) && rule.getSizeRule() > 0) {
                // la galerie ne s'ouvre qu'avec l'accès aux photos et aux vidéos, demandé à ce moment-là
                activityPermission.ensure(context, activityPermission.Kind.MEDIA, () ->
                        new fonctionModificationInterface(context, null)
                                .ListenerPickerMedia(parent.findViewById(R.id.include_media_picker), null, true, true, attachments, R.color.color_Cyan_Light, true));
            } else {
                fonctionSnackBarService.make(context, context.getResources().getString(R.string.picker_image_no_authorise), Snackbar.LENGTH_LONG).show();
            }
        });
        message_user.addTextChangedListener(textWatcher);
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
        sendButton.setOnClickListener(v -> {
            if (getCurrentGroup() == null) return;
            messageActualGroup.remove(getCurrentGroup().getIdGroup());
            messageActualGroup.put(getCurrentGroup().getIdGroup(), "");

            final String messageText = message_user.getText().toString();
            if (idMessagePresCall == null)
                idMessagePresCall = fonctionIdUtil.generate(enumLength.idMedium);
            if (attachments.hasAttachments()) {
                SendMediaContent();
            } else {
                if (!TextUtils.isEmpty(messageText)) {
                    actions.record(getCurrentGroup().getIdGroup(), fonctionUserPreferences.getIdUserCurrent(),
                            idMessagePresCall, messageText, false, Snackbar.LENGTH_LONG);

                    modelMessageGroup message = new modelMessageGroup();
                    message.setIdGroup(getCurrentGroup().getIdGroup());
                    message.setIdMessage(idMessagePresCall);
                    message.setIdUser(fonctionUserPreferences.getIdUserCurrent());
                    message.setDate(System.currentTimeMillis());
                    message.setMessage(messageText);
                    message.setKeyMessage(fonctionUserPreferences.getCommonKey(getCurrentGroup().getIdGroup()).getMessageKey());
                    message_user.setText(null);
                    message_user.clearFocus();
                    InputMethodManager imm = (InputMethodManager) Objects.requireNonNull(context).getSystemService(Context.INPUT_METHOD_SERVICE);
                    assert imm != null;
                    imm.hideSoftInputFromWindow(message_user.getWindowToken(), 0);
                    webSocketHiF.sendMsgMessage(message);
                    idMessagePresCall = null;
                }
            }
        });
    }

    /**
     * Relève la règle du cercle à l'ouverture du groupe : elle décide du bouton des photos, au clic, et de
     * la caméra, câblée une seule fois au premier groupe où elle est autorisée. Sans l'autorisation, un
     * bandeau le dit.
     */
    private void refreshRights() {
        circleRule = new fonctionCompilCircleRule(fonctionUserPreferences.getIdUserCurrent(), null);
        if (circleRule.infoCircleWs(R.integer.IMAGE, false) && circleRule.getSizeRule() > 0) {
            if (!cameraWired) {
                // la caméra ne s'ouvre qu'avec son autorisation, demandée au clic
                new fonctionModificationInterface(context, null).camera(parent.findViewById(R.id.include_camera),
                        activityPermission.gate(addCamera, activityPermission.Kind.CAMERA), null, true, attachments);
                cameraWired = true;
            }
        } else {
            fonctionSnackBarService.make(context, context.getResources().getString(R.string.picker_image_no_authorise), Snackbar.LENGTH_LONG).show();
        }
    }

    private void SendMediaContent() {
        if (idMessagePresCall == null)
            idMessagePresCall = fonctionIdUtil.generate(enumLength.idMedium);

        message_user.setEnabled(false); // on bloque les control
        sendButton.setEnabled(false);
        addMedia.setEnabled(false);
        addCamera.setEnabled(false);
        // les pièces jointes affichées : celles du sélecteur comme celles de la caméra
        final ArrayList<modelMediaSend> list = attachments.snapshot();

        attachments.sendMedia(idMessagePresCall, list);
        idMessagePresCall = null;

        // les contrôles étaient rendus après l'attente des deux appels — une attente tenue sur
        // le fil d'affichage, qui figeait l'écran le temps du réseau. Le message est déjà parti
        // par le WebSocket : rien n'oblige l'utilisateur à patienter, un échec se dira par le
        // bandeau d'erreur
        new fonctionModificationInterface(context, null).camera(parent,
                activityPermission.gate(addCamera, activityPermission.Kind.CAMERA), null, true, attachments);
        new fonctionModificationInterface(context, null).ListenerPickerMedia(parent, null, true, true, attachments, R.color.color_Green, false);
        // les contrôles se rendent même sans liste de pièces jointes : sinon la saisie restait bloquée
        message_user.setEnabled(true); // on debloque les control
        sendButton.setEnabled(true);
        addMedia.setEnabled(true);
        addCamera.setEnabled(true);
        message_user.setText(null);
        message_user.clearFocus();
        InputMethodManager imm = (InputMethodManager) Objects.requireNonNull(context).getSystemService(Context.INPUT_METHOD_SERVICE);
        assert imm != null;
        imm.hideSoftInputFromWindow(message_user.getWindowToken(), 0);
        attachments.clear();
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
