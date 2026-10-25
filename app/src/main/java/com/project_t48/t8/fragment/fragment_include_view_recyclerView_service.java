package com.project_t48.t8.fragment;

import static com.project_t48.t8.model.modelCommonWs.addMessageToGroup;
import static com.project_t48.t8.model.modelCommonWs.getMapGroupConnected;
import static com.project_t48.t8.model.modelCommonWs.getMapMessageGroups;
import static com.project_t48.t8.model.modelCommonWs.getUserService;
import static com.project_t48.t8.webSocket.webSocketHiF.interfaceMessageGroup;

import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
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
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.PopupWindow;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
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
import com.project_t48.t8.fonction.fonctionCompilCircleRule;
import com.project_t48.t8.fonction.fonctionIdUtil;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionPickerSelect;
import com.project_t48.t8.fonction.fonctionPreCachingLayoutManager;
import com.project_t48.t8.fonction.fonctionProtectedUser;
import com.project_t48.t8.fonction.fonctionSecureDataForSQL;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.interfaces.interfaceOnLoadMoreListener;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMedia;
import com.project_t48.t8.model.modelMediaContentRead;
import com.projectt48.T6.model.modelMediaSend;
import com.projectt48.T6.model.modelMessageGroup;
import com.project_t48.t8.model.modelPublicInfo;
import com.projectt48.T6.model.modelReportedWsResponse;
import com.projectt48.T6.model.modelRequestGroup;
import com.projectt48.T6.model.modelUserWs;
import com.project_t48.t8.service.serviceGroup;
import com.project_t48.t8.webSocket.webSocketHiF;

import java.io.File;
import java.io.IOException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;

/**
 * The type Fragment include view recycler view service.
 */
public class fragment_include_view_recyclerView_service implements fonctionT8Dialog.ListenerActionButtonChat, fonctionT8Dialog.ActionCamera, fonctionSecureDataForSQL.CancelForProtected, adapterInternalItemMessage.inflaterContentMedia, interfaceOnLoadMoreListener, fonctionPickerSelect.FonctionPickerResult {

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
     * The Image selected.
     */
    private final String[] imageSelected = new String[4];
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
     * The Message user.
     */
    public EditText message_user;
    /**
     * The Messages container.
     */
    public RecyclerView messagesContainer, /**
     * The Recycler view send media content.
     */
    recyclerViewSendMediaContent;
    /**
     * The Send button.
     */
    public Button sendButton;
    /**
     * The Img last user message.
     */
    protected volatile ImageView imgLastUserMessage;
    /**
     * The Adapter.
     */
    private adapterMessageGroup adapter;
    /**
     * The Map of media.
     */
    private ConcurrentHashMap<String, modelMediaSend> MapOfMedia;
    @Nullable
    private String idMessagePresCall;
    private com.project_t48.t8.adapter.adapterSendMediaContent adapterSendMediaContent;
    private String messageText;
    /**
     * The Camera result.
     */
    private boolean cameraResult;
    private ConcurrentHashMap<String, adapterPicker.selected> multipleSelect;
    /**
     * The Clear.
     */
    private boolean clear;
    private TextWatcher textWatcher;
    private modelGroup currentModelGroup;

