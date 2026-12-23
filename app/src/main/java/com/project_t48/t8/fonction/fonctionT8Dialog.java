package com.project_t48.t8.fonction;


import com.project_t48.t8.client.AppAccount;
import com.project_t48.t8.design.PillTabs;
import com.project_t48.t8.design.WaveWindow;
import com.projectt48.T7.account.PointCosts;
import static com.projectt48.T6.enums.enumRefReport.user;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Dialog;
import android.app.Notification;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.graphics.drawable.Drawable;
import android.net.Uri;
import android.os.CountDownTimer;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.common.MediaItem;
import androidx.media3.ui.PlayerView;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.activity.activityFirst;
import com.project_t48.t8.adapter.adapterListError;
import com.project_t48.t8.adapter.publicinfo.PublicInfoAdapter;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.projectt48.T6.enums.enumLength;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.enums.enumRefReport;
import com.projectt48.T7.api.reports;
import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;
import com.project_t48.t8.model.modelPublicInfo;
import com.project_t48.t8.model.modelReportedWsRequest;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelUserWs;
import com.project_t48.t8.webSocket.webSocketHiF;

import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.util.ArrayList;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * The type Fonction t 8 dialog.
 */
public class fonctionT8Dialog extends AppCompatActivity {

    /**
     * The Context.
     */
    private final Context context;
    /**
     * The chat session of the process: the public sheets read profiles, exclusions and avatars from it. The dialog is
     * created on demand, anywhere in the application; this is where the session is given to it.
     */
    private final ChatSession session;

    /** The session of the pane the dialog opens from (an instance's, HiF DISCUSSION.md phase 3), the process's otherwise. */
    @NonNull
    private static ChatSession sessionFor(@Nullable Context context) {
        final ChatSession pane = com.project_t48.t8.chat.ServerContext.sessionOf(context);
        return pane != null ? pane : T8Context.session();
    }
    /**
     * The Alert dialog.
     */
    private AlertDialog alertDialog;
    /**
     * The Image logo popup.
     */
    private ImageView imageLogo_popup;
    /**
     * The View.
     */
    private View view;
    /**
     * The Button yes.
     */
    private Button button_yes, /**
     * The Button no.
     */
    button_no;
    /**
     * The Message.
     */
    private TextView message, /**
     * The Label camera.
     */
    label_camera, /**
     * The Label external storage.
     */
    label_external_storage;
    /**
     * The Layout content popup.
     */
    private ConstraintLayout layoutContentPopup;
    /**
     * The Listener action button chat.
     */
    private ListenerActionButtonChat listenerActionButtonChat;

    /**
     * Instantiates a new Fonction t 8 dialog.
     *
     * @param context the context
     */
    public fonctionT8Dialog(Context context) {
        this.context = context;
        this.session = sessionFor(context);
    }

    /**
     * Instantiates a new Fonction t8 dialog.
     *
     * @param context                  the context
     * @param listenerActionButtonChat the listener action button chat
     */
    public fonctionT8Dialog(Context context, ListenerActionButtonChat listenerActionButtonChat) {
        this.context = context;
        this.session = sessionFor(context);
        this.listenerActionButtonChat = listenerActionButtonChat;
    }

    /**
     * A v2 window (part 1 of HiF INTERFACE-V2-PARTIES.md, {@link WaveWindow}). It replaced the frame popup_type, whose
     * content could grow past the screen and push its button out of view (rule §6), and whose icon, cards and shadows
     * came from the v1 look.
     *
     * @param modal true for a window that closes only through its actions
     */
    @NonNull
    private WaveWindow wave(@NonNull CharSequence title, boolean modal) {
        return WaveWindow.create(context).title(title).cancelable(!modal);
    }

    /** The action that closes the window, or quits T8 when {@code terminate} (a window T8 cannot go on after). */
    private static void closeAction(@NonNull WaveWindow window, boolean terminate) {
        window.action(R.string.button_exit, WaveWindow.Kind.NEUTRAL, dialog -> {
            if (terminate) {
                System.exit(0);
            } else {
                dialog.cancel();
            }
        });
    }

