package com.project_t48.t8.adapter;

import static android.view.View.GONE;
import static com.project_t48.t8.model.modelCommonWs.getReportModelIdUser;
import static com.project_t48.t8.model.modelCommonWs.getUserService;
import static com.project_t48.t8.model.modelCommonWs.isReady;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.PopupWindow;
import android.widget.TextView;
import android.widget.ToggleButton;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.projectt48.T6.enums.enumRefUserUpdate;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionCompilCircleRule;
import com.project_t48.t8.fonction.fonctionDate;
import com.project_t48.t8.fonction.fonctionFindCircleRuleCurrent;
import com.project_t48.t8.fonction.fonctionFindCircleRuleLegacy;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUser;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.interfaces.interfaceCircleAnimFinish;
import com.project_t48.t8.interfaces.interfaceNotifyCircleUserChange;
import com.projectt48.T6.model.modelUserUpdate;
import com.project_t48.t8.webSocket.webSocketHiF;

import org.jetbrains.annotations.NotNull;

import java.text.MessageFormat;

/**
 * The type Adapter inflater fragment resume user.
 */
public class adapterInflaterFragmentResumeUser extends Fragment implements interfaceNotifyCircleUserChange {
    /**
     * The constant USER.
     */
    private final static String
            CIRCLE = "Circle";
    private final static String
            PURCHASE = "Purchase";
    /**
     * The constant KEY_Select.
     */
    private static final String KEY_Select = "Selected";
    /**
     * The constant KEY_User.
     */
    private static final String KEY_User = "UserArrayList";
    /**
     * The constant KEY_Circle.
     */
    private static final String KEY_Circle = "CircleArrayList";
/**
 * The constant dialogModif.
 */
    /**
     * The constant popupWindow.
     */
    private static PopupWindow popupWindow;
    /**
     * The constant signature.
     */
    @SuppressLint("StaticFieldLeak")
    private static TextView signature, /**
     * The Nom.
     */
    nom, /**
     * The Point.
     */
    point, /**
     * The Avantage.
     */
    avantage, legacyAvantage, /**
     * The Circle.
     */
    circle;
    /**
     * The constant read_13_circle.
     */
    @SuppressLint("StaticFieldLeak")
    private static ToggleButton read_13_circle;
    /**
     * The Selected.
     */
    @Nullable
    private String selected;
    private TextView label_avantage, labelLegacyAvantage;

    private ConstraintLayout layout;

    private View rootView;

    private RecyclerView listCircle;

    private EditText modifEditText;

    private TextView labelModif;
    /**
     * The Modif check.
     */
    private CheckBox modifCheck;
    /**
     * The Button modif.
     */
    private Button buttonModif;

    /**
     * Custom instance adapter inflater fragment resume user.
     *
     * @param id the id
     * @return the adapter inflater fragment resume user
     */
    @NonNull
    public static adapterInflaterFragmentResumeUser CustomInstance(String id) {
        adapterInflaterFragmentResumeUser adapterInflaterFragmentResumeUser = new adapterInflaterFragmentResumeUser();
        Bundle bdl = new Bundle(3);
        bdl.putString(KEY_Select, id);
        adapterInflaterFragmentResumeUser.setArguments(bdl);
        return adapterInflaterFragmentResumeUser;
    }