    /**
     * Instantiates a new Fragment include view recycler view service.
     *
     * @param context            the context
     * @param imgLastUserMessage the img last user message
     * @param parent             the parent
     */
    public fragment_include_view_recyclerView_service(Context context, ImageView imgLastUserMessage, @NonNull View parent) {
        this.context = context;
        this.imgLastUserMessage = imgLastUserMessage;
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

        long DateDisplay = new Timestamp(System.currentTimeMillis()).getTime() - date;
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
        if (getMapGroupConnected().get(getCurrentGroup().getIdGroup()) != null && Objects.requireNonNull(getMapGroupConnected().get(getCurrentGroup().getIdGroup())).getInfoMessage().getMessageGroups() != null && !Objects.requireNonNull(getMapGroupConnected().get(getCurrentGroup().getIdGroup())).getInfoMessage().getMessageGroups().isEmpty()) {
            for (int i = 0; i < Objects.requireNonNull(getMapGroupConnected().get(getCurrentGroup().getIdGroup())).getInfoMessage().getMessageGroups().size(); i++) {

                if (Objects.requireNonNull(getMapGroupConnected().get(getCurrentGroup().getIdGroup())).getInfoMessage().getMessageGroups().get(i) != null) {
                    Objects.requireNonNull(getMapGroupConnected().get(getCurrentGroup().getIdGroup())).getInfoMessage().getMessageGroups().get(i).setObsolete(isObsolete(Objects.requireNonNull(getMapGroupConnected().get(getCurrentGroup().getIdGroup())).getInfoMessage().getMessageGroups().get(i).getDate(), Objects.requireNonNull(getMapGroupConnected().get(getCurrentGroup().getIdGroup())).getInfoMessage().getMessageGroups().get(i).getIdUser()));

                }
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

            new callDownloadImageUrl(context, getCurrentGroup().getBackground(), fonctionModificationInterface.convertDpToPx(context, 300), fonctionModificationInterface.convertDpToPx(context, 300), false, messagesContainer).executeOrder(Executors.newSingleThreadExecutor());

            messagesContainer.setAdapter(getAdapter(messagesContainer));
            messagesContainer.setItemViewCacheSize(45);
            messagesContainer.setNestedScrollingEnabled(false);
            message_user.removeTextChangedListener(textWatcher);
            if (messageActualGroup.containsKey(getCurrentGroup().getIdGroup()) && messageActualGroup.get(getCurrentGroup().getIdGroup()) != null && !messageActualGroup.get(getCurrentGroup().getIdGroup()).isEmpty()) {
                message_user.setText(messageActualGroup.get(getCurrentGroup().getIdGroup()));
            } else {
                messageActualGroup.remove(getCurrentGroup().getIdGroup());
                messageActualGroup.put(getCurrentGroup().getIdGroup(), "");
            }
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
        new Thread(() -> {
            textWatcher = new TextWatcher() {

                @Override
                public void afterTextChanged(Editable s) {
                }

                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                }

                @Override
                public void onTextChanged(@NonNull CharSequence s, int start, int before, int count) {
                    String temposMessage = messageActualGroup.get(getCurrentGroup().getIdGroup());
                    enumWs tagFutureMessage = adapter.getTagFutureMessage(fonctionUserPreferences.getIdUserCurrent());
                    messageActualGroup.remove(getCurrentGroup().getIdGroup());
                    if (temposMessage != null) {
                        messageActualGroup.put(getCurrentGroup().getIdGroup(), temposMessage + s.toString());
                    } else {
                        messageActualGroup.put(getCurrentGroup().getIdGroup(), s.toString());
                    }
                    if (count > 0 && tagFutureMessage == enumWs.presCallMessageWs) {
                        if (idMessagePresCall == null)
                            idMessagePresCall = fonctionIdUtil.generate(enumLength.idMedium);
                        modelMessageGroup message = new modelMessageGroup();
                        message.setIdGroup(getCurrentGroup().getIdGroup());
                        message.setIdMessage(idMessagePresCall);
                        message.setIdUser(fonctionUserPreferences.getIdUserCurrent());
                        message.setDate(new Timestamp(System.currentTimeMillis()).getTime());
                        message.setMessage(null);
                        message.setKeyMessage(fonctionUserPreferences.getCommonKey(getCurrentGroup().getIdGroup()).getPresCall());
                        webSocketHiF.sendMsgMessage(message);
                    } else if (count <= 0 && tagFutureMessage == enumWs.notificationMessageWs) {
                        // remove
                        if (idMessagePresCall == null)
                            idMessagePresCall = fonctionIdUtil.generate(enumLength.idMedium);
                        messageActualGroup.remove(getCurrentGroup().getIdGroup());
                        messageActualGroup.put(getCurrentGroup().getIdGroup(), "");
                        modelMessageGroup message = new modelMessageGroup();
                        message.setIdGroup(getCurrentGroup().getIdGroup());
                        message.setIdMessage(idMessagePresCall);
                        message.setIdUser(fonctionUserPreferences.getIdUserCurrent());
                        message.setDate(new Timestamp(System.currentTimeMillis()).getTime());
                        message.setMessage(null);
                        message.setKeyMessage(fonctionUserPreferences.getCommonKey(getCurrentGroup().getIdGroup()).getDeletePresCall());
                        webSocketHiF.sendMsgMessage(message);
                        idMessagePresCall = null;
                    }
                }
            };
            message_user.addTextChangedListener(textWatcher);
        }).start();
        adapter.setInterfaceOnLoadMoreListener(this);
        fonctionCompilCircleRule circleRule = new fonctionCompilCircleRule(fonctionUserPreferences.getIdUserCurrent(), null);
        addMedia.setOnClickListener((view) -> {
            clear = true;
            PickerResult(multipleSelect, false);
            if (circleRule.infoCircleWs(R.integer.IMAGE, false) && circleRule.getSizeRule() > 0) {
                new fonctionModificationInterface(context, null)
                        .ListenerPickerMedia(parent.findViewById(R.id.include_media_picker), null, true, true, this, R.color.color_Cyan_Light, true);
            } else {
                fonctionSnackBarService.make(context, context.getResources().getString(R.string.picker_image_no_authorise), Snackbar.LENGTH_LONG).show();
            }
        });
        if (circleRule.infoCircleWs(R.integer.IMAGE, false) && circleRule.getSizeRule() > 0) {
            new fonctionModificationInterface(context, null).camera(parent.findViewById(R.id.include_camera), addCamera, null, true, this);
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
        imageSelected[0] = "";
        sendButton.setOnClickListener(v -> {
            messageActualGroup.remove(getCurrentGroup().getIdGroup());
            messageActualGroup.put(getCurrentGroup().getIdGroup(), "");

            messageText = message_user.getText().toString();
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
                    message.setDate(new Timestamp(System.currentTimeMillis()).getTime());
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

        String UserId = fonctionUserPreferences.getIdUserCurrent();
        String MainDir = "RessourceUser";
        String SubDir = "ressources_Group_" + getCurrentGroup().getIdGroup() + "/media_message_" + idMessagePresCall;
        /**
         * The Url media content.
         */
        String urlMediaContent = MainDir + "/" + UserId + "/" + SubDir + "/";

        message_user.setEnabled(false); // on bloque les control
        sendButton.setEnabled(false);
        addMedia.setEnabled(false);
        addCamera.setEnabled(false);
        final ArrayList<modelMediaSend> list = new ArrayList<>(MapOfMedia.values());

        modelMessageGroup message = new modelMessageGroup();

        message.setIdGroup(getCurrentGroup().getIdGroup());
        message.setIdMessage(idMessagePresCall);
        message.setMediaSends(new ArrayList<>(MapOfMedia.values()));
        message.setIdUser(fonctionUserPreferences.getIdUserCurrent());
        message.setDate(new Timestamp(System.currentTimeMillis()).getTime());
        message.setMessage(null);
        message.setKeyMessage(fonctionUserPreferences.getCommonKey(getCurrentGroup().getIdGroup()).getPresCall());
        webSocketHiF.sendMsgMessage(message);
        fonctionCallHandlerSecure.runOnUiThread(() -> {

            new fonctionAttachMedia(context, message, MainDir, SubDir, list).send();

            sendMessage(getCurrentGroup().getIdGroup(), UserId, idMessagePresCall, "", true,
                    Snackbar.LENGTH_SHORT);
            idMessagePresCall = null;

            // les contrôles étaient rendus après l'attente des deux appels — une attente tenue sur
            // le fil d'affichage, qui figeait l'écran le temps du réseau. Le message est déjà parti
            // par le WebSocket : rien n'oblige l'utilisateur à patienter, un échec se dira par le
            // bandeau d'erreur
            if (adapterSendMediaContent != null) {
                clear = true;
                new fonctionModificationInterface(context, null).camera(parent, addCamera, null, true, this::CameraAction);
                new fonctionModificationInterface(context, null).ListenerPickerMedia(parent, null, true, true, this::PickerResult, R.color.color_Green, false);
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
                adapterSendMediaContent.clear();
                adapterSendMediaContent.notifyDataSetChanged();
                PickerResult(multipleSelect, true);
            }
        });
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
    public synchronized void includeMessageGroup(@NonNull modelMessageGroup messageGroup) {
        modelUserWs userGroup = getUserService(messageGroup.getIdUser());

        if (userGroup != null) {
            if (getCurrentGroup().getIdGroup().equals(messageGroup.getIdGroup())) {
                displayMessage(null, messageGroup, false);
            } else {
                if (messageGroup.getTagMessage() == enumWs.notificationMessageWs)
                    addMessageToGroup(messageGroup.getIdGroup(), false, messageGroup);
            }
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
                    messageAddOrLess.setDate(new Timestamp(System.currentTimeMillis()).getTime());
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
                    webSocketHiF.sendMsgMessage(info.getMessageGroup());
                    t8Call.run(() -> t8Client.get(context).messages().update(
                                    info.getMessageGroup().getIdGroup(), info.getMessageGroup().getIdMessage(),
                                    info.getMessageGroup().getMessage(), info.getMessageGroup().getDate()),
                            new t8Call.onResult<String>() {

                                @Override
                                public void onSuccess(String code) {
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

        TextView textViewDetail = customView.findViewById(R.id.detail_text_media_content);
        fonctionUserPreferences.ApplyThemeForView(textViewDetail, -1);
        textViewDetail.setText(mediaContentRead.getDesc());
        /**
         * The Image view media content.
         */
        ImageView imageViewMediaContent = customView.findViewById(R.id.detail_media_content_image);
        int index = mediaContentRead.getUrl().lastIndexOf("/");
        String fileName = mediaContentRead.getUrl().substring(index + 1);
        Drawable mDrawable = new BitmapDrawable(Objects.requireNonNull(context).getResources(), mediaContentRead.getBitmapSave(fileName, getCurrentGroup().getIdGroup()));
        imageViewMediaContent.setBackground(mDrawable);

        popupWindow.showAtLocation(parent, Gravity.CENTER, 0, 0);

    }

    /**
     * Cancel.
     */
    @Override
    public void cancelProtect() {
    }

    /**
     * Picker result.
     *
     * @param multipleSelect the multiple select
     * @param remove         the remove
     */
    @Override
    public void PickerResult(@Nullable ConcurrentHashMap<String, adapterPicker.selected> multipleSelect, Boolean remove) {
        new Thread(() -> {
            this.multipleSelect = multipleSelect;
            if (multipleSelect != null) {
                if (clear) {
                    multipleSelect.clear();
                    this.multipleSelect.clear();
                    clear = false;
                } else if (!multipleSelect.isEmpty()) {
                    if (remove != null && remove) {
                        for (Entry<String, modelMediaSend> entry : MapOfMedia.entrySet()) {
                            String cle = entry.getKey();
                            modelMediaSend mediaContentSend = entry.getValue();
                            if (!multipleSelect.containsKey(cle)) {
                                adapterSendMediaContent.remove(mediaContentSend);
                                MapOfMedia.remove(cle);
                            }
                        }

                        fonctionCallHandlerSecure.runOnUiThread(() -> adapterSendMediaContent.notifyDataSetChanged());
                    } else {
                        new Thread(() -> {
                            for (Entry<String, adapterPicker.selected> entry : multipleSelect.entrySet()) {
                                String cle = entry.getKey();
                                if (!MapOfMedia.containsKey(cle)) {
                                    modelMediaSend mediaContentSend = new modelMediaSend();
                                    mediaContentSend.setMediaSelectedBrut(entry.getValue().getMediaSelectedBrut());
                                    mediaContentSend.setDate(new Timestamp(System.currentTimeMillis()).getTime());
                                    mediaContentSend.setIdSend(fonctionIdUtil.generate(enumLength.idMedium));

                                    MapOfMedia.putIfAbsent(cle, mediaContentSend);
                                    adapterSendMediaContent.add(mediaContentSend);
                                }
                            }

                            fonctionCallHandlerSecure.runOnUiThread(() -> recyclerViewSendMediaContent.post(() -> adapterSendMediaContent.notifyDataSetChanged()));
                        }).start();

                    }

                    fonctionCallHandlerSecure.runOnUiThread(() -> recyclerViewSendMediaContent.setVisibility(View.VISIBLE));
                } else {
                    if (!cameraResult) {

                        fonctionCallHandlerSecure.runOnUiThread(() -> adapterSendMediaContent.clear());
                        fonctionCallHandlerSecure.runOnUiThread(() -> recyclerViewSendMediaContent.setVisibility(View.GONE));
                        MapOfMedia.clear();
                    }
                }
            } else {
                clear = false;
                if (!cameraResult) {
                    fonctionCallHandlerSecure.runOnUiThread(() -> adapterSendMediaContent.clear());
                    fonctionCallHandlerSecure.runOnUiThread(() -> recyclerViewSendMediaContent.setVisibility(View.GONE));
                    MapOfMedia.clear();
                }
            }
        }).start();
    }

    /**
     * Camera action.
     *
     * @param sendImmediately the send immediately
     * @param media           the media
     */
    @Override
    public void CameraAction(boolean sendImmediately, enumRefMedia enumRefMedia, @Nullable File media) {
        new Thread(() -> {
            if (media != null) {
                modelMediaSend mediaContentSend = new modelMediaSend();
                modelMedia mediaSelectedBrut = new modelMedia();

                mediaSelectedBrut.setPath(media.getAbsolutePath());
                mediaSelectedBrut.setName(media.getName());
                mediaSelectedBrut.setMediaType(enumRefMedia);
                mediaSelectedBrut.setExtension(media.getAbsolutePath().substring(media.getAbsolutePath().lastIndexOf(".")));
                mediaContentSend.setDate(new Timestamp(System.currentTimeMillis()).getTime());
                mediaContentSend.setIdSend(fonctionIdUtil.generate(enumLength.idMedium));

                if (mediaSelectedBrut.getMediaType() == com.projectt48.T6.enums.enumRefMedia.simpleImage) {
                    // en Mo comme les médias du sélecteur (voir readImage) et la règle du cercle
                    mediaSelectedBrut.setSize(media.length() / (1024 * 1024));
                } else if (mediaSelectedBrut.getMediaType() == com.projectt48.T6.enums.enumRefMedia.simpleVideo) {
                    MediaMetadataRetriever retriever = new MediaMetadataRetriever();
                    retriever.setDataSource(Objects.requireNonNull(context), Uri.fromFile(media));
                    String time = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION);
                    // en minutes comme les médias du sélecteur (voir readVideo)
                    long timeInMinute = Long.parseLong(time) / 60000;
                    try {
                        retriever.release();
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                    mediaSelectedBrut.setSize(timeInMinute);
                }
                mediaContentSend.setMediaSelectedBrut(mediaSelectedBrut);

                fonctionCompilCircleRule circleRule = new fonctionCompilCircleRule(fonctionUserPreferences.getIdUserCurrent(), null);

                if ((mediaContentSend.getMediaSelectedBrut().getMediaType() == com.projectt48.T6.enums.enumRefMedia.simpleImage
                        && circleRule.infoCircleWs(R.integer.IMAGE, false))
                        || (mediaContentSend.getMediaSelectedBrut().getMediaType() == com.projectt48.T6.enums.enumRefMedia.simpleVideo
                        && circleRule.infoCircleWs(R.integer.VIDEO, false))) {
                    boolean compress = fonctionUserPreferences.getCompressImage();
                    new Thread(() -> {
                        // image : Mo contre une règle en Mo ; vidéo : minutes contre une règle en millisecondes, ramenée en minutes
                        if ((mediaContentSend.getMediaSelectedBrut().getSize() <= circleRule.getSizeRule() && mediaContentSend.getMediaSelectedBrut().getMediaType() == com.projectt48.T6.enums.enumRefMedia.simpleImage)
                                || (mediaContentSend.getMediaSelectedBrut().getSize() <= circleRule.getVideoDurationRuleMinutes() && mediaContentSend.getMediaSelectedBrut().getMediaType() == com.projectt48.T6.enums.enumRefMedia.simpleVideo) || (mediaContentSend.getMediaSelectedBrut().getMediaType() == com.projectt48.T6.enums.enumRefMedia.simpleImage && compress)) {
                            if (sendImmediately) {
                            } else {
                                cameraResult = true;
                                fonctionCallHandlerSecure.runOnUiThread(() -> recyclerViewSendMediaContent.setVisibility(View.VISIBLE));
                                mediaContentSend.setPosition(adapterSendMediaContent.getItemCount());
                                adapterSendMediaContent.add(mediaContentSend);
                                fonctionCallHandlerSecure.runOnUiThread(() -> recyclerViewSendMediaContent.post(() -> adapterSendMediaContent.notifyDataSetChanged()));
                            }
                        } else {
                            fonctionCallHandlerSecure.runOnUiThread(() -> fonctionSnackBarService.make(context, context.getResources().getString(R.string.picker_max_size_error_start), Snackbar.LENGTH_LONG).show());
                        }
                    }).start();
                } else {
                    fonctionCallHandlerSecure.runOnUiThread(() -> fonctionSnackBarService.make(context, context.getResources().getString(R.string.picker_Camera_media_no_authorise), Snackbar.LENGTH_SHORT).show());
                }
            }
        }).start();
    }

    /**
     * On load more.
     */
    @Override
    public void onLoadMore() {
        if (adapter.isReloading() != null && adapter.isReloading()) {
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
        if (adapter != null && adapter.isReloading() != null && adapter.isReloading()) {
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
                adapter.removeReload();
                if (fonctionProtectedUser.isMyServiceRunning(serviceGroup.class, context)) {
                    if (interfaceMessageGroup != null) {
                        interfaceMessageGroup.disconnectFromAllGroup();
                    }
                    context.stopService(new Intent(context, serviceGroup.class));
                }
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
        final long date = new Timestamp(System.currentTimeMillis()).getTime();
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