    /**
     * Dialog timer count.
     *
     * @param timeSecond  the time second
     * @param titre_value the titre value
     * @param textInfo    the text info
     * @param modal       the modal
     * @param action      the action
     */
    public void dialogTimerCount(int timeSecond, String titre_value, String textInfo, boolean modal, @Nullable Runnable action) {
        final int[] timeCount = {0};
        final WaveWindow window = wave(titre_value, modal);
        final View timer = window.content(R.layout.content_block_timer);
        final TextView infoTimer = timer.findViewById(R.id.infoTimerDialog);
        infoTimer.setText(textInfo);

        final fonctionCustomProgressBar customProgressBar = timer.findViewById(R.id.barTimerDialog);
        customProgressBar.setProgress(0);
        customProgressBar.setTextDisplay(context.getString(R.string.timer_remaining_start, timeSecond));

        final AlertDialog dialog = window.build();
        alertDialog = dialog;
        new CountDownTimer(timeSecond * 1000L, 1000) {
            public void onTick(long millisUntilFinished) {
                timeCount[0]++;
                customProgressBar.setTextDisplay(context.getString(R.string.timer_remaining, timeSecond - timeCount[0]));
                customProgressBar.setProgress((timeCount[0] * 100) / timeSecond);
            }

            public void onFinish() {
                customProgressBar.setTextDisplay(context.getString(R.string.timer_remaining, 0));
                customProgressBar.setProgress(100);
                dialog.dismiss();
                if (action != null) action.run();
            }
        }.start();
        dialog.show();
    }

    /**
     * Sets the dialog's window type: « overlay » only when the context has no activity (service, application). From
     * an activity the dialog follows that activity; the type imposed in all circumstances required the overlay
     * permission, and the dialog popped up on top of other applications if the user had left in the meantime (a photo
     * preview over the home screen).
     */
    private void applyWindowType(@NonNull AlertDialog dialog) {
        // one rule for every dialog of T8 (defect D20 of the tests of 2026-11-25)
        WindowDialogs.applyWindowType(dialog, context);
    }

    /** The side of the avatar on the wave of the public sheet. */
    private static final int PORTRAIT_DP = 56;
    /** The share of the screen's height the pages of the public sheet take. */
    private static final float PAGES_SHARE = 0.5f;

    /**
     * The public sheet of an account, and of its group and its message when given (part 4 of the v2 interface).
     *
     * @param viewParent where it was opened from; no longer read (the sheet is a window of its own)
     * @param userWs     the visitor
     * @param userGroup  the account shown
     * @param group      its group, or {@code null}
     * @param message    its message, or {@code null}
     */
    public void dialogInfoPublic(
            @NotNull View viewParent,
            @NotNull modelUserWs userWs,
            @NotNull modelUserWs userGroup,
            @Nullable modelGroup group,
            @Nullable modelMessageGroup message,
            @Nullable ListenerActionButtonChat listenerActionButtonChat
    ) {
        // v2 (HiF INTERFACE-V2-PARTIES.md, part 4; owner, 2026-11-30: « Grande fenêtre à vague »): the name in the pill
        // of the wave, the avatar on its edge, the pages as pills, each page in glass. A window of its own, from a screen
        // or from the bubble (an overlay there), instead of a PopupWindow under the anchor: viewParent is no longer read.
        final WaveWindow window = WaveWindow.create(context).title(userGroup.getName() == null ? "" : userGroup.getName());
        final ImageView userImage = new ImageView(window.inflater().getContext());
        userImage.setScaleType(ImageView.ScaleType.CENTER_CROP);
        userImage.setContentDescription(context.getString(R.string.profile_photo));
        window.portrait(userImage, fonctionModificationInterface.convertDpToPx(context, PORTRAIT_DP));
        UserAvatarLoader.load(session.avatars(), userImage, userGroup, 100);

        final View sheet = window.content(R.layout.content_public_sheet);
        final ViewPager2 vpPager = sheet.findViewById(R.id.view_pager_resume_public);
        // the pages are as tall as half the screen: the window keeps its wave and its action in view, a long page
        // scrolls inside itself
        final ViewGroup.LayoutParams pagerParams = vpPager.getLayoutParams();
        pagerParams.height = Math.round(context.getResources().getDisplayMetrics().heightPixels * PAGES_SHARE);
        vpPager.setLayoutParams(pagerParams);

        final ArrayList<modelPublicInfo> infos = new ArrayList<>();
        final ArrayList<String> names = new ArrayList<>();
        infos.add(new modelPublicInfo(userWs, userGroup, null, null, modelPublicInfo.User));
        names.add(context.getString(R.string.public_info_tab_user));
        if (group != null) {
            infos.add(new modelPublicInfo(userWs, userGroup, message, group, modelPublicInfo.Group));
            names.add(context.getString(R.string.public_info_tab_group));
            infos.add(new modelPublicInfo(userWs, userGroup, message, group, modelPublicInfo.UserGroup));
            names.add(context.getString(R.string.public_info_tab_members));
        }
        if (message != null) {
            infos.add(new modelPublicInfo(userWs, userGroup, message, group, modelPublicInfo.Message));
            names.add(context.getString(R.string.public_info_tab_message));
        }

        vpPager.setAdapter(new PublicInfoAdapter(infos, listenerActionButtonChat, session));
        // every page as wide as the pager, even when the window was laid out narrower first (owner, 2026-12-01)
        com.project_t48.t8.design.FullPages.keep(vpPager, "fiche publique");
        final TabLayout tabLayout = sheet.findViewById(R.id.tabLayout);
        PillTabs.dress(tabLayout);
        new TabLayoutMediator(tabLayout, vpPager, (tab, position) -> tab.setText(names.get(position))).attach();

        // « Écrire » (owner, 2026-12-08): a conversation with this person, on the main server when it offers them
        if (com.project_t48.t8.chat.ChatServers.of(context).address().isEmpty()
                && com.project_t48.t8.conversation.Conversations.offered(context, userGroup.getIdUser())) {
            final String other = userGroup.getIdUser();
            window.action(R.string.conversation_write, WaveWindow.Kind.MAIN, dialog -> {
                dialog.dismiss();
                com.project_t48.t8.conversation.Conversations.open(context, other);
            });
        }
        // « Suivre, inviter… » (HiF SUIVIS-ESPACES.md, owner 2026-12-12): follow this person, invite them to follow,
        // into a group, or see their space; on the main server
        if (com.project_t48.t8.people.People.offered(context, userGroup.getIdUser())) {
            final String other = userGroup.getIdUser();
            window.action(R.string.people_sheet_action, WaveWindow.Kind.NEUTRAL, dialog -> {
                dialog.dismiss();
                com.project_t48.t8.people.People.actions(context, other);
            });
        }
        window.action(R.string.close, WaveWindow.Kind.NEUTRAL, null);
        window.show("fiche publique");
    }

