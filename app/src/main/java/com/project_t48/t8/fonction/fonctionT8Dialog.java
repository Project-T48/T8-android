package com.project_t48.t8.fonction;


import static com.projectt48.T6.enums.enumRefReport.user;
import static com.project_t48.t8.model.modelCommonWs.getImageUser;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Dialog;
import android.app.Notification;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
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
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.EditText;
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
import com.project_t48.t8.activity.activityFirst;
import com.project_t48.t8.adapter.adapterGroupT8;
import com.project_t48.t8.adapter.adapterListError;
import com.project_t48.t8.adapter.adapterPickerColor;
import com.project_t48.t8.adapter.adapterViewPagerInfoPublic;
import com.project_t48.t8.appelReseau.callDownloadImageUserWs;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.projectt48.T6.enums.enumLength;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.enums.enumRefReport;
import com.projectt48.T6.enums.enumWs;
import com.project_t48.t8.interfaces.interfacePickerColor;
import com.projectt48.T6.model.modelCircle;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;
import com.project_t48.t8.model.modelPublicInfo;
import com.project_t48.t8.model.modelReportedWsRequest;
import com.projectt48.T6.model.modelUserWs;
import com.project_t48.t8.webSocket.webSocketHiF;

import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.sql.Timestamp;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The type Fonction t 8 dialog.
 */
public class fonctionT8Dialog extends AppCompatActivity {