    /**
     * On create.
     *
     * @param savedInstanceState the saved instance state
     */
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        assert getArguments() != null;
        selected = getArguments().getString(KEY_Select);
    }

    /**
     * On create view view.
     *
     * @param inflater           the inflater
     * @param container          the container
     * @param savedInstanceState the saved instance state
     * @return the view
     */
    public View onCreateView(@NotNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        switch (selected) {
            case CIRCLE:
                rootView = inflater.inflate(R.layout.inflater_circle_user_, container, false);
                new Thread(this::showCircle).start();
                break;
            case PURCHASE:
                rootView = inflater.inflate(R.layout.inflater_purchase_circle, container, false);
                new Thread(this::showPurchase).start();
                break;
            default:
                rootView = inflater.inflate(R.layout.inflater_compte_user, container, false);
                showUser();
                break;
        }
        return rootView;
    }

    /**
     * User update.
     *
     * @param userUpdate the user update
     */
    public void userUpdate(@NonNull modelUserUpdate userUpdate) {
        if (popupWindow != null && popupWindow.isShowing()) {
            Log.e("userUpdate", "userUpdate: 1");

            popupWindow.dismiss();
        }
        switch (userUpdate.getRefUpdate()) {
            case name:
                if (nom != null) {
                    nom.setText(userUpdate.getValueUpdate());
                }
                break;
            case signature:
                if (signature != null) {
                    signature.setText(userUpdate.getValueUpdate());
                }
                break;
            case read13Circle:
                if (read_13_circle != null) {
                    read_13_circle.setChecked(Boolean.parseBoolean(userUpdate.getValueUpdate()));
                }
                break;
        }
    }

    /**
     * Show user.
     */
    private void showUser() {

        layout = rootView.findViewById(R.id.layout_user);
        fonctionUserPreferences.ApplyThemeForView(layout, -1);
        fonctionUserPreferences.ApplyThemeForCardView(rootView.findViewById(R.id.cardView_item_service), -1);
        TextView label_date_naissance = rootView.findViewById(R.id.date_naissance_label);
        TextView label_date_inscription = rootView.findViewById(R.id.Date_Inscription_label);
        TextView label_read_13_circle = rootView.findViewById(R.id.Read_13_circle_label);

        label_avantage = rootView.findViewById(R.id.label_avantage_circle);

        TextView id_user = rootView.findViewById(R.id.id_user);
        TextView date_inscription = rootView.findViewById(R.id.Date_Inscription);
        signature = rootView.findViewById(R.id.Signature);

        ImageButton modifNom = rootView.findViewById(R.id.modifName);
        ImageButton modifSignature = rootView.findViewById(R.id.modifSignature);
        ImageButton modifRead_13_circle = rootView.findViewById(R.id.modifRead_13_circle);

        nom = rootView.findViewById(R.id.Name_user);
        TextView identifiant = rootView.findViewById(R.id.identifiant_user);
        TextView date_naissance = rootView.findViewById(R.id.date_naissance);
        read_13_circle = rootView.findViewById(R.id.Read_13_circle);
        read_13_circle.setClickable(false);

        fonctionUserPreferences.ApplyThemeForView(nom, -1);
        fonctionUserPreferences.ApplyThemeForView(identifiant, -1);
        fonctionUserPreferences.ApplyThemeForView(id_user, -1);
        fonctionUserPreferences.ApplyThemeForView(date_naissance, -1);
        fonctionUserPreferences.ApplyThemeForView(date_inscription, -1);
        fonctionUserPreferences.ApplyThemeForView(signature, -1);
        fonctionUserPreferences.ApplyThemeForView(read_13_circle, -1);
        fonctionUserPreferences.ApplyThemeForView(modifNom, -1);
        fonctionUserPreferences.ApplyThemeForView(modifSignature, -1);
        fonctionUserPreferences.ApplyThemeForView(modifRead_13_circle, -1);

        label_date_naissance.setText(rootView.getResources().getString(R.string.Bienvenue_DateNaissance));
        label_date_inscription.setText(rootView.getResources().getString(R.string.Bienvenue_DateInscription));
        label_read_13_circle.setText(rootView.getResources().getString(R.string.Bienvenue_Read13Circle));

        nom.setText(getUserService(fonctionUserPreferences.getIdUserCurrent()).getName());
        modifNom.setOnClickListener(v -> {

            modifEditText(createUserUpdate(enumRefUserUpdate.name, fonctionUserPreferences.getIdUserCurrent()), getUserService(fonctionUserPreferences.getIdUserCurrent()).getName());
        });
        modifSignature.setOnClickListener(v -> modifEditText(createUserUpdate(enumRefUserUpdate.signature, fonctionUserPreferences.getIdUserCurrent()), getUserService(fonctionUserPreferences.getIdUserCurrent()).getSignature()));
        modifRead_13_circle.setOnClickListener(v -> {

            modifCheck(createUserUpdate(enumRefUserUpdate.read13Circle, fonctionUserPreferences.getIdUserCurrent()), fonctionUserPreferences.getUsersExtra(fonctionUserPreferences.getIdUserCurrent()).isRead13Circle());
        });
        identifiant.setText(fonctionUserPreferences.getUsersExtra(fonctionUserPreferences.getIdUserCurrent()).getEmail());
        id_user.setText(fonctionUserPreferences.getIdUserCurrent());
        signature.setText(getUserService(fonctionUserPreferences.getIdUserCurrent()).getSignature());
        read_13_circle.setChecked(fonctionUserPreferences.getUsersExtra(fonctionUserPreferences.getIdUserCurrent()).isRead13Circle());

        if (fonctionUserPreferences.getUsersExtra(fonctionUserPreferences.getIdUserCurrent()).getDateNaissance() < 1) {
            date_naissance.setVisibility(GONE);
            label_date_naissance.setVisibility(GONE);
        } else {
            new fonctionDate(getActivity()).DateDynamiqueForTexView(fonctionUserPreferences.getUsersExtra(fonctionUserPreferences.getIdUserCurrent()).getDateNaissance(), date_naissance, false);
        }
        new fonctionDate(getActivity()).DateDynamiqueForTexView(fonctionUserPreferences.getUsersExtra(fonctionUserPreferences.getIdUserCurrent()).getDateInscription(), date_inscription, false);
    }


    @NonNull
    private modelUserUpdate createUserUpdate(enumRefUserUpdate userUpdate, String id_user) {
        modelUserUpdate user = new modelUserUpdate();
        user.setIdUser(id_user);
        user.setRefUpdate(userUpdate);

        return user;
    }

    /**
     * Modif edit text.
     *
     * @param userUpdate the user update
     * @param oldValue   the old value
     */
    private void modifEditText(@NonNull modelUserUpdate userUpdate, String oldValue) {
        if (!isReady()) {
            new fonctionT8Dialog(getContext()).popupInfo(getContext().getResources().getStringArray(R.array.errorServiceGlobal)[0], getContext().getResources().getStringArray(R.array.errorServiceGlobal)[2], false).show();
        }
        if (popupWindow == null || !popupWindow.isShowing()) modifUserCompte();
        if (!modifEditText.isShown()) modifEditText.setVisibility(View.VISIBLE);
        modifEditText.setText(oldValue);
        if (modifCheck.isShown()) modifCheck.setVisibility(View.GONE);
        if (userUpdate.getRefUpdate() == enumRefUserUpdate.name)
            labelModif.setText(getContext().getResources().getString(R.string.Change_name));
        else if (userUpdate.getRefUpdate() == enumRefUserUpdate.signature)
            labelModif.setText(getContext().getResources().getString(R.string.Change_signe));

        buttonModif.setText(getContext().getResources().getString(R.string.button_submit));

        buttonModif.setOnClickListener(v -> {
            userUpdate.setValueUpdate(modifEditText.getText().toString());
            sendModif(userUpdate);
        });
    }

    /**
     * Modif check.
     *
     * @param userUpdate the user update
     * @param oldValue   the old value
     */
    private void modifCheck(@NonNull modelUserUpdate userUpdate, boolean oldValue) {
        if (!isReady()) {
            new fonctionT8Dialog(getContext()).popupInfo(getContext().getResources().getStringArray(R.array.errorServiceGlobal)[0], getContext().getResources().getStringArray(R.array.errorServiceGlobal)[2], false).show();
        }

        if (popupWindow == null || !popupWindow.isShowing()) modifUserCompte();
        if (modifEditText.isShown()) modifEditText.setVisibility(View.GONE);
        if (!modifCheck.isShown()) modifCheck.setVisibility(View.VISIBLE);
        modifCheck.setChecked(oldValue);
        if (userUpdate.getRefUpdate() == enumRefUserUpdate.read13Circle)
            labelModif.setText(getContext().getResources().getString(R.string.Change_read13Circle));

        buttonModif.setText(getContext().getResources().getString(R.string.button_submit));
        buttonModif.setOnClickListener(v -> {
            userUpdate.setValueUpdate(String.valueOf(modifCheck.isChecked()));
            sendModif(userUpdate);
        });
    }

    /**
     * Send modif.
     *
     * @param userUpdate the user update
     */
    private void sendModif(@NonNull modelUserUpdate userUpdate) {

        t8Call.run(() -> t8Client.get(getContext()).users().updateProfile(
                        userUpdate.getIdUser(), userUpdate.getRefUpdate(), userUpdate.getValueUpdate()),
                resultUpdateUser -> {
                    userUpdate.setKeyForUpdate(fonctionUserPreferences.getPrivateKeyUser().getKeyUpdate());

                    // le serveur nomme ce qu'il a refusé ; tout autre retour vaut acceptation, et
                    // seule celle-ci mérite d'être diffusée aux autres sessions
                    switch (resultUpdateUser) {
                        case "refNoExist":
                        case "userNoExist":
                        case "internal":
                            break;
                        default:
                            webSocketHiF.sendMsgUpdateUser(userUpdate);
                            break;
                    }
                });
    }

    /**
     * Modif user compte.
     */
    private void modifUserCompte() {
        LayoutInflater layoutInflater = (LayoutInflater) getContext().getSystemService(Context.LAYOUT_INFLATER_SERVICE);
        assert layoutInflater != null;
        View customView = layoutInflater.inflate(R.layout.content_block_modif_user, null);
        popupWindow = new PopupWindow(customView, WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT);
        popupWindow.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popupWindow.setOutsideTouchable(true);
        popupWindow.setFocusable(true);

        labelModif = customView.findViewById(R.id.labelModifView);
        modifCheck = customView.findViewById(R.id.modifCheckbox);
        modifEditText = customView.findViewById(R.id.modifText);
        buttonModif = customView.findViewById(R.id.buttonModif);

        modifCheck.setVisibility(GONE);
        modifEditText.setVisibility(GONE);
        fonctionUserPreferences.ApplyThemeForView(customView.findViewById(R.id.layoutBackgroundChangeNormalUser), -1);
        popupWindow.showAtLocation(layout, 51, fonctionModificationInterface.locateView(layout).left, fonctionModificationInterface.locateView(layout).top);
    }

    private String[] compilRuleCircle() {
        String[] resume = new String[3];
        resume[0] = "";
        resume[1] = "";
        resume[2] = "";
        if (fonctionUser.checkReportUserActual(getContext(), getReportModelIdUser(fonctionUserPreferences.getIdUserCurrent()), false)) {
            resume[0] += getContext().getString(R.string.user_circle_warning_13ème_debut) + " " + getReportModelIdUser(fonctionUserPreferences.getIdUserCurrent()).getNumberReport() + " " + getContext().getString(R.string.user_circle_warning_13ème_fin) + "\n";
        }

        fonctionCompilCircleRule rule = new fonctionCompilCircleRule(fonctionUserPreferences.getIdUserCurrent(), null);

        fonctionFindCircleRuleCurrent circleRuleCurrent = new fonctionFindCircleRuleCurrent(fonctionUserPreferences.getIdUserCurrent());
        fonctionFindCircleRuleLegacy circleRuleLegacy = new fonctionFindCircleRuleLegacy(fonctionUserPreferences.getIdUserCurrent());

        if (rule.infoCircleWs(R.integer.IMAGE, false)) {
            if (circleRuleCurrent.getSizeRule() != 0)
                resume[0] += getContext().getString(R.string.user_circle_avantage_image_debut) + " " + circleRuleCurrent.getSizeRule() + " " + getContext().getString(R.string.user_circle_avantage_image_fin) + "\n";
            if (circleRuleLegacy.getSizeRule() != 0)
                resume[1] += getContext().getString(R.string.user_circle_avantage_image_debut) + " " + circleRuleLegacy.getSizeRule() + " " + getContext().getString(R.string.user_circle_avantage_image_fin) + "\n";
        }
        if (rule.infoCircleWs(R.integer.VIDEO, false)) {
            if (circleRuleCurrent.getTimeDisplayMessageRule() != 0)
                resume[0] += getContext().getString(R.string.user_circle_avantage_video_debut) + " " + circleRuleCurrent.getTimeDisplayMessageRule() / 3600000 + " " + getContext().getString(R.string.user_circle_avantage_son_video_fin) + "\n";
            if (circleRuleLegacy.getTimeDisplayMessageRule() != 0)
                resume[1] += getContext().getString(R.string.user_circle_avantage_video_debut) + " " + circleRuleLegacy.getTimeDisplayMessageRule() / 3600000 + " " + getContext().getString(R.string.user_circle_avantage_son_video_fin) + "\n";

        }
        if (rule.infoCircleWs(R.integer.SON, false)) {
            if (circleRuleCurrent.getTimeDisplayMessageRule() != 0)
                resume[0] += getContext().getString(R.string.user_circle_avantage_son_debut) + " " + circleRuleCurrent.getTimeDisplayMessageRule() / 3600000 + " " + getContext().getString(R.string.user_circle_avantage_son_video_fin) + "\n";
            if (circleRuleLegacy.getTimeDisplayMessageRule() != 0)
                resume[1] += getContext().getString(R.string.user_circle_avantage_son_debut) + " " + circleRuleLegacy.getTimeDisplayMessageRule() / 3600000 + " " + getContext().getString(R.string.user_circle_avantage_son_video_fin) + "\n";
        }
        if (circleRuleCurrent.getNumberRule() != 0)
            resume[0] += getContext().getString(R.string.user_circle_avantage_number) + " " + circleRuleCurrent.getNumberRule() + " " + getContext().getString(R.string.user_circle_avantage_number_suite) + "\n";
        if (circleRuleLegacy.getNumberRule() != 0)
            resume[1] += getContext().getString(R.string.user_circle_avantage_number) + " " + circleRuleLegacy.getNumberRule() + " " + getContext().getString(R.string.user_circle_avantage_number_suite) + "\n";

        if (circleRuleCurrent.getNumberUserConversRule() != 0)
            resume[0] += getContext().getString(R.string.user_circle_avantage_nb_user) + " " + circleRuleCurrent.getNumberUserConversRule() + " " + getContext().getString(R.string.user_circle_avantage_nb_user_suite) + "\n";
        if (circleRuleLegacy.getNumberUserConversRule() != 0)
            resume[1] += getContext().getString(R.string.user_circle_avantage_nb_user) + " " + circleRuleLegacy.getNumberUserConversRule() + " " + getContext().getString(R.string.user_circle_avantage_nb_user_suite) + "\n";

        if (circleRuleCurrent.getTimeDisplayMessageRule() != 0)
            resume[0] += getContext().getString(R.string.user_circle_avantage_time_display) + " " + circleRuleCurrent.getTimeDisplayMessageRule() / 3600000 + " " + getContext().getString(R.string.user_circle_avantage_time_hours) + "\n";
        if (circleRuleLegacy.getTimeDisplayMessageRule() != 0)
            resume[1] += getContext().getString(R.string.user_circle_avantage_time_display) + " " + circleRuleLegacy.getTimeDisplayMessageRule() / 3600000 + " " + getContext().getString(R.string.user_circle_avantage_time_hours) + "\n";

        resume[2] = rule.getActualCircle().getName();
        return resume;
    }

    private void showCircle() {

        fonctionCallHandlerSecure.runOnUiThread(() -> {
            layout = rootView.findViewById(R.id.layout_circle);
            label_avantage = rootView.findViewById(R.id.label_avantage_circle);
            labelLegacyAvantage = rootView.findViewById(R.id.label_avantage_legacy_circle);

            circle = rootView.findViewById(R.id.name_of_circle);
            avantage = rootView.findViewById(R.id.avantage_circle);
            legacyAvantage = rootView.findViewById(R.id.avantage_legacy_circle);

            TextView labelBienvenue_circle = rootView.findViewById(R.id.label_info_circle_Bienvenue);
            point = rootView.findViewById(R.id.nb_point_user);

            fonctionUserPreferences.ApplyThemeForView(rootView.findViewById(R.id.cardView_item_service), -1);
            fonctionUserPreferences.ApplyThemeForView(layout, -1);
            fonctionUserPreferences.ApplyThemeForView(labelBienvenue_circle, -1);
            fonctionUserPreferences.ApplyThemeForView(circle, -1);
            fonctionUserPreferences.ApplyThemeForView(avantage, -1);
            fonctionUserPreferences.ApplyThemeForView(legacyAvantage, -1);
            fonctionUserPreferences.ApplyThemeForView(point, -1);

            labelBienvenue_circle.setText(R.string.Bienvenue_cercle);
            String[] rules = compilRuleCircle();
            circle.setText(rules[2]);
            if (rules[0].isEmpty()) {
                label_avantage.setText(R.string.Bienvenue_avantage_none);
                avantage.setVisibility(GONE);
            } else {
                label_avantage.setText(R.string.Bienvenue_avantage);
                avantage.setText(rules[0]);
            }
            if (rules[1].isEmpty()) {
                labelLegacyAvantage.setText(R.string.Bienvenue_avantage_none);
                legacyAvantage.setVisibility(GONE);
            } else {
                labelLegacyAvantage.setText(R.string.Bienvenue_avantage);
                legacyAvantage.setText(rules[1]);
            }

            point.setText(MessageFormat.format("Vous avez {0} point", fonctionUserPreferences.getPoints()));


        });
    }

    /**
     * Show purchase.
     */
    private void showPurchase() {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            LinearLayout layout = rootView.findViewById(R.id.layout_purchase);
            TextView label_name = rootView.findViewById(R.id.name_of_purchase_label);
            TextView labelBienvenue = rootView.findViewById(R.id.label_info_purchase_Bienvenue);
            listCircle = rootView.findViewById(R.id.purchaseAndItem);

            fonctionUserPreferences.ApplyThemeForView(rootView.findViewById(R.id.cardView_item_service), -1);
            fonctionUserPreferences.ApplyThemeForView(layout, -1);
            fonctionUserPreferences.ApplyThemeForView(labelBienvenue, -1);

            labelBienvenue.setText(R.string.Bienvenue_purchase);
            label_name.setText(R.string.Bienvenue_avantage_purchase);
            listCircle.setVisibility(GONE);

        });
        new Thread(() -> {
            fonctionCallHandlerSecure.runOnUiThread(() -> {
                adapterPurchaseCircleUser purchaseCircleUser = new adapterPurchaseCircleUser(getActivity(), listCircle, this::notifyCircleChange);
                listCircle.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
                fonctionUserPreferences.ApplyThemeForView(listCircle, -1);
                listCircle.setAdapter(purchaseCircleUser);
                new fonctionModificationInterface(getContext(), getActivity()).playCircleAnimation(listCircle, listCircle.getBackground(), null, false, true, new interfaceCircleAnimFinish() {
                    @Override
                    public void animateFinish() {
                        listCircle.setVisibility(View.VISIBLE);
                    }
                });

            });
        }).start();
    }

    /**
     * Notify circle change.
     */
    @Override
    public void notifyCircleChange() {
        fonctionCallHandlerSecure.runOnUiThread(() -> {

            String[] rules = compilRuleCircle();
            circle.setText(rules[2]);
            if (rules[0].isEmpty()) {
                label_avantage.setText(R.string.Bienvenue_avantage_none);
                avantage.setVisibility(GONE);
            } else {
                label_avantage.setText(R.string.Bienvenue_avantage);
                avantage.setText(rules[0]);
            }
            if (rules[1].isEmpty()) {
                labelLegacyAvantage.setText(R.string.Bienvenue_avantage_none);
                legacyAvantage.setVisibility(GONE);
            } else {
                labelLegacyAvantage.setText(R.string.Bienvenue_avantage);
                legacyAvantage.setText(rules[1]);
            }
            point.setText(MessageFormat.format("Vous avez {0} point", fonctionUserPreferences.getPoints()));

        });

    }
}