    /**
     * Reports an account, a group or a message (UI v2 part 9; owner, 2026-12-01: « Fenêtre à vague, Signaler en
     * rouge »): a wave window naming what is reported and its author in a card, the warning and the cost in a
     * micro-card,
     * « Signaler » in the error colour and « Annuler ». A report that cannot be made (the author's circle is above the
     * reporter's) shows its reason alone, with no button to send it. The server's refusals are said in the micro-card.
     */
    public void actionReport(@NonNull modelPublicInfo info) {
        // a member does not report the content of an author whose circle is above theirs (law levels compared)
        final int lawUserRequest = new fonctionCompilCircleRule(session, info.getUserWs().getIdUser()).getLawnLevel();
        final int lawUserReport = new fonctionCompilCircleRule(session, info.getUserInfo().getIdUser()).getLawnLevel();
        final boolean circleAccept = lawUserReport <= lawUserRequest;

        final WaveWindow window = WaveWindow.create(context);
        final View content = window.content(R.layout.content_report);
        final TextView infoReport = content.findViewById(R.id.report_info);
        final TextView warningReport = content.findViewById(R.id.report_warning);
        // what is reported in a glass card, the warning and the cost in a micro-card
        final com.project_t48.t8.design.Look look = com.project_t48.t8.design.Look.of(content.getContext());
        infoReport.setBackground(look.card(false));
        warningReport.setBackground(look.micro(false));

        // the page says what it reports: the message's page carries the group too, and tested first the group won,
        // the « report the message » button reported the group
        final String idReport;
        final enumRefReport nameOfModule;
        final boolean reportsGroup = info.getType() == modelPublicInfo.Group && info.getGroup() != null;
        final boolean reportsMessage = info.getType() == modelPublicInfo.Message && info.getMessageGroup() != null;
        if (reportsGroup) {
            nameOfModule = enumRefReport.group;
            idReport = info.getGroup().getIdGroup();
            window.title(R.string.report_dialog_title_group);
            infoReport.setText(context.getString(
                    circleAccept ? R.string.report_dialog_confirm_group : R.string.report_dialog_refused_group,
                    info.getGroup().getName(), info.getGroup().getIdGroup(),
                    info.getUserInfo().getName(), info.getUserInfo().getIdUser()));
        } else if (reportsMessage) {
            nameOfModule = enumRefReport.media;
            idReport = info.getMessageGroup().getIdMessage();
            window.title(R.string.report_dialog_title_message);
            infoReport.setText(context.getString(
                    circleAccept ? R.string.report_dialog_confirm_message : R.string.report_dialog_refused_message,
                    info.getMessageGroup().getIdMessage(),
                    info.getUserInfo().getName(), info.getUserInfo().getIdUser()));
        } else {
            nameOfModule = user;
            idReport = "";
            window.title(R.string.report_dialog_title_user);
            infoReport.setText(context.getString(
                    circleAccept ? R.string.report_dialog_confirm_user : R.string.report_dialog_refused_user,
                    info.getUserInfo().getName(), info.getUserInfo().getIdUser()));
        }

        if (!circleAccept) {
            // impossible: the reason alone, nothing to send
            warningReport.setVisibility(View.GONE);
            window.action(R.string.close, WaveWindow.Kind.NEUTRAL, null);
            alertDialog = window.show("signaler : impossible");
            return;
        }

        // a report is a purchase (HiF APRES-TESTS.md §10): its cost for this account, when HiF gave it
        final double reportCost = PointCosts.of(AppAccount.state().rights(), PointCosts.report(nameOfModule));
        warningReport.setText(reportCost >= 0
                ? context.getString(R.string.report_dialog_warning_cost, PointsText.number(context.getResources(), reportCost))
                : context.getString(R.string.report_dialog_warning));

        final Button[] send = new Button[1];
        send[0] = window.action(R.string.report_dialog_send, WaveWindow.Kind.DESTRUCTIVE, dialog -> {
            // a second touch during the call would send the report twice
            send[0].setEnabled(false);
            final long currentTime = System.currentTimeMillis();
            // reported on the server of the content (an instance's pane: HiF DISCUSSION.md phase 3)
            final com.project_t48.t8.chat.ChatServer reportServer = com.project_t48.t8.chat.ChatServers.of(context);
            reportServer.call(client -> client.reports().report(idReport,
                            info.getUserInfo().getIdUser(), info.getUserWs().getIdUser(),
                            nameOfModule, currentTime),
                    new t8Call.onResult<String>() {
                        @Override
                        public void onSuccess(String reportRequest) {
                            // the window only closes on a report sent: a refusal is read in it first
                            if ("reportExist".equals(reportRequest)) {
                                refused(warningReport, content, R.string.report_dialog_already_content, true);
                            } else if ("circle13".equals(reportRequest)) {
                                // nobody reports in the 13th circle, nor across it (HiF UNDERGROUND.md §6.3)
                                refused(warningReport, content, R.string.circle13_refused, false);
                            } else if (reports.INTERRUPTED.equals(reportRequest)) {
                                // the account is in a tier: no report about it until the tier ends
                                refused(warningReport, content, R.string.report_dialog_interrupted, true);
                            } else if ("points".equals(reportRequest)) {
                                refused(warningReport, content, R.string.report_dialog_refused_points, true);
                            } else if ("userDate".equals(reportRequest)) {
                                refused(warningReport, content, R.string.report_dialog_already_user, true);
                            } else {
                                // the report is made: the main stream tells the members at once
                                modelReportedWsRequest reported = new modelReportedWsRequest();
                                reported.setDate(currentTime);
                                reported.setIdExtra(idReport);
                                reported.setIdUserExecuteRequest(info.getUserWs().getIdUser());
                                reported.setIdUserReported(info.getUserInfo().getIdUser());
                                reported.setKeyContentReport(nameOfModule);
                                // an instance's members read it there
                                if (reportServer.address().isEmpty()) webSocketHiF.sendMsgReport(reported);
                                dialog.dismiss();
                            }
                        }

                        @Override
                        public void onFailure(@Nullable String reason) {
                            // a network failure says so, and the report can be tried again
                            refused(warningReport, content, R.string.error_text_url_server, false);
                            send[0].setEnabled(true);
                        }
                    });
        });
        window.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
        alertDialog = window.show("signaler");
    }