    /**
     * The Context.
     */
    private final Context context;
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
     * The Inscription.
     */
    inscription, /**
     * The Connect.
     */
    connect, /**
     * The Close.
     */
    close;
    /**
     * The Validation.
     */
    private Button validation;
    /**
     * The Identifiant edit.
     */
    private EditText identifiant_edit, /**
     * The Password edit.
     */
    password_edit;
    /**
     * The Titre.
     */
    private TextView titre, /**
     * The Message.
     */
    message, /**
     * The Identifiant.
     */
    identifiant, /**
     * The Password.
     */
    password, /**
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
    private Button button_reload, /**
     * The Button contact dev.
     */
    button_contactDev;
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
    }

    /**
     * Instantiates a new Fonction t8 dialog.
     *
     * @param context                  the context
     * @param listenerActionButtonChat the listener action button chat
     */
    public fonctionT8Dialog(Context context, ListenerActionButtonChat listenerActionButtonChat) {
        this.context = context;
        this.listenerActionButtonChat = listenerActionButtonChat;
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
            int Animation, int Fond, int Logo, int colorLogo, int Titre, @Nullable Boolean terminate, boolean modal) {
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
        fonctionUserPreferences.ApplyThemeForView(LayoutTitleDialog, Color.TRANSPARENT);
        fonctionUserPreferences.ApplyThemeForView(view.findViewById(R.id.scrollView3), -1);

        fonctionUserPreferences.ApplyThemeForCardView(view.findViewById(R.id.cardView_popupType), -1);
        fonctionUserPreferences.ApplyThemeForCardView(view.findViewById(R.id.cardView_title_popup_type), -1);

        imageLogo_popup = view.findViewById(R.id.image_popup_type);
        imageLogo_popup.setImageDrawable(context.getResources().getDrawable(Logo, null));
        fonctionUserPreferences.ApplyThemeForView(imageLogo_popup, colorLogo);

        close = view.findViewById(R.id.close);
        close.setBackgroundTintList(context.getResources().getColorStateList(R.color.color_Red_Light));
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
            int Animation, int Fond, int Logo, int colorLogo, String Titre, @Nullable Boolean terminate, boolean modal) {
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
        fonctionUserPreferences.ApplyThemeForView(LayoutTitleDialog, Color.TRANSPARENT);
        fonctionUserPreferences.ApplyThemeForView(view.findViewById(R.id.scrollView3), -1);

        fonctionUserPreferences.ApplyThemeForCardView(view.findViewById(R.id.cardView_popupType), -1);
        fonctionUserPreferences.ApplyThemeForCardView(view.findViewById(R.id.cardView_title_popup_type), -1);

        imageLogo_popup = view.findViewById(R.id.image_popup_type);
        imageLogo_popup.setImageDrawable(context.getResources().getDrawable(Logo, null));
        fonctionUserPreferences.ApplyThemeForView(imageLogo_popup, colorLogo);

        close = view.findViewById(R.id.close);
        close.setBackgroundTintList(context.getResources().getColorStateList(R.color.color_Red_Light));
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

        alertDialog = CreateDialogForPopupType(R.style.AnimationTheme, Color.TRANSPARENT, R.drawable.info, R.color.color_Cyan_Light, titre_value, null, modal);

        viewotherlayout = vi.inflate(R.layout.content_block_timer, layoutContentPopup, false);
        infoTimer = viewotherlayout.findViewById(R.id.infoTimerDialog);
        fonctionUserPreferences.ApplyThemeForView(infoTimer, -1);
        infoTimer.setText(textInfo);

        customProgressBar = viewotherlayout.findViewById(R.id.barTimerDialog);
        customProgressBar.setProgress(0);
        customProgressBar.setTextDisplay(timeSecond + "\n secondes restantes");

        new CountDownTimer(timeSecond * 1000L, 1000) {
            public void onTick(long millisUntilFinished) {
                timeCount[0]++;
                customProgressBar.setTextDisplay(timeSecond - timeCount[0] + "s \n restantes");
                customProgressBar.setProgress((timeCount[0] * 100) / timeSecond);
            }

            public void onFinish() {
                customProgressBar.setTextDisplay("0 s\n restantes");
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
        if (getImageUser(userGroup.getIdUser()) != null) {
            new fonctionRounted(getImageUser(userGroup.getIdUser()), "#7CB342", context, userImage);
        } else {
            ArrayList<modelUserWs> users = new ArrayList<modelUserWs>();
            users.add(userGroup);

            new callDownloadImageUserWs(context, fonctionModificationInterface.convertDpToPx(context, 100),
                    fonctionModificationInterface.convertDpToPx(context, 100), true, userImage, (adapterGroupT8) null)
                    .executeOrder(users);

        }

        WindowManager wm = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        Display display = wm.getDefaultDisplay();
        Point size = new Point();
        display.getSize(size);
        int height = size.y;

        ConstraintLayout mainLayout = view.findViewById(R.id.mainLayout);
        ViewGroup.LayoutParams layoutParams = mainLayout.getLayoutParams();
        layoutParams.width = size.x;
        layoutParams.height = height - fonctionModificationInterface.convertDpToPx(context, 150);
        mainLayout.setLayoutParams(layoutParams);

        fonctionUserPreferences.ApplyThemeForView(view.findViewById(R.id.layoutDesignResumeUserGroup), -1);

        ViewPager2 vpPager = view.findViewById(R.id.view_pager_resume_public);
        LinearLayout dotContainer = view.findViewById(R.id.dotResumePublicContainer);
        fonctionModificationInterface modificationInterface = new fonctionModificationInterface(context, null);

        ArrayList<modelPublicInfo> infos = new ArrayList<>();

        infos.add(new modelPublicInfo(userWs, userGroup, null, null, modelPublicInfo.User));

        TabLayout tabLayout = view.findViewById(R.id.tabLayout);
        fonctionUserPreferences.ApplyThemeForView(tabLayout, -1);
        tabLayout.addTab(modificationInterface.setTab("info user", "user", tabLayout), true);

        if (group != null) {
            tabLayout.addTab(modificationInterface.setTab("info group", "createGroup", tabLayout));
            infos.add(new modelPublicInfo(userWs, userGroup, message, group, modelPublicInfo.Group));

            tabLayout.addTab(modificationInterface.setTab("info user list", "listUserGroup", tabLayout));
            infos.add(new modelPublicInfo(userWs, userGroup, message, group, modelPublicInfo.UserGroup));
        }
        if (message != null) {
            tabLayout.addTab(modificationInterface.setTab("info message", "createMessage", tabLayout));
            infos.add(new modelPublicInfo(userWs, userGroup, message, group, modelPublicInfo.Message));
        }

        vpPager.setAdapter(new adapterViewPagerInfoPublic(context, infos, listenerActionButtonChat));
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
        modelCircle circleUserRequest = new fonctionCompilCircleRule(info.getUserWs().getIdUser(), null).getActualCircle();
        modelCircle circleUserReport = new fonctionCompilCircleRule(info.getUserInfo().getIdUser(), null).getActualCircle();

        String idReport, reportValue;
        enumRefReport nameOfModule;
        boolean circleAccept = true;

        builder = new AlertDialog.Builder(context);
        alertDialog = builder.create();
        alertDialog.setCancelable(true);
        Objects.requireNonNull(alertDialog.getWindow()).getAttributes().windowAnimations = R.style.AnimationTheme; //style id
        alertDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        vi = (LayoutInflater) this.context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        assert vi != null;
        View customView = vi.inflate(R.layout.content_block_report, null);

        LinearLayout parentLayout = customView.findViewById(R.id.parentReport);
        TextView warningReport = parentLayout.findViewById(R.id.warningReport);
        TextView infoReport = parentLayout.findViewById(R.id.infoReport);
        Button send = parentLayout.findViewById(R.id.validationReport);

        warningReport.setText(context.getResources().getTextArray(R.array.value_report)[0]);
        send.setText(context.getResources().getTextArray(R.array.value_report)[7]);

        if (info.getGroup() != null) {
            if (circleUserReport.getLawLevel() > circleUserRequest.getLawLevel()) {
                circleAccept = false;
                reportValue = context.getResources().getStringArray(R.array.value_report)[10] + "\n";
            } else {
                reportValue = context.getResources().getStringArray(R.array.value_report)[1] + " " + context.getResources().getStringArray(R.array.value_report)[3];
            }

            nameOfModule = enumRefReport.group;
            idReport = info.getGroup().getIdGroup();
            infoReport.setText(MessageFormat.format("{0} {1} {2} {3} {4} {5} {6} {7}",
                    reportValue,
                    info.getGroup().getName(), // name
                    context.getResources().getTextArray(R.array.value_report)[6], // possédant comme id
                    info.getGroup().getIdGroup(),
                    context.getResources().getTextArray(R.array.value_report)[5], // de l\'utilisateur
                    info.getUserInfo().getName(),
                    context.getResources().getTextArray(R.array.value_report)[6], // possédant comme id
                    info.getUserInfo().getIdUser()
            ));

        } else if (info.getMessageGroup() != null) {
            if (circleUserReport.getLawLevel() > circleUserRequest.getLawLevel()) {
                circleAccept = false;
                reportValue = context.getResources().getStringArray(R.array.value_report)[9];
            } else {
                reportValue = context.getResources().getStringArray(R.array.value_report)[1] + " " + context.getResources().getStringArray(R.array.value_report)[2];
            }

            nameOfModule = enumRefReport.media;
            idReport = info.getMessageGroup().getIdMessage();
            infoReport.setText(MessageFormat.format("{0} {1} {2} {3} {4} {5} {6}",
                    reportValue,
                    context.getResources().getTextArray(R.array.value_report)[6], // possédant comme id
                    info.getMessageGroup().getIdMessage(),
                    context.getResources().getTextArray(R.array.value_report)[5], // de l\'utilisateur
                    info.getUserInfo().getName(),
                    context.getResources().getTextArray(R.array.value_report)[6], // possédant comme id
                    info.getUserInfo().getIdUser()
            ));

        } else {
            if (circleUserReport.getLawLevel() > circleUserRequest.getLawLevel()) {
                circleAccept = false;
                reportValue = context.getResources().getStringArray(R.array.value_report)[8];
            } else {
                reportValue = context.getResources().getStringArray(R.array.value_report)[1] + " " + context.getResources().getTextArray(R.array.value_report)[2];
            }
            nameOfModule = user;
            idReport = "";
            infoReport.setText(MessageFormat.format("{0} {1} {2} {3}",
                    reportValue,
                    info.getUserInfo().getName(),
                    context.getResources().getTextArray(R.array.value_report)[6], // possédant comme id
                    info.getUserInfo().getIdUser()
            ));
        }
        fonctionUserPreferences.ApplyThemeForView(warningReport, -1);
        fonctionUserPreferences.ApplyThemeForView(infoReport, -1);
        if (circleAccept) {
            final AlertDialog dialog = alertDialog;
            send.setOnClickListener(v -> {
                // un second appui pendant l'appel enverrait le signalement deux fois
                send.setEnabled(false);
                long currentTime = new Timestamp(System.currentTimeMillis()).getTime();
                t8Call.run(() -> t8Client.get(context).reports().report(idReport,
                                info.getUserInfo().getIdUser(), info.getUserWs().getIdUser(),
                                nameOfModule, currentTime),
                        new t8Call.onResult<String>() {
                            @Override
                            public void onSuccess(String reportRequest) {
                                // la boîte ne se ferme que sur un signalement parti : elle se fermait aussi
                                // dans les deux cas de refus, avant que le message soit lu
                                if ("reportExist".equals(reportRequest)) {
                                    warningReport.setText(context.getResources().getStringArray(R.array.value_report)[11]);
                                    warningReport.startAnimation(AnimationUtils.loadAnimation(context, R.anim.vibration_text));
                                    customView.startAnimation(AnimationUtils.loadAnimation(context, R.anim.vibration_ecran));
                                } else if ("userDate".equals(reportRequest)) {
                                    warningReport.setText(context.getResources().getStringArray(R.array.value_report)[12]);
                                    warningReport.startAnimation(AnimationUtils.loadAnimation(context, R.anim.vibration_text));
                                    customView.startAnimation(AnimationUtils.loadAnimation(context, R.anim.vibration_ecran));
                                } else //si le report est passer on envoi au server l'ordre d'update .
                                {
                                    if (idReport != null) {
                                        modelReportedWsRequest reported = new modelReportedWsRequest();
                                        reported.setDate(currentTime);
                                        reported.setIdExtra(idReport);
                                        reported.setIdUserExecuteRequest(info.getUserWs().getIdUser());
                                        reported.setIdUserReported(info.getUserInfo().getIdUser());
                                        reported.setKeyContentReport(nameOfModule);
                                        webSocketHiF.sendMsgReport(reported);
                                    }
                                    dialog.dismiss();
                                }
                            }

                            @Override
                            public void onFailure(@Nullable String reason) {
                                // l'échec réseau ne disait rien et le bouton restait sans effet visible
                                warningReport.setText(R.string.error_text_url_server);
                                warningReport.startAnimation(AnimationUtils.loadAnimation(context, R.anim.vibration_text));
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
    public AlertDialog actionPhotoCamera(@NonNull byte[] imageEncode, @NonNull ActionCamera camera) {
        builder = new AlertDialog.Builder(context);
        alertDialog = builder.create();
        applyWindowType(alertDialog);
        alertDialog.setCancelable(false);

        Objects.requireNonNull(alertDialog.getWindow()).getAttributes().windowAnimations = R.style.AnimationTheme; //style id
        alertDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        vi = (LayoutInflater) this.context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        assert vi != null;
        view = vi.inflate(R.layout.content_block_display_photo_camera_release, null);
        layoutContentPopup = view.findViewById(R.id.layouts_display_photo_release);
        fonctionUserPreferences.ApplyThemeForView(layoutContentPopup, -1);

        imageLogo_popup = view.findViewById(R.id.image_display_photo_release);
        Bitmap bitmap = BitmapFactory.decodeByteArray(imageEncode, 0, imageEncode.length);

        Matrix matrix = new Matrix();
        matrix.postRotate(90);
        bitmap = Bitmap.createScaledBitmap(bitmap, bitmap.getWidth(), bitmap.getHeight(), true);
        bitmap = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
        imageLogo_popup.setImageBitmap(bitmap);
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
        send_display_photo_release.setText(context.getResources().getText(R.string.Camera_send));
        // dans le dossier privé de l'application, pas dans la galerie publique (voir getCaptureDirectory)
        File file = new File(fonctionUserPreferences.getCaptureDirectory(), fonctionIdUtil.generate(enumLength.idShort) + ".jpg");
        send_display_photo_release.setOnClickListener(v -> {
            // un enregistrement manqué ne part pas : le chemin envoyé désignerait un fichier absent
            if (!fonctionProtectedUser.save(file, imageEncode)) {
                fonctionSnackBarService.make(context, "Impossible d'enregistrer la photo", Snackbar.LENGTH_SHORT).show();
                return;
            }
            alertDialog.dismiss();
            camera.CameraAction(true, enumRefMedia.simpleImage, file);
        });

        icon = context.getResources().getDrawable(R.drawable.attach_file, null);
        icon.setBounds(0, 0, WandH, WandH);
        Button add_message_display_photo_release = layoutContentPopup.findViewById(R.id.add_message_display_photo_release);
        add_message_display_photo_release.setCompoundDrawables(null, null, icon, null);
        add_message_display_photo_release.setText(context.getResources().getText(R.string.Camera_prepare));
        add_message_display_photo_release.setOnClickListener(v -> {
            if (!fonctionProtectedUser.save(file, imageEncode)) {
                fonctionSnackBarService.make(context, "Impossible d'enregistrer la photo", Snackbar.LENGTH_SHORT).show();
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

        Objects.requireNonNull(alertDialog.getWindow()).getAttributes().windowAnimations = R.style.AnimationTheme; //style id
        alertDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        vi = (LayoutInflater) this.context.getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        assert vi != null;
        view = vi.inflate(R.layout.content_block_display_video_camera_release, null);
        layoutContentPopup = view.findViewById(R.id.layouts_display_video_release);

        fonctionUserPreferences.ApplyThemeForView(layoutContentPopup, -1);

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
        send_display_video_release.setText(context.getResources().getText(R.string.Camera_send));
        send_display_video_release.setOnClickListener(v -> {
            dialog.dismiss();
            camera.CameraAction(true, enumRefMedia.simpleVideo, mediaFile);
        });

        icon = null;
        icon = context.getResources().getDrawable(R.drawable.attach_file, null);
        icon.setBounds(0, 0, WandH, WandH);
        Button add_message_display_video_release = layoutContentPopup.findViewById(R.id.add_message_display_video_release);
        add_message_display_video_release.setCompoundDrawables(null, null, icon, null);
        add_message_display_video_release.setText(context.getResources().getText(R.string.Camera_prepare));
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

        LinearLayout parentLayout = customView.findViewById(R.id.LayoutColor);
        ImageView triangle = customView.findViewById(R.id.triangleColor);
        RecyclerView gallery = parentLayout.findViewById(R.id.recyclerViewColor);

        fonctionUserPreferences.ApplyThemeForView(triangle, 1);
        fonctionUserPreferences.ApplyThemeForView(parentLayout, 1);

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
        alertDialog = CreateDialogForPopupType(R.style.AnimationTheme, android.graphics.Color.TRANSPARENT, R.drawable.info, R.color.color_Cyan_Light, titre_value, finish, true);
        viewotherlayout = vi.inflate(R.layout.content_block_text, layoutContentPopup, false);
        message = viewotherlayout.findViewById(R.id.message_popup);
        message.setText(message_value);
        layoutContentPopup.addView(viewotherlayout);
        alertDialog.setView(view);
        return alertDialog;
    }

    /**
     * Popup info alert dialog.
     *
     * @param titre_value   the titre value
     * @param message_value the message value
     * @param finish        the finish
     * @return the alert dialog
     */
    public AlertDialog popupInfo(String titre_value, String message_value, final boolean finish) {
        alertDialog = CreateDialogForPopupType(R.style.AnimationTheme, android.graphics.Color.TRANSPARENT, R.drawable.info, R.color.color_Cyan_Light, titre_value, finish, true);
        viewotherlayout = vi.inflate(R.layout.content_block_text, layoutContentPopup, false);
        message = viewotherlayout.findViewById(R.id.message_popup);
        message.setText(message_value);
        layoutContentPopup.addView(viewotherlayout);
        alertDialog.setView(view);
        return alertDialog;
    }

    /**
     * Popup group first action.
     *
     * @param group          the group
     * @param adapterGroupT8 the adapter group t 8
     * @param positionItem   the position item
     * @param displayError   the display error
     */
    public void PopupGroupFirstAction(@NonNull modelGroup group,
                                      adapterGroupT8 adapterGroupT8,
                                      int positionItem,
                                      fonctionSecureDataForSQL.displayError displayError) {

        int titre_value;
        String message_value;
        titre_value = R.string.Quite_groupe_Title;
        message_value =
                context.getString(R.string.Quite_groupe_descriptif) + " " + group.getName() + " " + context.getString(R.string.Quite_groupe_descriptif_fin);

        alertDialog = CreateDialogForPopupType(R.style.AnimationTheme,
                android.graphics.Color.TRANSPARENT, R.drawable.info, R.color.color_Cyan_Light, titre_value, null, true);
        viewotherlayout = vi.inflate(R.layout.content_block_back, layoutContentPopup, false);

        button_yes = viewotherlayout.findViewById(R.id.buttonExit);
        button_yes.setText(context.getResources().getText(R.string.yes));

        button_no = viewotherlayout.findViewById(R.id.button_no);
        button_no.setText(context.getResources().getText(R.string.no));

        message = viewotherlayout.findViewById(R.id.text_explication);
        message.setTextColor(context.getResources().getColor(R.color.color_Blue_Grey_var_3, null));
        message.setText(message_value);
        // Le corps de ce bouton était commenté : l'utilisateur confirmait qu'il voulait quitter le
        // groupe, et rien ne se passait. Le départ existe dans T7, c'est le même point d'entrée
        // que visait le code mis de côté.
        button_yes.setOnClickListener(v -> {
            button_yes.setVisibility(View.GONE);

            t8Call.run(() -> t8Client.get(context).groups().leave(group.getIdGroup(),
                            fonctionUserPreferences.getIdUserCurrent(),
                            new Timestamp(System.currentTimeMillis()).getTime()),
                    new t8Call.onResult<String>() {

                        @Override
                        public void onSuccess(String code) {
                            if (adapterGroupT8 != null) adapterGroupT8.removeItem(positionItem);
                            alertDialog.cancel();
                        }

                        @Override
                        public void onFailure(@Nullable String raison) {
                            if (displayError != null) {
                                displayError.DisplayError(context.getString(R.string.error_text_url_server));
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

        alertDialog = CreateDialogForPopupType(R.style.AnimationTheme, android.graphics.Color.TRANSPARENT, R.drawable.info, R.color.color_Cyan_Light, titre_value, null, false);
        viewotherlayout = vi.inflate(R.layout.content_block_back, layoutContentPopup, false);

        button_yes = viewotherlayout.findViewById(R.id.buttonExit);
        button_yes.setText(context.getResources().getText(R.string.BackYesButton));

        button_no = viewotherlayout.findViewById(R.id.button_no);
        button_no.setText(context.getResources().getText(R.string.BackNoButton));

        message = viewotherlayout.findViewById(R.id.text_explication);
        message.setTextColor(context.getResources().getColor(R.color.color_Blue_Grey_var_3));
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
     * Popup error internet alert dialog.
     *
     * @param activity   the activity
     * @param text       the text
     * @param reload     the reload
     * @param contactDev the contact dev
     * @return the alert dialog
     */
    public AlertDialog PopupErrorInternet(@Nullable Activity activity, @NonNull ConcurrentHashMap<String, String> map,
                                          boolean contactDev) {
        alertDialog = CreateDialogForPopupType(R.style.AnimationTheme, android.graphics.Color.TRANSPARENT, R.drawable.report, R.color.color_Red_Light, R.string.error_title, true, true);
        viewotherlayout = vi.inflate(R.layout.content_block_list_error, layoutContentPopup, false);

        button_contactDev = viewotherlayout.findViewById(R.id.button_contactDev);
        RecyclerView messagelist = viewotherlayout.findViewById(R.id.text_reload);
        adapterListError listError = new adapterListError(activity);
        listError.addAll(map);
        messagelist.setAdapter(listError);
        messagelist.setLayoutManager(new LinearLayoutManager(activity));
        fonctionUserPreferences.ApplyThemeForView(messagelist, -1);
        Log.e("PopupErrorInternet", "PopupErrorInternet: ");
        if (contactDev) {
            button_contactDev.setText(R.string.item_menu_contac_dev);
            button_contactDev.setOnClickListener(v -> {
                alertDialog.cancel();
                if (activity == null) {
                    System.exit(0);
                } else {
                    activity.finish();
                }
                Intent intent = new Intent(context, activityFirst.class);
                context.startActivity(intent);
            });

        } else {
            button_contactDev.setVisibility(View.GONE);
        }

        layoutContentPopup.addView(viewotherlayout);
        alertDialog.setView(view);
        return alertDialog;
    }

    /**
     * Popup setting reload.
     *
     * @param activity        the activity
     * @param required_reload the required reload
     */
    public void popupSettingReload(@NonNull Activity activity, boolean required_reload) {

        alertDialog = CreateDialogForPopupType(R.style.AnimationTheme, android.graphics.Color.TRANSPARENT, R.drawable.device_information, R.color.color_Blue_Light, R.string.Setting_reload_Title, null, true);

        viewotherlayout = vi.inflate(R.layout.content_block_setting_reload, layoutContentPopup, false);
        button_reload = viewotherlayout.findViewById(R.id.button_reload);
        message = viewotherlayout.findViewById(R.id.text_reload);

        fonctionUserPreferences.ApplyThemeForView(message, -1);
        if (required_reload) {
            button_reload.setText(R.string.Setting_reload_Button_reload);
            message.setText(R.string.Setting_reload_Message_theme);
            close.setText(R.string.Setting_reload_Button_exit);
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
        } else {
            message.setText(R.string.Setting_reload_Message_liste);
            button_reload.setText(R.string.Setting_reload_Button_reload);
            close.setText(R.string.Setting_reload_Button_continute);
            close.setOnClickListener(v -> alertDialog.cancel());
            button_reload.setOnClickListener(v -> {
                alertDialog.cancel();
                Intent intent = new Intent(context, activityFirst.class);
                activity.startActivity(intent);
                activity.finishAffinity();
                activity.finishAndRemoveTask();
                activity.finish();
            });
        }
        layoutContentPopup.addView(viewotherlayout);
        alertDialog.setView(view);
        alertDialog.show();
    }

    /**
     * Display permission alert dialog.
     *
     * @param activity the activity
     * @param listener the listener
     * @return the alert dialog
     */
    public AlertDialog displayPermission(@NonNull Activity activity, View.OnClickListener listener) {
        alertDialog =
                CreateDialogForPopupType(R.style.AnimationTheme, android.graphics.Color.TRANSPARENT, R.drawable.info, R.color.color_Green, R.string.Permission_title, null, true);

        viewotherlayout = vi.inflate(R.layout.content_block_autorisation, layoutContentPopup, false);

        message = viewotherlayout.findViewById(R.id.MessagePermissionTitle);
        message.setText(R.string.Permission_message);

        label_camera = viewotherlayout.findViewById(R.id.label_permission_camera);
        label_camera.setText(R.string.Permission_camera);
        fonctionUserPreferences.ApplyThemeForView(label_camera, -1);
        fonctionUserPreferences.ApplyThemeForView(viewotherlayout.findViewById(R.id.layout_central_autorisation), -1);

        label_external_storage = viewotherlayout.findViewById(R.id.label_permission_storage_externe);
        label_external_storage.setText(R.string.Permission_external_storage);
        fonctionUserPreferences.ApplyThemeForView(label_external_storage, -1);

        button_no = viewotherlayout.findViewById(R.id.button_denied_permission);
        button_no.setText(R.string.Permission_denied);
        button_no.setOnClickListener(v -> {
            alertDialog.cancel();
            activity.finishAffinity();
            activity.finishAndRemoveTask();
            activity.finish();
            System.exit(0);
        });
        button_yes = viewotherlayout.findViewById(R.id.button_validation_permission);
        button_yes.setText(R.string.Permission_reload);
        button_yes.setOnClickListener(listener);

        layoutContentPopup.addView(viewotherlayout);
        alertDialog.setView(view);
        if (!((Activity) context).isFinishing()) {
            alertDialog.show();
        }
        return alertDialog;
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

