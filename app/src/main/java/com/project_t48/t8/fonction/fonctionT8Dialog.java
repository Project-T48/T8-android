package com.project_t48.t8.fonction;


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
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Point;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.CountDownTimer;
import android.util.Log;
import android.util.TypedValue;
import android.view.Display;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.common.MediaItem;
import androidx.media3.ui.PlayerView;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.activity.activityFirst;
import com.project_t48.t8.adapter.adapterListError;
import com.project_t48.t8.adapter.adapterPickerColor;
import com.project_t48.t8.adapter.publicinfo.PublicInfoAdapter;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.projectt48.T6.enums.enumLength;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.enums.enumRefReport;
import com.projectt48.T6.enums.enumWs;
import com.project_t48.t8.interfaces.interfacePickerColor;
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
import java.util.Objects;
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
     * La session de chat du processus : les fiches publiques y lisent profils, expulsions et avatars. Le
     * dialogue se crée à la demande, à tout endroit de l'application ; c'est ici que la session lui est donnée.
     */
    private final ChatSession session;

    /** The session of the pane the dialog opens from (an instance's, HiF DISCUSSION.md phase 3), the process's otherwise. */
    @NonNull
    private static ChatSession sessionFor(@Nullable Context context) {
        final ChatSession pane = com.project_t48.t8.chat.ServerContext.sessionOf(context);
        return pane != null ? pane : T8Context.session();
    }
    /**
     * The Builder.
     */
    private AlertDialog.Builder builder;
    /**
     * The Alert dialog.
     */
    private AlertDialog alertDialog;
    /**
     * The Vi.
     */
    private LayoutInflater vi;
    /**
     * The Image logo popup.
     */
    private ImageView imageLogo_popup;
    /**
     * The View.
     */
    private View view, /**
     * The Viewotherlayout.
     */
    viewotherlayout;
    /**
     * The Button yes.
     */
    private Button button_yes, /**
     * The Button no.
     */
    button_no, /**
     * The Close.
     */
    close;
    /**
     * The Titre.
     */
    private TextView titre, /**
     * The Message.
     */
    message, /**
     * The Label camera.
     */
    label_camera, /**
     * The Label external storage.
     */
    label_external_storage;
    /**
     * The Player.
     */
    private MediaPlayer player;
    /**
     * The Layout content popup.
     */
    private ConstraintLayout layoutContentPopup;
    /**
     * The Layout title dialog.
     */
    private ConstraintLayout LayoutTitleDialog;
    /**
     * The Button reload.
     */
    private Button button_reload;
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
     * Create dialog for popup type alert dialog.
     *
     * @param Animation the animation
     * @param Fond      the fond
     * @param Logo      the logo
     * @param colorLogo the color logo
     * @param Titre     le titre, en ressource
     * @param terminate the terminate
     * @param modal     the modal
     * @return the alert dialog
     */
    private AlertDialog CreateDialogForPopupType(
            int Animation, int Fond, int Logo, int colorLogo, int Titre, @Nullable Boolean terminate, boolean modal) {
        return CreateDialogForPopupType(Animation, Fond, Logo, colorLogo, context.getText(Titre), terminate, modal);
    }

    /**
     * Create dialog for popup type alert dialog.
     *
     * @param Animation the animation
     * @param Fond      the fond
     * @param Logo      the logo
     * @param colorLogo the color logo
     * @param Titre     the titre
     * @param terminate the terminate
     * @param modal     the modal
     * @return the alert dialog
     */
    @SuppressLint("InflateParams")
    private AlertDialog CreateDialogForPopupType(
            int Animation, int Fond, int Logo, int colorLogo, CharSequence Titre, @Nullable Boolean terminate, boolean modal) {
        builder = new AlertDialog.Builder(context);
        alertDialog = builder.create();
        alertDialog.setCancelable(!modal);
        Objects.requireNonNull(alertDialog.getWindow()).getAttributes().windowAnimations = Animation; //style id
        alertDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Fond));
        vi = (LayoutInflater) this.context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        assert vi != null;
        view = vi.inflate(R.layout.popup_type, null);
        LayoutTitleDialog = view.findViewById(R.id.LayoutTitleDialog);
        layoutContentPopup = view.findViewById(R.id.LayoutContentDialog);
        // les fonds du dialogue (panneau, cartes, titre transparent) sont dans popup_type.xml

        imageLogo_popup = view.findViewById(R.id.image_popup_type);
        imageLogo_popup.setImageDrawable(context.getResources().getDrawable(Logo, null));
        // la couleur du logo dépend du dialogue (information, erreur, avertissement) : elle reste posée ici
        imageLogo_popup.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(context, colorLogo)));

        close = view.findViewById(R.id.close);
        close.setText(context.getResources().getText(R.string.button_exit));
        titre = view.findViewById(R.id.Label_titre);
        titre.setText(Titre);
        if (terminate != null) {
            close.setOnClickListener(v -> {
                if (terminate) {
                    System.exit(0);
                } else {
                    alertDialog.cancel();
                }
            });
        } else {
            close.setVisibility(View.GONE);
        }
        return alertDialog;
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
        TextView infoTimer;
        fonctionCustomProgressBar customProgressBar;
        final int[] timeCount = {0};

        alertDialog = CreateDialogForPopupType(R.style.WindowAnimation_Glass, Color.TRANSPARENT, R.drawable.info, R.color.color_Cyan_Light, titre_value, null, modal);

        viewotherlayout = vi.inflate(R.layout.content_block_timer, layoutContentPopup, false);
        infoTimer = viewotherlayout.findViewById(R.id.infoTimerDialog);
        infoTimer.setText(textInfo);

        customProgressBar = viewotherlayout.findViewById(R.id.barTimerDialog);
        customProgressBar.setProgress(0);
        customProgressBar.setTextDisplay(context.getString(R.string.timer_remaining_start, timeSecond));

        new CountDownTimer(timeSecond * 1000L, 1000) {
            public void onTick(long millisUntilFinished) {
                timeCount[0]++;
                customProgressBar.setTextDisplay(context.getString(R.string.timer_remaining, timeSecond - timeCount[0]));
                customProgressBar.setProgress((timeCount[0] * 100) / timeSecond);
            }

            public void onFinish() {
                customProgressBar.setTextDisplay(context.getString(R.string.timer_remaining, 0));
                customProgressBar.setProgress(100);
                alertDialog.dismiss();
                if (action != null) action.run();
            }
        }.start();

        layoutContentPopup.addView(viewotherlayout);
        alertDialog.setView(view);
        applyWindowType(alertDialog);
        alertDialog.show();
    }

    /**
     * Pose le type de fenêtre du dialogue : « superposition » seulement quand le contexte n'a pas
     * d'activité (service, application). Depuis une activité le dialogue suit cette activité ; le type
     * imposé en toutes circonstances exigeait la permission de superposition, et le dialogue surgissait
     * par-dessus les autres applications si l'utilisateur était parti entre-temps (un aperçu photo sur
     * l'écran d'accueil).
     */
    private void applyWindowType(@NonNull AlertDialog dialog) {
        Context unwrapped = context;
        while (unwrapped instanceof ContextWrapper) {
            if (unwrapped instanceof Activity) return;
            unwrapped = ((ContextWrapper) unwrapped).getBaseContext();
        }
        final android.view.Window window = dialog.getWindow();
        if (window != null) window.setType(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY);
    }

    /**
     * Dialog info group alert dialog.
     *
     * @param group     the group
     * @param userGroup the user group
     * @return the alert dialog
     */
    public void dialogInfoPublic(
            @NotNull View viewParent,
            @NotNull modelUserWs userWs,
            @NotNull modelUserWs userGroup,
            @Nullable modelGroup group,
            @Nullable modelMessageGroup message,
            @Nullable ListenerActionButtonChat listenerActionButtonChat
    ) {
        ImageView userImage;
        LayoutInflater layoutInflater = (LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        assert layoutInflater != null;
        view = View.inflate(context, R.layout.popup_descriptif_group_user, null);

        PopupWindow popupWindow = new PopupWindow(view, WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT);
        view.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);

        popupWindow.setOutsideTouchable(true);

        popupWindow.setAttachedInDecor(true);
        popupWindow.setFocusable(true);
        userImage = view.findViewById(R.id.imageUserGroup);
        UserAvatarLoader.load(session.avatars(), userImage, userGroup, 100);

        WindowManager wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        Display display = wm.getDefaultDisplay();
        Point size = new Point();
        display.getSize(size);
        int height = size.y;

        // le panneau est désormais la racine du layout (le LinearLayout qui l'enveloppait est parti) :
        // c'est la fenêtre qui prend sa taille, la largeur de l'écran moins 150 dp de haut
        popupWindow.setWidth(size.x);
        popupWindow.setHeight(height - fonctionModificationInterface.convertDpToPx(context, 150));

        ViewPager2 vpPager = view.findViewById(R.id.view_pager_resume_public);
        LinearLayout dotContainer = view.findViewById(R.id.dotResumePublicContainer);
        fonctionModificationInterface modificationInterface = new fonctionModificationInterface(context, null);

        ArrayList<modelPublicInfo> infos = new ArrayList<>();

        infos.add(new modelPublicInfo(userWs, userGroup, null, null, modelPublicInfo.User));

        TabLayout tabLayout = view.findViewById(R.id.tabLayout);
        tabLayout.addTab(modificationInterface.setTab(context.getString(R.string.public_info_tab_user), "user", tabLayout), true);

        if (group != null) {
            tabLayout.addTab(modificationInterface.setTab(context.getString(R.string.public_info_tab_group), "createGroup", tabLayout));
            infos.add(new modelPublicInfo(userWs, userGroup, message, group, modelPublicInfo.Group));

            tabLayout.addTab(modificationInterface.setTab(context.getString(R.string.public_info_tab_members), "listUserGroup", tabLayout));
            infos.add(new modelPublicInfo(userWs, userGroup, message, group, modelPublicInfo.UserGroup));
        }
        if (message != null) {
            tabLayout.addTab(modificationInterface.setTab(context.getString(R.string.public_info_tab_message), "createMessage", tabLayout));
            infos.add(new modelPublicInfo(userWs, userGroup, message, group, modelPublicInfo.Message));
        }

        vpPager.setAdapter(new PublicInfoAdapter(infos, listenerActionButtonChat, session));
        modificationInterface.createDot(0, infos.size(), dotContainer);

        vpPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                modificationInterface.createDot(position, infos.size(), dotContainer);
                tabLayout.getTabAt(position).select();
            }
        });

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(@NonNull TabLayout.Tab tab) {
                vpPager.setCurrentItem(tab.getPosition());
                modificationInterface.createDot(tab.getPosition(), infos.size(), dotContainer);

            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {

            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {

            }
        });
        popupWindow.showAsDropDown(viewParent);
    }

    public void actionReport(@NonNull modelPublicInfo info) {
//on verifie que l'user ne tente pas de signaler le group / media / user ayant un cercle superieur a lui
        // on on recupere le cercle de chague user puis on verifie le lawn level des users
        final int lawUserRequest = new fonctionCompilCircleRule(session, info.getUserWs().getIdUser()).getLawnLevel();
        final int lawUserReport = new fonctionCompilCircleRule(session, info.getUserInfo().getIdUser()).getLawnLevel();

        String idReport;
        enumRefReport nameOfModule;
        boolean circleAccept = true;

        builder = new AlertDialog.Builder(context);
        alertDialog = builder.create();
        alertDialog.setCancelable(true);
        Objects.requireNonNull(alertDialog.getWindow()).getAttributes().windowAnimations = R.style.WindowAnimation_Glass; //style id
        alertDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        vi = (LayoutInflater) this.context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        assert vi != null;
        View customView = vi.inflate(R.layout.content_block_report, null);

        ViewGroup parentLayout = customView.findViewById(R.id.parentReport);
        TextView warningReport = parentLayout.findViewById(R.id.warningReport);
        TextView infoReport = parentLayout.findViewById(R.id.infoReport);
        Button send = parentLayout.findViewById(R.id.validationReport);

        warningReport.setText(R.string.report_dialog_warning);
        send.setText(R.string.report_dialog_validate);

        // un membre ne signale pas un contenu dont l'auteur a un cercle supérieur au sien : le dialogue le dit
        // au lieu de demander confirmation, et le bouton reste éteint
        if (lawUserReport > lawUserRequest) circleAccept = false;

        // la page dit ce qu'elle signale : celle du message porte aussi le groupe, et testé en premier celui-ci
        // l'emportait, le bouton « signaler le message » signalait le groupe
        final boolean reportsGroup = info.getType() == modelPublicInfo.Group && info.getGroup() != null;
        final boolean reportsMessage = info.getType() == modelPublicInfo.Message && info.getMessageGroup() != null;
        if (reportsGroup) {
            nameOfModule = enumRefReport.group;
            idReport = info.getGroup().getIdGroup();
            infoReport.setText(context.getString(
                    circleAccept ? R.string.report_dialog_confirm_group : R.string.report_dialog_refused_group,
                    info.getGroup().getName(), info.getGroup().getIdGroup(),
                    info.getUserInfo().getName(), info.getUserInfo().getIdUser()));

        } else if (reportsMessage) {
            nameOfModule = enumRefReport.media;
            idReport = info.getMessageGroup().getIdMessage();
            infoReport.setText(context.getString(
                    circleAccept ? R.string.report_dialog_confirm_message : R.string.report_dialog_refused_message,
                    info.getMessageGroup().getIdMessage(),
                    info.getUserInfo().getName(), info.getUserInfo().getIdUser()));

        } else {
            nameOfModule = user;
            idReport = "";
            infoReport.setText(context.getString(
                    circleAccept ? R.string.report_dialog_confirm_user : R.string.report_dialog_refused_user,
                    info.getUserInfo().getName(), info.getUserInfo().getIdUser()));
        }
        // a report is a purchase (HiF APRES-TESTS.md §10): its cost for this account, when HiF gave it
        final double reportCost = PointCosts.of(fonctionUserPreferences.getCircleRights(), PointCosts.report(nameOfModule));
        if (reportCost >= 0) {
            warningReport.setText(context.getString(R.string.report_dialog_warning_cost,
                    PointsText.number(context.getResources(), reportCost)));
        }
        if (circleAccept) {
            final AlertDialog dialog = alertDialog;
            send.setOnClickListener(v -> {
                // un second appui pendant l'appel enverrait le signalement deux fois
                send.setEnabled(false);
                long currentTime = System.currentTimeMillis();
                // reported on the server of the content (an instance's pane: HiF DISCUSSION.md phase 3)
                final com.project_t48.t8.chat.ChatServer reportServer = com.project_t48.t8.chat.ChatServers.of(context);
                reportServer.call(client -> client.reports().report(idReport,
                                info.getUserInfo().getIdUser(), info.getUserWs().getIdUser(),
                                nameOfModule, currentTime),
                        new t8Call.onResult<String>() {
                            @Override
                            public void onSuccess(String reportRequest) {
                                // la boîte ne se ferme que sur un signalement parti : elle se fermait aussi
                                // dans les deux cas de refus, avant que le message soit lu
                                if ("reportExist".equals(reportRequest)) {
                                    warningReport.setText(R.string.report_dialog_already_content);
                                    warningReport.startAnimation(Motion.load(context, R.anim.vibration_text));
                                    customView.startAnimation(Motion.load(context, R.anim.vibration_ecran));
                                } else if ("circle13".equals(reportRequest)) {
                                    // the thirteenth circle keeps the reporter and the reported apart
                                    warningReport.setText(R.string.circle13_refused);
                                    warningReport.startAnimation(Motion.load(context, R.anim.vibration_text));
                                } else if ("points".equals(reportRequest)) {
                                    warningReport.setText(R.string.report_dialog_refused_points);
                                    warningReport.startAnimation(Motion.load(context, R.anim.vibration_text));
                                    customView.startAnimation(Motion.load(context, R.anim.vibration_ecran));
                                } else if ("userDate".equals(reportRequest)) {
                                    warningReport.setText(R.string.report_dialog_already_user);
                                    warningReport.startAnimation(Motion.load(context, R.anim.vibration_text));
                                    customView.startAnimation(Motion.load(context, R.anim.vibration_ecran));
                                } else //si le report est passer on envoi au server l'ordre d'update .
                                {
                                    if (idReport != null) {
                                        modelReportedWsRequest reported = new modelReportedWsRequest();
                                        reported.setDate(currentTime);
                                        reported.setIdExtra(idReport);
                                        reported.setIdUserExecuteRequest(info.getUserWs().getIdUser());
                                        reported.setIdUserReported(info.getUserInfo().getIdUser());
                                        reported.setKeyContentReport(nameOfModule);
                                        // the main stream tells the members at once; an instance's members read it there
                                        if (reportServer.address().isEmpty()) webSocketHiF.sendMsgReport(reported);
                                    }
                                    dialog.dismiss();
                                }
                            }

                            @Override
                            public void onFailure(@Nullable String reason) {
                                // l'échec réseau ne disait rien et le bouton restait sans effet visible
                                warningReport.setText(R.string.error_text_url_server);
                                warningReport.startAnimation(Motion.load(context, R.anim.vibration_text));
                                send.setEnabled(true);
                            }
                        });
            });
        } else {
            send.setEnabled(false);
            send.setClickable(false);
        }

        alertDialog.setView(customView);
        applyWindowType(alertDialog);
        alertDialog.show();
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
        builder = new AlertDialog.Builder(context);
        alertDialog = builder.create();
        applyWindowType(alertDialog);
        alertDialog.setCancelable(false);

        Objects.requireNonNull(alertDialog.getWindow()).getAttributes().windowAnimations = R.style.WindowAnimation_Glass; //style id
        alertDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        vi = (LayoutInflater) this.context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        assert vi != null;
        view = vi.inflate(R.layout.content_block_display_photo_camera_release, null);
        layoutContentPopup = view.findViewById(R.id.layouts_display_photo_release);

        imageLogo_popup = view.findViewById(R.id.image_display_photo_release);
        // l'aperçu est décodé hors du fil d'affichage, à la taille de l'écran et remis droit (voir fonctionUser.previewOf)
        if (preview != null) imageLogo_popup.setImageBitmap(preview);
        int WandH = fonctionModificationInterface.convertDpToPx(context, 40);
        Drawable icon;
        ImageButton skip_display_photo_release = layoutContentPopup.findViewById(R.id.skip_display_photo_release);

        skip_display_photo_release.setOnClickListener(v -> {
            alertDialog.cancel();
            alertDialog.dismiss();
        });

        icon = context.getResources().getDrawable(R.drawable.send, null);
        icon.setBounds(0, 0, WandH, WandH);
        Button send_display_photo_release = layoutContentPopup.findViewById(R.id.send_display_photo_release);
        send_display_photo_release.setCompoundDrawables(icon, null, null, null);
        send_display_photo_release.setText(context.getResources().getText(R.string.camera_send));
        // dans le dossier privé de l'application, pas dans la galerie publique (voir getCaptureDirectory)
        File file = new File(fonctionUserPreferences.getCaptureDirectory(), fonctionIdUtil.generate(enumLength.idShort) + ".jpg");
        send_display_photo_release.setOnClickListener(v -> {
            // un enregistrement manqué ne part pas : le chemin envoyé désignerait un fichier absent
            if (!fonctionProtectedUser.save(file, imageEncode)) {
                fonctionSnackBarService.make(context, context.getString(R.string.camera_photo_save_failed), Snackbar.LENGTH_SHORT).show();
                return;
            }
            alertDialog.dismiss();
            camera.CameraAction(true, enumRefMedia.simpleImage, file);
        });

        icon = context.getResources().getDrawable(R.drawable.attach_file, null);
        icon.setBounds(0, 0, WandH, WandH);
        Button add_message_display_photo_release = layoutContentPopup.findViewById(R.id.add_message_display_photo_release);
        add_message_display_photo_release.setCompoundDrawables(null, null, icon, null);
        add_message_display_photo_release.setText(context.getResources().getText(R.string.camera_prepare));
        add_message_display_photo_release.setOnClickListener(v -> {
            if (!fonctionProtectedUser.save(file, imageEncode)) {
                fonctionSnackBarService.make(context, context.getString(R.string.camera_photo_save_failed), Snackbar.LENGTH_SHORT).show();
                return;
            }
            alertDialog.dismiss();
            camera.CameraAction(false, enumRefMedia.simpleImage, file);
        });

        alertDialog.setView(view);
        return alertDialog;
    }

    /**
     * Action video camera alert dialog.
     *
     * @param mediaFile the media file
     * @param camera    the camera
     * @return the alert dialog
     */
    public AlertDialog actionVideoCamera(@NonNull File mediaFile, @NonNull ActionCamera camera) {
        builder = new AlertDialog.Builder(context);
        alertDialog = builder.create();
        applyWindowType(alertDialog);
        alertDialog.setCancelable(false);

        Objects.requireNonNull(alertDialog.getWindow()).getAttributes().windowAnimations = R.style.WindowAnimation_Glass; //style id
        alertDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        vi = (LayoutInflater) this.context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        assert vi != null;
        view = vi.inflate(R.layout.content_block_display_video_camera_release, null);
        layoutContentPopup = view.findViewById(R.id.layouts_display_video_release);

        // un chemin de fichier n'est pas une URI à analyser
        Uri u = Uri.fromFile(mediaFile);

        PlayerView playerView = layoutContentPopup.findViewById(R.id.image_display_video_release);
        ExoPlayer player = new ExoPlayer.Builder(context).build();
        final AlertDialog dialog = alertDialog;
        // le lecteur n'était jamais libéré : décodeur matériel et mémoire retenus après chaque aperçu
        dialog.setOnDismissListener(d -> player.release());
        playerView.setPlayer(player);
        player.addMediaItem(MediaItem.fromUri(u));
        player.setPlayWhenReady(false);
        player.seekTo(0, 0);
        player.prepare();

        int WandH = fonctionModificationInterface.convertDpToPx(context, 40);

        Drawable icon;
        ImageButton skip_display_video_release =
                layoutContentPopup.findViewById(R.id.skip_display_video_release);

        skip_display_video_release.setOnClickListener(v -> {
            mediaFile.delete();
            alertDialog.cancel();
            alertDialog.dismiss();
        });

        icon = context.getResources().getDrawable(R.drawable.send, null);
        icon.setBounds(0, 0, WandH, WandH);
        Button send_display_video_release = layoutContentPopup.findViewById(R.id.send_display_video_release);
        send_display_video_release.setCompoundDrawables(icon, null, null, null);
        send_display_video_release.setText(context.getResources().getText(R.string.camera_send));
        send_display_video_release.setOnClickListener(v -> {
            dialog.dismiss();
            camera.CameraAction(true, enumRefMedia.simpleVideo, mediaFile);
        });

        icon = null;
        icon = context.getResources().getDrawable(R.drawable.attach_file, null);
        icon.setBounds(0, 0, WandH, WandH);
        Button add_message_display_video_release = layoutContentPopup.findViewById(R.id.add_message_display_video_release);
        add_message_display_video_release.setCompoundDrawables(null, null, icon, null);
        add_message_display_video_release.setText(context.getResources().getText(R.string.camera_prepare));
        add_message_display_video_release.setOnClickListener(v -> {
            dialog.dismiss();
            camera.CameraAction(false, enumRefMedia.simpleVideo, mediaFile);
        });

        alertDialog.setView(view);
        return alertDialog;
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
     * Display picker color.
     *
     * @param root                 the root
     * @param parent               the parent
     * @param color                the color
     * @param interfacePickerColor the interface picker color
     */
    public void displayPickerColor(@Nullable Activity activity, @NonNull View root, View parent, int[] color, @NonNull interfacePickerColor interfacePickerColor) {

        //instantiate the popup.xml layout file
        LayoutInflater layoutInflater = (LayoutInflater) context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        assert layoutInflater != null;
        View customView = layoutInflater.inflate(R.layout.content_block_color_picker, null);
        PopupWindow popupWindow = new PopupWindow(customView, WindowManager.LayoutParams.MATCH_PARENT, fonctionModificationInterface.convertDpToPx(root.getContext(), 250));
        customView.measure(View.MeasureSpec.UNSPECIFIED, View.MeasureSpec.UNSPECIFIED);

        String valueColor = String.format("#%06X", (0xFFFFFF & fonctionUserPreferences.getColorTheme()));

        popupWindow.setBackgroundDrawable(new ColorDrawable(Color.parseColor(valueColor)));
        popupWindow.setOutsideTouchable(true);
        popupWindow.setFocusable(true);
        popupWindow.setOnDismissListener(new PopupWindow.OnDismissListener() {
            @Override
            public void onDismiss() {
                interfacePickerColor.interfacePickerClose();
            }
        });

        ViewGroup parentLayout = customView.findViewById(R.id.LayoutColor);
        ImageView triangle = customView.findViewById(R.id.triangleColor);
        RecyclerView gallery = parentLayout.findViewById(R.id.recyclerViewColor);

        // la couleur d'accent est le choix de l'utilisateur, pas une couleur du thème : elle se pose ici
        fonctionUserPreferences.tintAccent(triangle);

        gallery.setAdapter(new adapterPickerColor(root.getContext(), color, gallery, interfacePickerColor));

        int parentWidth = Math.max(root.getWidth(), 1);
        parentWidth = parentWidth / (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, 75, context.getResources().getDisplayMetrics());
        if (parentWidth == 0) {
            parentWidth = 3;
        }
        GridLayoutManager gridLayoutManager = new GridLayoutManager(context, parentWidth, GridLayoutManager.VERTICAL, false);
        gallery.setLayoutManager(gridLayoutManager);
        popupWindow.showAtLocation(parent,
                51,
                fonctionModificationInterface.locateView(parent).left,
                fonctionModificationInterface.locateView(parent).bottom);
        new fonctionModificationInterface(context, activity).playCircleAnimation(root, root.getBackground(), null,
                false, true, () -> {
                });

    }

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
        alertDialog = CreateDialogForPopupType(R.style.WindowAnimation_Glass, android.graphics.Color.TRANSPARENT, R.drawable.info, R.color.color_Cyan_Light, titre_value, finish, true);
        viewotherlayout = vi.inflate(R.layout.content_block_text, layoutContentPopup, false);
        message = viewotherlayout.findViewById(R.id.message_popup);
        message.setText(message_value);
        layoutContentPopup.addView(viewotherlayout);
        alertDialog.setView(view);
        return alertDialog;
    }

    /**
     * Demande confirmation, puis fait quitter le groupe.
     *
     * @param group   le groupe à quitter
     * @param onLeft  appelé quand le serveur a accepté le départ ; la liste y retire la ligne du groupe
     *                (par son identifiant : la position qu'elle avait au clic a pu changer pendant
     *                l'attente de la réponse)
     * @param onError appelé avec le texte à dire quand le départ échoue
     */
    public void PopupGroupFirstAction(@NonNull modelGroup group,
                                      @Nullable Runnable onLeft,
                                      @Nullable Consumer<String> onError) {

        int titre_value;
        String message_value;
        titre_value = R.string.quite_groupe_title;
        message_value = context.getString(R.string.group_leave_message, group.getName());

        alertDialog = CreateDialogForPopupType(R.style.WindowAnimation_Glass,
                android.graphics.Color.TRANSPARENT, R.drawable.info, R.color.color_Cyan_Light, titre_value, null, true);
        viewotherlayout = vi.inflate(R.layout.content_block_back, layoutContentPopup, false);

        button_yes = viewotherlayout.findViewById(R.id.buttonExit);
        button_yes.setText(context.getResources().getText(R.string.yes));

        button_no = viewotherlayout.findViewById(R.id.button_no);
        button_no.setText(context.getResources().getText(R.string.no));

        message = viewotherlayout.findViewById(R.id.text_explication);
        message.setTextColor(context.getResources().getColor(R.color.t8_text_message, context.getTheme()));
        message.setText(message_value);
        // Le corps de ce bouton était commenté : l'utilisateur confirmait qu'il voulait quitter le
        // groupe, et rien ne se passait. Le départ existe dans T7, c'est le même point d'entrée
        // que visait le code mis de côté.
        button_yes.setOnClickListener(v -> {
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
                            alertDialog.cancel();
                        }

                        @Override
                        public void onFailure(@Nullable String raison) {
                            if (onError != null) {
                                // defect D18: the creator of a private group deletes it, he does not leave it
                                onError.accept(context.getString("creator".equals(raison)
                                        ? R.string.group_leave_creator : R.string.error_text_url_server));
                            }
                            alertDialog.cancel();
                        }
                    });
        });
        button_no.setOnClickListener(v -> alertDialog.cancel());
        layoutContentPopup.addView(viewotherlayout);
        alertDialog.setView(view);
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
        alertDialog = CreateDialogForPopupType(R.style.WindowAnimation_Glass,
                android.graphics.Color.TRANSPARENT, R.drawable.info, R.color.color_Cyan_Light, R.string.group_delete_title,
                null, true);
        viewotherlayout = vi.inflate(R.layout.content_block_back, layoutContentPopup, false);

        button_yes = viewotherlayout.findViewById(R.id.buttonExit);
        button_yes.setText(context.getResources().getText(R.string.yes));
        button_no = viewotherlayout.findViewById(R.id.button_no);
        button_no.setText(context.getResources().getText(R.string.no));

        message = viewotherlayout.findViewById(R.id.text_explication);
        message.setTextColor(context.getResources().getColor(R.color.t8_text_message, context.getTheme()));
        message.setText(context.getString(R.string.group_delete_message, group.getName()));
        button_yes.setOnClickListener(v -> {
            button_yes.setVisibility(View.GONE);
            final com.project_t48.t8.chat.ChatServer deleteServer = com.project_t48.t8.chat.ChatServers.of(context);
            deleteServer.call(client -> client.groups().delete(group.getIdGroup()),
                    new t8Call.onResult<com.projectt48.T6.enums.enumRefReturnDelete>() {

                        @Override
                        public void onSuccess(com.projectt48.T6.enums.enumRefReturnDelete code) {
                            if (code != com.projectt48.T6.enums.enumRefReturnDelete.ok) {
                                if (onError != null) onError.accept(context.getString(R.string.group_delete_not_found));
                                alertDialog.cancel();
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
                            alertDialog.cancel();
                        }

                        @Override
                        public void onFailure(@Nullable String raison) {
                            if (onError != null) onError.accept(context.getString(R.string.error_text_url_server));
                            alertDialog.cancel();
                        }
                    });
        });
        button_no.setOnClickListener(v -> alertDialog.cancel());
        layoutContentPopup.addView(viewotherlayout);
        alertDialog.setView(view);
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
     * Comme {@link #Popup_QuitteAction(Activity, int, int, BackListener)}, avec les libellés des deux boutons.
     */
    public AlertDialog Popup_QuitteAction(@NonNull Activity activity, int titre_value, int message_value,
                                          int yes_value, int no_value, @Nullable BackListener backListener) {
        return Popup_QuitteAction(activity, titre_value, context.getResources().getText(message_value), yes_value,
                no_value, backListener);
    }

    /**
     * Comme {@link #Popup_QuitteAction(Activity, int, int, int, int, BackListener)}, avec un message composé par
     * l'appelant (celui qui porte l'adresse d'un serveur, par exemple).
     */
    public AlertDialog Popup_QuitteAction(@NonNull Activity activity, int titre_value, @NonNull CharSequence message_value,
                                          int yes_value, int no_value, @Nullable BackListener backListener) {

        alertDialog = CreateDialogForPopupType(R.style.WindowAnimation_Glass, android.graphics.Color.TRANSPARENT, R.drawable.info, R.color.color_Cyan_Light, titre_value, null, false);
        viewotherlayout = vi.inflate(R.layout.content_block_back, layoutContentPopup, false);

        button_yes = viewotherlayout.findViewById(R.id.buttonExit);
        button_yes.setText(context.getResources().getText(yes_value));

        button_no = viewotherlayout.findViewById(R.id.button_no);
        button_no.setText(context.getResources().getText(no_value));

        message = viewotherlayout.findViewById(R.id.text_explication);
        message.setTextColor(context.getResources().getColor(R.color.t8_text_message, context.getTheme()));
        message.setText(message_value);

        button_yes.setOnClickListener(v -> {
            if (backListener != null) {
                backListener.BackOnAction();
                alertDialog.cancel();
            } else {
                activity.finish();
                activity.finishAffinity();
                activity.finishAndRemoveTask();
                System.exit(0);
            }
        });
        button_no.setOnClickListener(v -> alertDialog.cancel());
        layoutContentPopup.addView(viewotherlayout);
        alertDialog.setView(view);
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
        alertDialog = CreateDialogForPopupType(R.style.WindowAnimation_Glass, android.graphics.Color.TRANSPARENT, R.drawable.report, R.color.color_Red_Light, R.string.error_title, true, true);
        viewotherlayout = vi.inflate(R.layout.content_block_list_error, layoutContentPopup, false);

        final Button retry = viewotherlayout.findViewById(R.id.button_retry);
        final Button changeServer = viewotherlayout.findViewById(R.id.button_change_server);
        final Button report = viewotherlayout.findViewById(R.id.button_report);
        RecyclerView messagelist = viewotherlayout.findViewById(R.id.text_reload);
        adapterListError listError = new adapterListError(activity);
        listError.addAll(map);
        messagelist.setAdapter(listError);
        messagelist.setLayoutManager(new LinearLayoutManager(activity));
        Log.w("PopupErrorInternet", "démarrage en échec : " + map.keySet());
        if (actions) {
            retry.setOnClickListener(v -> {
                alertDialog.cancel();
                relaunchStartup(activity);
            });
        } else {
            retry.setVisibility(View.GONE);
        }
        if (actions && activity != null) {
            changeServer.setOnClickListener(v -> changeMasterServer(activity));
            // the window stays: back from the report, the user still has the choice
            report.setOnClickListener(v -> activity.startActivity(
                    com.project_t48.t8.report.activityBugReport.intent(activity, null)));
        } else {
            changeServer.setVisibility(View.GONE);
            report.setVisibility(View.GONE);
        }

        layoutContentPopup.addView(viewotherlayout);
        alertDialog.setView(view);
        return alertDialog;
    }

    /** The startup sequence again, from the first screen. */
    private void relaunchStartup(@Nullable Activity activity) {
        final Intent intent = new Intent(context, activityFirst.class);
        if (activity == null) {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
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
     * La fenêtre « redémarrage de T8 nécessaire » : le thème et la couleur d'accent ne s'appliquent qu'au
     * lancement suivant. Elle propose de relancer T8 tout de suite ou de le fermer.
     *
     * <p>Elle avait aussi une variante « continuer à utiliser T8 », pour des réglages qui ne s'appliquent qu'au
     * prochain lancement ; aucun appelant ne la demandait (le paramètre valait toujours vrai).
     *
     * @param activity l'écran qui la porte, que le choix ferme
     */
    public void popupSettingReload(@NonNull Activity activity) {

        alertDialog = CreateDialogForPopupType(R.style.WindowAnimation_Glass, android.graphics.Color.TRANSPARENT, R.drawable.device_information, R.color.color_Blue_Light, R.string.setting_reload_title, null, true);

        viewotherlayout = vi.inflate(R.layout.content_block_setting_reload, layoutContentPopup, false);
        button_reload = viewotherlayout.findViewById(R.id.button_reload);
        message = viewotherlayout.findViewById(R.id.text_reload);

        button_reload.setText(R.string.setting_reload_button_reload);
        message.setText(R.string.setting_reload_message_theme);
        close.setText(R.string.setting_reload_button_exit);
        close.setOnClickListener(v -> {
            alertDialog.cancel();
            activity.finishAffinity();
            activity.finishAndRemoveTask();
            activity.finish();
            System.exit(0);
        });
        button_reload.setOnClickListener(v -> {
            alertDialog.cancel();
            Intent intent = new Intent(context, activityFirst.class);
            activity.startActivity(intent);
            activity.finishAffinity();
            activity.finishAndRemoveTask();
            activity.finish();
        });
        layoutContentPopup.addView(viewotherlayout);
        alertDialog.setView(view);
        alertDialog.show();
    }

    /**
     * Notification sonore media player.
     *
     * @param ressource the ressource
     * @return the media player
     */
    public MediaPlayer NotificationSonore(int ressource) {
        if (fonctionUserPreferences.getSon()) {
            player = MediaPlayer.create(context, ressource);
            player.start();
        }

        return player;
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