    /** Says in the micro-card why the report did not leave; the whole window shakes when {@code shake}. */
    private void refused(@NonNull TextView warning, @NonNull View content, int reason, boolean shake) {
        warning.setText(reason);
        warning.setTextColor(ContextCompat.getColor(warning.getContext(), R.color.v2_error));
        warning.startAnimation(Motion.load(context, R.anim.vibration_text));
        if (shake) content.startAnimation(Motion.load(context, R.anim.vibration_ecran));
    }

    /**
     * Action photo camera alert dialog.
     *
     * @param imageEncode the image encode
     * @param camera      the camera
     * @return the alert dialog
     */
    public AlertDialog actionPhotoCamera(@NonNull byte[] imageEncode, @Nullable Bitmap preview,
                                         @NonNull ActionCamera camera) {
        // UI v2 part 5 (owner, 2026-12-01: « Fenêtre à vague »): the photo, then « Envoyer maintenant », « Joindre au
        // prochain envoi » and « Supprimer la prise de vue »; it only closes through its actions, as before
        final WaveWindow window = WaveWindow.create(context).title(R.string.camera_photo_title).cancelable(false);
        final View content = window.content(R.layout.content_block_display_photo_camera_release);
        final ImageView image = content.findViewById(R.id.image_display_photo_release);
        framed(image);
        // the preview is decoded off the display thread, at the screen's size and set upright (see
        // fonctionUser.previewOf)
        if (preview != null) image.setImageBitmap(preview);
        // in the application's private folder, not in the public gallery (see getCaptureDirectory)
        final File file = new File(fonctionUserPreferences.getCaptureDirectory(), fonctionIdUtil.generate(enumLength.idShort) + ".jpg");
        window.action(R.string.camera_send_now, WaveWindow.Kind.MAIN, dialog -> {
            // a failed recording is not sent: the path sent would designate a missing file
            if (!fonctionProtectedUser.save(file, imageEncode)) {
                fonctionSnackBarService.make(context, context.getString(R.string.camera_photo_save_failed), Snackbar.LENGTH_SHORT).show();
                return;
            }
            dialog.dismiss();
            camera.CameraAction(true, enumRefMedia.simpleImage, file);
        });
        window.action(R.string.camera_attach, WaveWindow.Kind.NEUTRAL, dialog -> {
            if (!fonctionProtectedUser.save(file, imageEncode)) {
                fonctionSnackBarService.make(context, context.getString(R.string.camera_photo_save_failed), Snackbar.LENGTH_SHORT).show();
                return;
            }
            dialog.dismiss();
            camera.CameraAction(false, enumRefMedia.simpleImage, file);
        });
        window.action(R.string.camera_discard, WaveWindow.Kind.DESTRUCTIVE, dialog -> dialog.cancel());
        return window.build();
    }

