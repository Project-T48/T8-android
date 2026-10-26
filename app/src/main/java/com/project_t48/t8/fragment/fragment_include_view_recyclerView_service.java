package com.project_t48.t8.fragment;

import static com.project_t48.t8.model.modelCommonWs.addMessageToGroup;
import static com.project_t48.t8.model.modelCommonWs.getMapGroupConnected;
import static com.project_t48.t8.model.modelCommonWs.getMapMessageGroups;
import static com.project_t48.t8.model.modelCommonWs.getUserService;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.media.MediaMetadataRetriever;
import android.net.Uri;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.DisplayMetrics;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.WindowManager;
import android.view.inputmethod.InputMethodManager;
import android.widget.ImageButton;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.PopupWindow;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityPermission;
import com.project_t48.t8.adapter.adapterInternalItemMessage;
import com.project_t48.t8.adapter.adapterMessageGroup;
import com.project_t48.t8.adapter.adapterPicker;
import com.project_t48.t8.adapter.adapterSendMediaContent;
import com.project_t48.t8.appelReseau.callDownloadImageUrl;
import com.project_t48.t8.fonction.fonctionAttachMedia;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.fonctionLoadMessages;
import com.project_t48.t8.fonction.fonctionLoadUsers;
import com.projectt48.T6.enums.enumLength;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.enums.enumWs;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionCommonDownloadBitmap;
import com.project_t48.t8.fonction.fonctionCompilCircleRule;
import com.project_t48.t8.fonction.fonctionIdUtil;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionPickerSelect;
import com.project_t48.t8.fonction.fonctionPreCachingLayoutManager;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.interfaces.interfaceOnLoadMoreListener;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelKeyGroupUser;
import com.projectt48.T6.model.modelMedia;
import com.project_t48.t8.model.modelMediaContentRead;
import com.projectt48.T6.model.modelMediaSend;
import com.projectt48.T6.model.modelMessageGroup;
import com.project_t48.t8.model.modelPublicInfo;
import com.projectt48.T6.model.modelReportedWsResponse;
import com.projectt48.T6.model.modelRequestGroup;
import com.project_t48.t8.webSocket.webSocketHiF;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The type Fragment include view recycler view service.
 */
public class fragment_include_view_recyclerView_service implements fonctionT8Dialog.ListenerActionButtonChat, fonctionT8Dialog.ActionCamera, adapterInternalItemMessage.inflaterContentMedia, interfaceOnLoadMoreListener, fonctionPickerSelect.FonctionPickerResult {