    /**
     * Action video camera alert dialog.
     *
     * @param mediaFile the media file
     * @param camera    the camera
     * @return the alert dialog
     */
    public AlertDialog actionVideoCamera(@NonNull File mediaFile, @NonNull ActionCamera camera) {
        // UI v2 part 5 (owner, 2026-12-01: « Fenêtre à vague »): the video, then the same three actions as the photo
        final WaveWindow window = WaveWindow.create(context).title(R.string.camera_video_title).cancelable(false);
        final View content = window.content(R.layout.content_block_display_video_camera_release);
        final PlayerView playerView = content.findViewById(R.id.image_display_video_release);
        framed(playerView);
        final ExoPlayer player = new ExoPlayer.Builder(context).build();
        playerView.setPlayer(player);
        // a file path is not a URI to parse
        player.addMediaItem(MediaItem.fromUri(Uri.fromFile(mediaFile)));
        player.setPlayWhenReady(false);
        player.seekTo(0, 0);
        player.prepare();
        window.action(R.string.camera_send_now, WaveWindow.Kind.MAIN, dialog -> {
            dialog.dismiss();
            camera.CameraAction(true, enumRefMedia.simpleVideo, mediaFile);
        });
        window.action(R.string.camera_attach, WaveWindow.Kind.NEUTRAL, dialog -> {
            dialog.dismiss();
            camera.CameraAction(false, enumRefMedia.simpleVideo, mediaFile);
        });
        window.action(R.string.camera_discard, WaveWindow.Kind.DESTRUCTIVE, dialog -> {
            mediaFile.delete();
            dialog.cancel();
        });
        final AlertDialog dialog = window.build();
        // the player was never released: hardware decoder and memory retained after each preview
        dialog.setOnDismissListener(d -> player.release());
        return dialog;
    }

    /** A media of a preview, rounded as the cards on the neutral ground of a media (part 5). */
    static void framed(@NonNull View media) {
        media.setBackground(com.project_t48.t8.design.Look.of(media.getContext()).frame(
                media.getResources().getDimension(R.dimen.v2_radius_card), false));
        media.setClipToOutline(true);
    }

/**
 * More media action.
 *
 * @param root                the root
 * @param parent              the parent
 * @param displayNoImageMedia the display no image media
 * @param pickerResult        the picker result
 * @param actionCamera        the action camera
 */

    /**
     * Popup info alert dialog.
     *
     * @param titre_value   the titre value
     * @param message_value the message value
     * @param finish        the finish
     * @return the alert dialog
     */
    public AlertDialog popupInfo(int titre_value, int message_value, final boolean finish) {
        return popupInfo(context.getText(titre_value), context.getText(message_value), finish);
    }

    /**
     * Popup info alert dialog.
     *
     * @param titre_value   the titre value
     * @param message_value the message value
     * @param finish        the finish
     * @return the alert dialog
     */
    public AlertDialog popupInfo(CharSequence titre_value, CharSequence message_value, final boolean finish) {
        final WaveWindow window = wave(titre_value, true);
        message = window.content(R.layout.content_block_text).findViewById(R.id.message_popup);
        message.setText(message_value);
        closeAction(window, finish);
        alertDialog = window.build();
        return alertDialog;
    }

    /**
     * Asks for confirmation, then makes the user leave the group.
     *
     * @param group   the group to leave
     * @param onLeft  called when the server has accepted the departure; the list removes the group's row there (by
     *         its identifier: the position it had at the click may have changed while waiting for the answer)
     * @param onError called with the text to tell when the departure fails
     */
    public void PopupGroupFirstAction(@NonNull modelGroup group,
                                      @Nullable Runnable onLeft,
                                      @Nullable Consumer<String> onError) {

        final WaveWindow window = wave(context.getText(R.string.quite_groupe_title), true);
        message = window.content(R.layout.content_block_back).findViewById(R.id.text_explication);
        message.setText(context.getString(R.string.group_leave_message, com.project_t48.t8.conversation.Conversations.titleOf(context, group)));
        // The body of this button was commented out: the user confirmed that they wanted to leave the group, and
        // nothing happened. Leaving exists in T7, it is the same entry point the code set aside was aiming at.
        button_yes = window.action(R.string.yes, WaveWindow.Kind.DESTRUCTIVE, shown -> {
            button_yes.setVisibility(View.GONE);

            // left on the server of the group, with the account's id there (HiF DISCUSSION.md phase 3)
            final com.project_t48.t8.chat.ChatServer leaveServer = com.project_t48.t8.chat.ChatServers.of(context);
            leaveServer.call(client -> client.groups().leave(group.getIdGroup(),
                            leaveServer.idUser(),
                            System.currentTimeMillis()),
                    new t8Call.onResult<String>() {

                        @Override
                        public void onSuccess(String code) {
                            // a favourite's group: its rows in the tabs go too, wherever it was left from
                            if (!leaveServer.address().isEmpty()) {
                                com.project_t48.t8.instances.FavouriteGroups.left(leaveServer.address(), group.getIdGroup());
                            } else {
                                // defect D17: everything the group held here goes, not only its row; HiF tells the
                                // account's other devices
                                final String left = group.getIdGroup();
                                UiExecutors.io().execute(() -> com.project_t48.t8.webSocket.webSocketHiF.groupLeft(left));
                            }
                            if (onLeft != null) onLeft.run();
                            shown.cancel();
                        }

                        @Override
                        public void onFailure(@Nullable String raison) {
                            if (onError != null) {
                                // defect D18: the creator of a private group deletes it, he does not leave it
                                onError.accept(context.getString("creator".equals(raison)
                                        ? R.string.group_leave_creator : R.string.error_text_url_server));
                            }
                            shown.cancel();
                        }
                    });
        });
        button_no = window.action(R.string.no, WaveWindow.Kind.NEUTRAL, null);
        alertDialog = window.build();
        alertDialog.show();
    }