    /**
     * La durée d'affichage d'un message par auteur. Lue par les fils du flux comme par l'affichage :
     * la table est concurrente, et n'est remplie qu'avec une règle établie (voir
     * {@link fonctionCompilCircleRule#isResolved()}).
     */
    private static final ConcurrentHashMap<String, Long> timeDisplayForUser = new ConcurrentHashMap<>();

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
    /**
     * The Id user array list.
     */
    private final ArrayList<String> idUserArrayList = new ArrayList<>();
    private final HashMap<String, String> messageActualGroup = new HashMap<>();
    /**
     * Les vues du contrôleur : la zone de saisie, la liste des messages, la liste des pièces jointes
     * et le bouton d'envoi. Elles étaient publiques et modifiables de partout ; personne ne les lisait
     * de l'extérieur, et l'état du chat ne se change que par les méthodes de cette classe.
     */
    private EditText message_user;
    private RecyclerView messagesContainer, recyclerViewSendMediaContent;
    private ImageButton sendButton;
    /**
     * The Adapter.
     */
    private volatile adapterMessageGroup adapter;
    /**
     * The Map of media.
     */
    private ConcurrentHashMap<String, modelMediaSend> MapOfMedia;
    @Nullable
    private String idMessagePresCall;
    private com.project_t48.t8.adapter.adapterSendMediaContent adapterSendMediaContent;
    /**
     * The Camera result.
     */
    private boolean cameraResult;
    private ConcurrentHashMap<String, adapterPicker.selected> multipleSelect;
    /**
     * The Clear.
     */
    private boolean clear;
    /**
     * L'écouteur de la saisie : un seul pour toute la vie du contrôleur. Recréé à chaque groupe ouvert,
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
        recyclerViewSendMediaContent = parent.findViewById(R.id.recyclerSendMediaContentMessage);

    }

    /**
     * Is obsolete boolean.
     *
     * @param date   the date
     * @param idUser the id user
     * @return the boolean
     */
    public static boolean isObsolete(long date, @NonNull String idUser) {

        long DateDisplay = System.currentTimeMillis() - date;
        Long limit = idUser != null ? timeDisplayForUser.get(idUser) : null;
        if (limit == null) {
            final fonctionCompilCircleRule rule = new fonctionCompilCircleRule(idUser, null);
            limit = rule.getTimeDisplayMessageRule();
            // un profil encore inconnu donne la règle par défaut : la garder figerait cette valeur
            if (idUser != null && rule.isResolved()) timeDisplayForUser.put(idUser, limit);
        }
        return DateDisplay > limit;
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
        final ArrayList<modelMessageGroup> list = getMapMessageGroups(shown.getIdGroup());
        if (list == null) return;

        // les fils du flux écrivent dans cette liste sous son verrou : le parcours le prend aussi
        synchronized (list) {
            for (modelMessageGroup message : list) {
                if (message != null) message.setObsolete(isObsolete(message.getDate(), message.getIdUser()));
            }
        }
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

            MapOfMedia = new ConcurrentHashMap<>();
            adapterSendMediaContent = new adapterSendMediaContent(Objects.requireNonNull(context));
            recyclerViewSendMediaContent.setLayoutManager(new LinearLayoutManager(Objects.requireNonNull(context), LinearLayoutManager.HORIZONTAL, false));
            recyclerViewSendMediaContent.setVisibility(View.GONE);
            recyclerViewSendMediaContent.setAdapter(adapterSendMediaContent);

            new callDownloadImageUrl(context, getCurrentGroup().getBackground(), fonctionModificationInterface.convertDpToPx(context, 300), fonctionModificationInterface.convertDpToPx(context, 300), false, messagesContainer).executeOrder();

            messagesContainer.setAdapter(getAdapter(messagesContainer));
            messagesContainer.setItemViewCacheSize(45);
            messagesContainer.setNestedScrollingEnabled(false);
            // le brouillon du groupe revient dans la saisie sans annoncer de frappe : l'écouteur, qui
            // est le seul, est retiré le temps de l'affectation. La saisie d'un autre groupe ne reste pas.
            message_user.removeTextChangedListener(textWatcher);
            final String draft = messageActualGroup.get(getCurrentGroup().getIdGroup());
            message_user.setText(draft != null ? draft : "");
            message_user.addTextChangedListener(textWatcher);
            initControls();
            fonctionUserPreferences.ApplyThemeForView(recyclerViewSendMediaContent, -1);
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
     * Init controls.
     */
    private void initControls() {
        adapter.setInterfaceOnLoadMoreListener(this);
        fonctionCompilCircleRule circleRule = new fonctionCompilCircleRule(fonctionUserPreferences.getIdUserCurrent(), null);
        addMedia.setOnClickListener((view) -> {
            clear = true;
            PickerResult(multipleSelect, false);
            if (circleRule.infoCircleWs(R.integer.IMAGE, false) && circleRule.getSizeRule() > 0) {
                // la galerie ne s'ouvre qu'avec l'accès aux photos et aux vidéos, demandé à ce moment-là
                activityPermission.ensure(context, activityPermission.Kind.MEDIA, () ->
                        new fonctionModificationInterface(context, null)
                                .ListenerPickerMedia(parent.findViewById(R.id.include_media_picker), null, true, true, this, R.color.color_Cyan_Light, true));
            } else {
                fonctionSnackBarService.make(context, context.getResources().getString(R.string.picker_image_no_authorise), Snackbar.LENGTH_LONG).show();
            }
        });
        if (circleRule.infoCircleWs(R.integer.IMAGE, false) && circleRule.getSizeRule() > 0) {
            // la caméra ne s'ouvre qu'avec son autorisation, demandée au clic
            new fonctionModificationInterface(context, null).camera(parent.findViewById(R.id.include_camera),
                    activityPermission.gate(addCamera, activityPermission.Kind.CAMERA), null, true, this);
        } else {
            fonctionSnackBarService.make(context, context.getResources().getString(R.string.picker_image_no_authorise), Snackbar.LENGTH_LONG).show();
        }
        fonctionUserPreferences.ApplyThemeForView(message_user, -1);
        fonctionPreCachingLayoutManager layoutManager;
        DisplayMetrics displayMetrics = new DisplayMetrics();
        WindowManager windowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        if (windowManager != null) {
            windowManager.getDefaultDisplay().getMetrics(displayMetrics);
        }
        int height = displayMetrics.heightPixels;
        layoutManager = new fonctionPreCachingLayoutManager(context);
        layoutManager.setOrientation(LinearLayoutManager.VERTICAL);
        layoutManager.setStackFromEnd(true);
        layoutManager.setExtraLayoutSpace(height * 2);
        messagesContainer.setLayoutManager(layoutManager);
        sendButton.setOnClickListener(v -> {
            messageActualGroup.remove(getCurrentGroup().getIdGroup());
            messageActualGroup.put(getCurrentGroup().getIdGroup(), "");

            final String messageText = message_user.getText().toString();
            if (idMessagePresCall == null)
                idMessagePresCall = fonctionIdUtil.generate(enumLength.idMedium);
            if (adapterSendMediaContent.getItemCount() != 0) {
                cameraResult = false;
                SendMediaContent();
            } else {
                if (!TextUtils.isEmpty(messageText)) {
                    sendMessage(getCurrentGroup().getIdGroup(), fonctionUserPreferences.getIdUserCurrent(),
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

    private void SendMediaContent() {
        if (idMessagePresCall == null)
            idMessagePresCall = fonctionIdUtil.generate(enumLength.idMedium);

        message_user.setEnabled(false); // on bloque les control
        sendButton.setEnabled(false);
        addMedia.setEnabled(false);
        addCamera.setEnabled(false);
        // les pièces jointes affichées : celles du sélecteur comme celles de la caméra
        final ArrayList<modelMediaSend> list = adapterSendMediaContent != null
                ? adapterSendMediaContent.snapshot() : new ArrayList<>();

        sendMediaMessage(idMessagePresCall, list);
        idMessagePresCall = null;

        // les contrôles étaient rendus après l'attente des deux appels — une attente tenue sur
        // le fil d'affichage, qui figeait l'écran le temps du réseau. Le message est déjà parti
        // par le WebSocket : rien n'oblige l'utilisateur à patienter, un échec se dira par le
        // bandeau d'erreur
        clear = true;
        new fonctionModificationInterface(context, null).camera(parent,
                activityPermission.gate(addCamera, activityPermission.Kind.CAMERA), null, true, this::CameraAction);
        new fonctionModificationInterface(context, null).ListenerPickerMedia(parent, null, true, true, this::PickerResult, R.color.color_Green, false);
        // les contrôles se rendent même sans liste de pièces jointes : sinon la saisie restait bloquée
        message_user.setEnabled(true); // on debloque les control
        sendButton.setEnabled(true);
        addMedia.setEnabled(true);
        addCamera.setEnabled(true);
        recyclerViewSendMediaContent.setVisibility(View.GONE);
        message_user.setText(null);
        message_user.clearFocus();
        InputMethodManager imm = (InputMethodManager) Objects.requireNonNull(context).getSystemService(Context.INPUT_METHOD_SERVICE);
        assert imm != null;
        imm.hideSoftInputFromWindow(message_user.getWindowToken(), 0);
        MapOfMedia.clear();
        if (adapterSendMediaContent != null) adapterSendMediaContent.clear();
        PickerResult(multipleSelect, true);
    }

    /**
     * Envoie un message qui porte ces médias : il est annoncé par le flux, les fichiers sont déposés,
     * puis le message est enregistré. À appeler sur le fil d'affichage.
     *
     * <p>L'annonce précède le dépôt et part à tous les membres du groupe : elle ne porte que l'adresse
     * distante où chaque fichier sera déposé ({@link fonctionAttachMedia#announcedMedias}), jamais le
     * chemin du fichier sur ce téléphone. Chez le destinataire la ligne montre l'image d'erreur
     * jusqu'à l'arrivée du fichier, puis se rafraîchit avec le message définitif que le dépôt envoie.
     */
    private void sendMediaMessage(@NonNull String idMessage, @NonNull ArrayList<modelMediaSend> medias) {
        final String idGroup = getCurrentGroup().getIdGroup();
        final String userId = fonctionUserPreferences.getIdUserCurrent();
        final modelKeyGroupUser key = fonctionUserPreferences.getCommonKey(idGroup);
        if (key == null) {
            fonctionSnackBarService.make(context,
                    context.getResources().getString(R.string.error_text_InsertMessage), Snackbar.LENGTH_SHORT).show();
            return;
        }
        final String mainDir = fonctionAttachMedia.MAIN_DIR;
        final String subDir = fonctionAttachMedia.subDir(idGroup, idMessage);

        modelMessageGroup message = new modelMessageGroup();
        message.setIdGroup(idGroup);
        message.setIdMessage(idMessage);
        // une copie à l'adresse distante : les objets de l'écran de saisie portent le chemin local, que le
        // dépôt lit et que la réduction d'image modifie sur un autre fil pendant que le flux les sérialise
        message.setMediaSends(fonctionAttachMedia.announcedMedias(userId, idGroup, idMessage, medias));
        message.setIdUser(userId);
        message.setDate(System.currentTimeMillis());
        message.setMessage(null);
        message.setKeyMessage(key.getPresCall());
        webSocketHiF.sendMsgMessage(message);

        new fonctionAttachMedia(context, message, mainDir, subDir, medias).send();
        sendMessage(idGroup, userId, idMessage, "", true, Snackbar.LENGTH_SHORT);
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
            adapter = new adapterMessageGroup(Objects.requireNonNull(context), this, this, this, messagesContainer);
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

    /**
     * On action message.
     *
     * @param action the action
     */
    @Override
    public void onActionMessage(@NonNull modelPublicInfo info, @NonNull enumWs action) {

        new Thread(() -> {
            if (info.getMessageGroup() != null) {
                if (action.equals(enumWs.notificationPointMessageAddWs)) {
                    modelMessageGroup messageAddOrLess = new modelMessageGroup();
                    messageAddOrLess.setIdGroup(info.getMessageGroup().getIdGroup());
                    messageAddOrLess.setIdMessage(info.getMessageGroup().getIdMessage());
                    messageAddOrLess.setDate(System.currentTimeMillis());
                    messageAddOrLess.setIdUser(info.getMessageGroup().getIdUser()); // l'id de l'user qui envoie la requete
                    messageAddOrLess.setMessage(null);

                    fonctionCallHandlerSecure.runOnUiThread(() -> {
                        messageAddOrLess.setKeyMessage(fonctionUserPreferences.getCommonKey(getCurrentGroup().getIdGroup()).getAddKey());
                        t8Call.run(() -> t8Client.get(context).messages().togglePoint(
                                        getCurrentGroup().getIdGroup(), messageAddOrLess.getIdMessage(),
                                        info.getUserInfo().getIdUser(), info.getUserWs().getIdUser()),
                                new t8Call.onResult<String>() {

                                    @Override
                                    public void onSuccess(String code) {
                                        // un vote est définitif : il est retenu ici quelle que soit la réponse
                                        info.getMessageGroup().setUserVoted(true);
                                        // « exist » : déjà compté ; « author » : son propre message. Seul un vote
                                        // nouvellement enregistré s'annonce, sans quoi chaque membre connecté
                                        // compterait un point de plus
                                        if ("ok".equals(code)) webSocketHiF.sendMsgMessage(messageAddOrLess);
                                    }

                                    @Override
                                    public void onFailure(@Nullable String raison) {
                                        fonctionSnackBarService.make(context,
                                                context.getString(R.string.Error_chat_Other),
                                                Snackbar.LENGTH_SHORT).show();
                                    }
                                });
                    });
                } else if (action.equals(enumWs.notificationUpdateMessageWs)) {

                    info.getMessageGroup().setKeyMessage(fonctionUserPreferences.getCommonKey(info.getMessageGroup().getIdGroup()).getUpdateMessageKey());
                    t8Call.run(() -> t8Client.get(context).messages().update(
                                    info.getMessageGroup().getIdGroup(), info.getMessageGroup().getIdMessage(),
                                    info.getMessageGroup().getMessage(), info.getMessageGroup().getDate()),
                            new t8Call.onResult<String>() {

                                @Override
                                public void onSuccess(String code) {
                                    // la modification n'est diffusée aux autres membres qu'une fois
                                    // acceptée par le serveur
                                    webSocketHiF.sendMsgMessage(info.getMessageGroup());
                                }

                                @Override
                                public void onFailure(@Nullable String raison) {
                                    fonctionSnackBarService.make(context,
                                            context.getString(R.string.Error_chat_Other),
                                            Snackbar.LENGTH_SHORT).show();
                                }
                            });
                }

            }
        }).start();
    }

    /**
     * Interface inflater content media.
     *
     * @param mediaContentRead the media content read
     * @param parent           the parent
     */
    @Override
    public void InterfaceInflaterContentMedia(@NonNull modelMediaContentRead mediaContentRead, View parent) {

        //instantiate the popup.xml layout file
        LayoutInflater layoutInflater = (LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        assert layoutInflater != null;
        View customView = layoutInflater.inflate(R.layout.popup_chat_media_content, null);
        PopupWindow popupWindow = new PopupWindow(customView, WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
        popupWindow.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popupWindow.setOutsideTouchable(true);
        popupWindow.setFocusable(true);

        /**
         * The Image view media content.
         */
        ImageView imageViewMediaContent = customView.findViewById(R.id.detail_media_content_image);
        popupWindow.showAtLocation(parent, Gravity.CENTER, 0, 0);

        // l'aperçu s'ouvre tout de suite, l'image s'y pose à son arrivée ; elle est décodée à la taille
        // de la vue (250 dp), pas à celle de la photo
        final Context appContext = Objects.requireNonNull(context).getApplicationContext();
        final int side = Math.round(250 * context.getResources().getDisplayMetrics().density);
        new fonctionCommonDownloadBitmap(context, context.getString(R.string.url_first_contact))
                .setBackgroundGlide(mediaContentRead.getUrl())
                .override(side, side)
                .into(imageViewMediaContent);
        // fermé avant l'arrivée de l'image, l'aperçu n'attend plus rien
        popupWindow.setOnDismissListener(() -> Glide.with(appContext).clear(imageViewMediaContent));
    }

    /**
     * Picker result.
     *
     * @param multipleSelect the multiple select
     * @param remove         the remove
     */
    @Override
    public void PickerResult(@Nullable ConcurrentHashMap<String, adapterPicker.selected> multipleSelect, Boolean remove) {
        // la sélection du sélecteur, la liste des pièces jointes et les deux drapeaux ne bougent que
        // sur le fil d'affichage : ils étaient lus et écrits depuis des fils imbriqués
        fonctionCallHandlerSecure.runOnUiThread(() -> applyPickerResult(multipleSelect, remove));
    }

    private void applyPickerResult(@Nullable ConcurrentHashMap<String, adapterPicker.selected> multipleSelect, Boolean remove) {
        this.multipleSelect = multipleSelect;
        if (multipleSelect == null) {
            clear = false;
            if (!cameraResult) clearAttachments();
            return;
        }

        if (clear) {
            multipleSelect.clear();
            clear = false;
        } else if (!multipleSelect.isEmpty()) {
            if (remove != null && remove) {
                for (Entry<String, modelMediaSend> entry : MapOfMedia.entrySet()) {
                    String cle = entry.getKey();
                    if (!multipleSelect.containsKey(cle)) {
                        adapterSendMediaContent.remove(entry.getValue());
                        MapOfMedia.remove(cle);
                    }
                }
            } else {
                for (Entry<String, adapterPicker.selected> entry : multipleSelect.entrySet()) {
                    String cle = entry.getKey();
                    if (!MapOfMedia.containsKey(cle)) {
                        modelMediaSend mediaContentSend = new modelMediaSend();
                        mediaContentSend.setMediaSelectedBrut(entry.getValue().getMediaSelectedBrut());
                        mediaContentSend.setDate(System.currentTimeMillis());
                        mediaContentSend.setIdSend(fonctionIdUtil.generate(enumLength.idMedium));

                        MapOfMedia.putIfAbsent(cle, mediaContentSend);
                        adapterSendMediaContent.add(mediaContentSend);
                    }
                }
            }
            recyclerViewSendMediaContent.setVisibility(View.VISIBLE);
        } else if (!cameraResult) {
            clearAttachments();
        }
    }

    private void clearAttachments() {
        adapterSendMediaContent.clear();
        recyclerViewSendMediaContent.setVisibility(View.GONE);
        MapOfMedia.clear();
    }

    /**
     * Camera action.
     *
     * @param sendImmediately the send immediately
     * @param media           the media
     */
    @Override
    public void CameraAction(boolean sendImmediately, enumRefMedia mediaType, @Nullable File media) {
        new Thread(() -> {
            if (media == null) return;

            modelMediaSend mediaContentSend = new modelMediaSend();
            modelMedia mediaSelectedBrut = new modelMedia();

            final String path = media.getAbsolutePath();
            final int dot = path.lastIndexOf('.');
            mediaSelectedBrut.setPath(path);
            mediaSelectedBrut.setName(media.getName());
            mediaSelectedBrut.setMediaType(mediaType);
            // un fichier sans extension n'en déclare pas : substring(-1) levait une exception
            mediaSelectedBrut.setExtension(dot >= 0 ? path.substring(dot) : "");
            mediaContentSend.setDate(System.currentTimeMillis());
            mediaContentSend.setIdSend(fonctionIdUtil.generate(enumLength.idMedium));

            if (mediaType == enumRefMedia.simpleImage) {
                // en Mo comme les médias du sélecteur (voir readImage) et la règle du cercle
                mediaSelectedBrut.setSize(media.length() / (1024 * 1024));
            } else if (mediaType == enumRefMedia.simpleVideo) {
                MediaMetadataRetriever retriever = new MediaMetadataRetriever();
                // en minutes comme les médias du sélecteur (voir readVideo)
                long timeInMinute = 0;
                try {
                    retriever.setDataSource(Objects.requireNonNull(context), Uri.fromFile(media));
                    final String time = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
                    // une durée absente ou illisible donne une vidéo sans durée, non une exception
                    if (time != null) timeInMinute = fonctionCompilCircleRule.videoDurationMinutes(Long.parseLong(time));
                } catch (RuntimeException ignored) {
                } finally {
                    try {
                        retriever.release();
                    } catch (IOException ignored) {
                    }
                }
                mediaSelectedBrut.setSize(timeInMinute);
            }
            mediaContentSend.setMediaSelectedBrut(mediaSelectedBrut);

            fonctionCompilCircleRule circleRule = new fonctionCompilCircleRule(fonctionUserPreferences.getIdUserCurrent(), null);

            if ((mediaType == enumRefMedia.simpleImage && circleRule.infoCircleWs(R.integer.IMAGE, false))
                    || (mediaType == enumRefMedia.simpleVideo && circleRule.infoCircleWs(R.integer.VIDEO, false))) {
                boolean compress = fonctionUserPreferences.getCompressImage();
                // image : Mo contre une règle en Mo ; vidéo : minutes contre une règle en millisecondes, ramenée en minutes
                if ((mediaSelectedBrut.getSize() <= circleRule.getSizeRule() && mediaType == enumRefMedia.simpleImage)
                        || (mediaSelectedBrut.getSize() <= circleRule.getVideoDurationRuleMinutes() && mediaType == enumRefMedia.simpleVideo)
                        || (mediaType == enumRefMedia.simpleImage && compress)) {
                    if (sendImmediately) {
                        // envoi immédiat : un message qui ne porte que ce média, sans toucher aux pièces
                        // jointes en cours de rédaction
                        final ArrayList<modelMediaSend> alone = new ArrayList<>();
                        alone.add(mediaContentSend);
                        fonctionCallHandlerSecure.runOnUiThread(() -> {
                            if (getCurrentGroup() == null) return;
                            sendMediaMessage(fonctionIdUtil.generate(enumLength.idMedium), alone);
                        });
                    } else {
                        fonctionCallHandlerSecure.runOnUiThread(() -> {
                            cameraResult = true;
                            recyclerViewSendMediaContent.setVisibility(View.VISIBLE);
                            mediaContentSend.setPosition(adapterSendMediaContent.getItemCount());
                            adapterSendMediaContent.add(mediaContentSend);
                        });
                    }
                } else {
                    fonctionCallHandlerSecure.runOnUiThread(() -> fonctionSnackBarService.make(context, context.getResources().getString(R.string.picker_max_size_error_start), Snackbar.LENGTH_LONG).show());
                }
            } else {
                fonctionCallHandlerSecure.runOnUiThread(() -> fonctionSnackBarService.make(context, context.getResources().getString(R.string.picker_Camera_media_no_authorise), Snackbar.LENGTH_SHORT).show());
            }
        }).start();
    }

    /**
     * On load more.
     */
    @Override
    public void onLoadMore() {
        if (adapter.isReloading()) {
            fonctionCallHandlerSecure.runOnUiThread(() -> {
                adapter.addReload(messagesContainer);
                getReselectMessage(adapter.getItemCount(), fonctionUserPreferences.getSizeImport());
            });
        }
    }

    /**
     * Gets reselect message.
     *
     * @param nbEntry the nb entry
     * @param nbWant  the nb want
     */
    private void getReselectMessage(int nbEntry, int nbWant) {
        if (adapter != null && adapter.isReloading()) {
            ArrayList<String> idGroups = new ArrayList<String>();
            idGroups.add(getCurrentGroup().getIdGroup());
            new fonctionLoadMessages(context, idGroups, hashMapForMessage -> {
                final String idGroup = getCurrentGroup().getIdGroup();
                final ArrayList<modelMessageGroup> received = hashMapForMessage.get(idGroup);

                try {
                    if (received != null) {
                        for (modelMessageGroup messageGroup : received) {
                            if (messageGroup != null && !idUserArrayList.contains(messageGroup.getIdUser())) {
                                idUserArrayList.add(messageGroup.getIdUser());
                            }
                        }
                    }
                    // les profils alimentent le cache d'affichage ; l'écran n'attend rien de leur
                    // arrivée, les messages sont déjà là
                    new fonctionLoadUsers(context, new fonctionLoadUsers.listener() {
                        @Override
                        public void FinishedUserForGroup(String idGroup, enumRefKeyCommon keyCommon, ArrayList<modelGroup> groups) {

                        }

                        @Override
                        public void FinishedUserForRequestGroup(ArrayList<modelRequestGroup> requestGroupUsers) {

                        }
                    }, idUserArrayList, idGroup).send();
                } catch (Exception | Error e) {
                    e.printStackTrace();
                }

                final ArrayList<modelMessageGroup> current = getMapMessageGroups(idGroup);
                if (received == null || current == null) {
                    fonctionSnackBarService.make(context, context.getResources().getString(R.string.Error_load_Message_title), Snackbar.LENGTH_LONG).show();
                    adapter.removeReload();
                    return;
                }

                // le serveur rend tous les messages du groupe, pas une page : on ne garde que ceux que la
                // liste n'a pas, sans quoi chaque rechargement la doublait
                final java.util.HashSet<String> known = new java.util.HashSet<>();
                synchronized (current) {
                    for (modelMessageGroup message : current) {
                        if (message != null && message.getIdMessage() != null) known.add(message.getIdMessage());
                    }
                }
                final ArrayList<modelMessageGroup> missing = new ArrayList<>();
                for (modelMessageGroup message : received) {
                    if (message != null && message.getIdMessage() != null && known.add(message.getIdMessage())) {
                        missing.add(message);
                    }
                }

                // addAll retire la ligne d'attente, annonce l'insertion et lève l'indicateur de chargement :
                // celui-ci restait levé, et le rechargement ne repartait plus
                adapter.addAll(missing, true);
            }, (raison) -> {
                // la ligne d'attente ne doit pas rester après un échec
                // un chargement raté pendant un simple défilement ne coupe pas le chat : la connexion en
                // temps réel appartient au service, seul l'indicateur d'attente est retiré
                adapter.removeReload();
                fonctionSnackBarService.make(context, context.getResources().getString(R.string.error_text_url_server), Snackbar.LENGTH_LONG).show();

            }).send();
        }
    }

    /**
     * Dépose le message sur le serveur.
     *
     * <p>Le message est déjà parti par le WebSocket quand cet appel commence : cet enregistrement
     * le rend durable, il ne conditionne pas son affichage. Seul son échec intéresse l'écran.
     */
    private void sendMessage(String idGroup, String idUser, String idMessage, String message,
                             boolean mediaContent, int duration) {
        final long date = System.currentTimeMillis();
        t8Call.run(() -> t8Client.get(Objects.requireNonNull(context)).messages()
                        .send(idGroup, idUser, idMessage, message, mediaContent, date),
                new t8Call.onResult<String>() {

                    @Override
                    public void onSuccess(String code) {
                    }

                    @Override
                    public void onFailure(@Nullable String raison) {
                        fonctionSnackBarService.make(context,
                                context.getResources().getString(R.string.error_text_InsertMessage),
                                duration).show();
                    }
                });
    }
}