    /**
     * Asks for confirmation, then deletes a group the account created (defect D18 of the tests of 2026-11-25, owner's
     * choice: the creator of a private group deletes it, he does not leave it). HiF deletes it with its messages and
     * files and tells its members; the group goes from this device at once.
     *
     * @param onDeleted called on the main thread once HiF deleted it; the list removes the group's row there
     * @param onError   called with the text to show when the deletion fails
     */
    public void PopupGroupDelete(@NonNull modelGroup group, @Nullable Runnable onDeleted,
                                 @Nullable Consumer<String> onError) {
        final WaveWindow window = wave(context.getText(R.string.group_delete_title), true);
        message = window.content(R.layout.content_block_back).findViewById(R.id.text_explication);
        message.setText(context.getString(R.string.group_delete_message, com.project_t48.t8.conversation.Conversations.titleOf(context, group)));
        button_yes = window.action(R.string.yes, WaveWindow.Kind.DESTRUCTIVE, shown -> {
            button_yes.setVisibility(View.GONE);
            final com.project_t48.t8.chat.ChatServer deleteServer = com.project_t48.t8.chat.ChatServers.of(context);
            deleteServer.call(client -> client.groups().delete(group.getIdGroup()),
                    new t8Call.onResult<com.projectt48.T6.enums.enumRefReturnDelete>() {

                        @Override
                        public void onSuccess(com.projectt48.T6.enums.enumRefReturnDelete code) {
                            if (code != com.projectt48.T6.enums.enumRefReturnDelete.ok) {
                                if (onError != null) onError.accept(context.getString(R.string.group_delete_not_found));
                                shown.cancel();
                                return;
                            }
                            if (!deleteServer.address().isEmpty()) {
                                com.project_t48.t8.instances.FavouriteGroups.left(deleteServer.address(), group.getIdGroup());
                            } else {
                                final String deleted = group.getIdGroup();
                                UiExecutors.io().execute(() ->
                                        com.project_t48.t8.webSocket.webSocketHiF.groupDeletedHere(deleted));
                            }
                            if (onDeleted != null) onDeleted.run();
                            shown.cancel();
                        }

                        @Override
                        public void onFailure(@Nullable String raison) {
                            if (onError != null) onError.accept(context.getString(R.string.error_text_url_server));
                            shown.cancel();
                        }
                    });
        });
        button_no = window.action(R.string.no, WaveWindow.Kind.NEUTRAL, null);
        alertDialog = window.build();
        alertDialog.show();
    }

    /**
     * Popup quitte action alert dialog.
     *
     * @param activity      the activity
     * @param titre_value   the titre value
     * @param message_value the message value
     * @param backListener  the back listener
     * @return the alert dialog
     */
    public AlertDialog Popup_QuitteAction(@NonNull Activity activity, int titre_value, int message_value,
                                          @Nullable BackListener backListener) {
        return Popup_QuitteAction(activity, titre_value, message_value, R.string.back_yes_button,
                R.string.back_no_button, backListener);
    }

    /**
     * Like {@link #Popup_QuitteAction(Activity, int, int, BackListener)}, with the labels of both buttons.
     */
    public AlertDialog Popup_QuitteAction(@NonNull Activity activity, int titre_value, int message_value,
                                          int yes_value, int no_value, @Nullable BackListener backListener) {
        return Popup_QuitteAction(activity, titre_value, context.getResources().getText(message_value), yes_value,
                no_value, backListener);
    }

    /**
     * Like {@link #Popup_QuitteAction(Activity, int, int, int, int, BackListener)}, with a message composed by the
     * caller (one that carries a server's address, for instance).
     */
    public AlertDialog Popup_QuitteAction(@NonNull Activity activity, int titre_value, @NonNull CharSequence message_value,
                                          int yes_value, int no_value, @Nullable BackListener backListener) {

        final WaveWindow window = wave(context.getText(titre_value), false);
        message = window.content(R.layout.content_block_back).findViewById(R.id.text_explication);
        message.setText(message_value);
        button_yes = window.action(yes_value, WaveWindow.Kind.DESTRUCTIVE, shown -> {
            if (backListener != null) {
                backListener.BackOnAction();
                shown.cancel();
            } else {
                activity.finish();
                activity.finishAffinity();
                activity.finishAndRemoveTask();
                System.exit(0);
            }
        });
        button_no = window.action(no_value, WaveWindow.Kind.NEUTRAL, null);
        alertDialog = window.build();
        return alertDialog;
    }

    /**
     * The error of the startup sequence: the steps that failed, then what the user can do.
     *
     * <p>Defect D6 (tests of 2026-11-24): the only button read « Contacter l'équipe » but closed the screen and
     * started the sequence again, a « Réessayer » under another name; without a screen it even called
     * {@code System.exit(0)} before the relaunch, which then never came. Nothing led to the master server either. The
     * three actions now say what they do: try again, change the master server (an account signed in is signed out
     * first, as in the settings: a session belongs to its server), report a problem (the real contact of the team). The
     * title stays « Error » (owner).
     *
     * @param activity the screen that holds the window; without one, only « Réessayer » is offered
     * @param map      the failed steps (key of the step, text of the failure)
     * @param actions  false shows the steps alone, without any button
     */
    public AlertDialog PopupErrorInternet(@Nullable Activity activity, @NonNull ConcurrentHashMap<String, String> map,
                                          boolean actions) {
        final WaveWindow window = wave(context.getText(R.string.error_title), true).tone(WaveWindow.Tone.ERROR);
        final RecyclerView messagelist = window.content(R.layout.content_block_list_error).findViewById(R.id.text_reload);
        adapterListError listError = new adapterListError(activity);
        listError.addAll(map);
        messagelist.setAdapter(listError);
        messagelist.setLayoutManager(new LinearLayoutManager(activity));
        Log.w("PopupErrorInternet", "démarrage en échec : " + map.keySet());
        if (actions) {
            window.action(R.string.startup_error_retry, WaveWindow.Kind.MAIN, shown -> {
                shown.cancel();
                relaunchStartup(activity);
            });
        }
        if (actions && activity != null) {
            window.action(R.string.startup_error_change_server, WaveWindow.Kind.NEUTRAL, shown -> changeMasterServer(activity));
            // the window stays: back from the report, the user still has the choice
            window.action(R.string.startup_error_report, WaveWindow.Kind.NEUTRAL, shown -> activity.startActivity(
                    com.project_t48.t8.report.activityBugReport.intent(activity, null)));
        }
        closeAction(window, true);
        alertDialog = window.build();
        return alertDialog;
    }

    /** The startup sequence again, from the first screen. */
    private void relaunchStartup(@Nullable Activity activity) {
        // a start that failed is forgotten: the first screen runs a new one instead of drawing this error again
        fonctionFirstActivityCallNetwork.FLOW.reset();
        final Intent intent = new Intent(context, activityFirst.class);
        if (activity == null) {
            // shown by the bubble: it folds first, or the first screen opens underneath it (G9)
            com.project_t48.t8.bubble.BubbleLaunch.open(context, intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    "démarrage");
            return;
        }
        activity.startActivity(intent);
        activity.finish();
    }

    /**
     * The master server screen. An account signed in is signed out first, after a confirmation: its session belongs to
     * the server it leaves (the same rule and the same texts as the server choice of the settings).
     */
    private void changeMasterServer(@NonNull Activity activity) {
        if (fonctionUserPreferences.getIdUserCurrent().isEmpty()) {
            alertDialog.cancel();
            openMasterServer(activity);
            return;
        }
        fonctionModificationInterface.DisplayDialog(activity, new fonctionT8Dialog(activity).Popup_QuitteAction(activity,
                R.string.setting_server_switch_title, activity.getText(R.string.setting_server_switch_message),
                R.string.setting_server_switch_yes, R.string.setting_server_switch_no, () -> {
                    alertDialog.cancel();
                    com.project_t48.t8.client.sessionLogout.run(activity);
                    activity.stopService(new Intent(activity, com.project_t48.t8.service.serviceGroup.class));
                    activity.stopService(new Intent(activity, com.project_t48.t8.service.serviceStartWebSocket.class));
                    openMasterServer(activity);
                }));
    }

    private static void openMasterServer(@NonNull Activity activity) {
        activity.startActivity(new Intent(activity, com.project_t48.t8.activity.activityMasterServer.class));
        activity.finish();
    }

    /**
     * The interface Action camera.
     */
    public interface ActionCamera {
        /**
         * Camera action.
         *
         * @param sendImmediately the send immediately
         * @param type            the type
         * @param media           the media
         */
        void CameraAction(boolean sendImmediately, enumRefMedia type, File media);
    }

    /**
     * The interface Listener action button chat.
     */
    public interface ListenerActionButtonChat {
        /**
         * On action message.
         *
         * @param action the action
         */
        void onActionMessage(modelPublicInfo info, enumWs action);
    }

    /**
     * The interface Back listener.
     */
    public interface BackListener {
        /**
         * Back on action.
         */
        void BackOnAction();
    }
}

