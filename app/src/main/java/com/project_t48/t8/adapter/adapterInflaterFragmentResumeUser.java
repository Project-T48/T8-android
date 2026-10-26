package com.project_t48.t8.adapter;

import static android.view.View.GONE;
import static com.project_t48.t8.model.modelCommonWs.getReportModelIdUser;
import static com.project_t48.t8.model.modelCommonWs.getUserService;
import static com.project_t48.t8.model.modelCommonWs.isReady;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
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
import android.widget.Toast;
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
import com.project_t48.t8.fonction.PointsText;
import com.project_t48.t8.interfaces.interfaceCircleAnimFinish;
import com.project_t48.t8.interfaces.interfaceNotifyCircleUserChange;
import com.projectt48.T6.model.modelCircle;
import com.projectt48.T6.model.modelUserExtra;
import com.projectt48.T6.model.modelUserUpdate;
import com.projectt48.T6.model.modelUserWs;
import com.project_t48.t8.webSocket.webSocketHiF;


import java.util.concurrent.TimeUnit;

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
     * La fenêtre qui modifie le nom, la signature ou la lecture des contenus signalés. Seul l'onglet
     * Compte l'ouvre.
     *
     * <p>Comme les vues ci-dessous, elle était statique, donc partagée par les trois onglets et gardée
     * après la destruction de l'activité (fuite de l'activité et de son thème ; après une rotation,
     * la mise à jour du profil écrivait dans des vues détruites). Chaque onglet a maintenant les
     * siennes ; la mise à jour du profil atteint l'onglet Compte par {@link adapterResumeUser}.
     */
    @Nullable
    private PopupWindow popupWindow;
    /**
     * Les vues de l'onglet Compte : la signature, le nom et la lecture des contenus signalés.
     */
    @Nullable
    private TextView signature, nom;
    @Nullable
    private ToggleButton read_13_circle;
    /**
     * Les vues de l'onglet Cercle : les points, les deux blocs d'avantages et le nom du cercle.
     */
    @Nullable
    private TextView point, avantage, legacyAvantage, circle;
    /**
     * The Selected.
     */
    @Nullable
    private String selected;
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
        final Bundle arguments = getArguments();
        selected = arguments != null ? arguments.getString(KEY_Select) : null;
    }

    /**
     * On create view view.
     *
     * @param inflater           the inflater
     * @param container          the container
     * @param savedInstanceState the saved instance state
     * @return the view
     */
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {

        if (CIRCLE.equals(selected)) {
            rootView = inflater.inflate(R.layout.inflater_circle_user_, container, false);
            showCircle();
        } else if (PURCHASE.equals(selected)) {
            rootView = inflater.inflate(R.layout.inflater_purchase_circle, container, false);
            // l'animation d'ouverture a besoin d'une vue attachée : elle part après l'affichage
            rootView.post(this::showPurchase);
        } else {
            rootView = inflater.inflate(R.layout.inflater_compte_user, container, false);
            showUser();
        }
        return rootView;
    }

    /**
     * Les vues de cet onglet, et la fenêtre de modification qu'il a ouverte, sont lâchées avec sa
     * vue : le fragment peut survivre à la vue (pile arrière, onglet hors écran) et ne doit retenir
     * ni l'activité ni une fenêtre détruite.
     */
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (popupWindow != null) {
            if (popupWindow.isShowing()) popupWindow.dismiss();
            popupWindow = null;
        }
        modifEditText = null;
        modifCheck = null;
        labelModif = null;
        buttonModif = null;
        nom = null;
        signature = null;
        read_13_circle = null;
        circle = null;
        avantage = null;
        legacyAvantage = null;
        point = null;
        layout = null;
        listCircle = null;
        rootView = null;
    }

    /**
     * Applique au profil affiché la modification que le serveur vient de confirmer, et ferme la
     * fenêtre de modification si elle est ouverte. Sans effet sur les vues d'un onglet qui n'en a pas
     * (Cercle, Achats) ou dont la vue est détruite : il se remplit de nouveau à son prochain affichage.
     *
     * <p>Appelée par {@link adapterResumeUser#modifyUser} sur chacune des pages du profil.
     *
     * @param userUpdate la modification confirmée
     */
    public void userUpdate(@NonNull modelUserUpdate userUpdate) {
        if (popupWindow != null && popupWindow.isShowing()) {
            popupWindow.dismiss();
        }
        if (userUpdate.getRefUpdate() == null) return;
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

        // le profil et les infos du compte peuvent ne pas être arrivés : l'écran s'affiche vide plutôt que de planter
        final String idCurrent = fonctionUserPreferences.getIdUserCurrent();
        final modelUserWs user = getUserService(idCurrent);
        final modelUserExtra extra = fonctionUserPreferences.getUsersExtra(idCurrent);

        nom.setText(user != null ? user.getName() : "");
        modifNom.setOnClickListener(v -> {
            final modelUserWs now = getUserService(idCurrent);
            modifEditText(createUserUpdate(enumRefUserUpdate.name, idCurrent), now != null ? now.getName() : "");
        });
        modifSignature.setOnClickListener(v -> {
            final modelUserWs now = getUserService(idCurrent);
            modifEditText(createUserUpdate(enumRefUserUpdate.signature, idCurrent), now != null ? now.getSignature() : "");
        });
        modifRead_13_circle.setOnClickListener(v -> {
            final modelUserExtra now = fonctionUserPreferences.getUsersExtra(idCurrent);
            modifCheck(createUserUpdate(enumRefUserUpdate.read13Circle, idCurrent), now != null && now.isRead13Circle());
        });
        identifiant.setText(extra != null ? extra.getEmail() : "");
        id_user.setText(idCurrent);
        signature.setText(user != null ? user.getSignature() : "");
        read_13_circle.setChecked(extra != null && extra.isRead13Circle());

        final Long birth = extra != null ? extra.getDateNaissance() : null;
        if (birth == null || birth < 1) {
            date_naissance.setVisibility(GONE);
            label_date_naissance.setVisibility(GONE);
        } else {
            new fonctionDate(getActivity()).DateDynamiqueForTexView(birth, date_naissance, false);
        }
        final Long registration = extra != null ? extra.getDateInscription() : null;
        if (registration != null) {
            new fonctionDate(getActivity()).DateDynamiqueForTexView(registration, date_inscription, false);
        }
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
        if (getContext() == null || layout == null) return;
        if (!isReady()) {
            // sans connexion prête l'envoi échouerait : la fenêtre de modification ne s'ouvre pas
            new fonctionT8Dialog(getContext()).popupInfo(getContext().getResources().getStringArray(R.array.errorServiceGlobal)[0], getContext().getResources().getStringArray(R.array.errorServiceGlobal)[2], false).show();
            return;
        }
        if (popupWindow == null || !popupWindow.isShowing()) modifUserCompte();
        if (!modifEditText.isShown()) modifEditText.setVisibility(View.VISIBLE);
        modifEditText.setText(oldValue);
        if (modifCheck.isShown()) modifCheck.setVisibility(View.GONE);
        if (userUpdate.getRefUpdate() == enumRefUserUpdate.name)
            labelModif.setText(getContext().getResources().getString(R.string.Change_name));
        else if (userUpdate.getRefUpdate() == enumRefUserUpdate.signature)
            labelModif.setText(getContext().getResources().getString(R.string.Change_signe));
        labelModif.setLabelFor(R.id.modifText);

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
        if (getContext() == null || layout == null) return;
        if (!isReady()) {
            new fonctionT8Dialog(getContext()).popupInfo(getContext().getResources().getStringArray(R.array.errorServiceGlobal)[0], getContext().getResources().getStringArray(R.array.errorServiceGlobal)[2], false).show();
            return;
        }

        if (popupWindow == null || !popupWindow.isShowing()) modifUserCompte();
        if (modifEditText.isShown()) modifEditText.setVisibility(View.GONE);
        if (!modifCheck.isShown()) modifCheck.setVisibility(View.VISIBLE);
        modifCheck.setChecked(oldValue);
        if (userUpdate.getRefUpdate() == enumRefUserUpdate.read13Circle)
            labelModif.setText(getContext().getResources().getString(R.string.Change_read13Circle));
        labelModif.setLabelFor(R.id.modifCheckbox);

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
        final Context context = getContext();
        if (context == null) return;
        // le contexte est lu ici : l'appel part sur un autre thread, où le fragment peut déjà être détaché
        final Context application = context.getApplicationContext();

        t8Call.run(() -> t8Client.get(application).users().updateProfile(
                        userUpdate.getIdUser(), userUpdate.getRefUpdate(), userUpdate.getValueUpdate()),
                new t8Call.onResult<String>() {
                    @Override
                    public void onSuccess(String resultUpdateUser) {
                        // le serveur nomme ce qu'il a refusé ; tout autre retour vaut acceptation, et
                        // seule celle-ci mérite d'être diffusée aux autres sessions
                        switch (resultUpdateUser) {
                            case "refNoExist":
                            case "userNoExist":
                            case "internal":
                                modifFailed(application);
                                return;
                            default:
                                break;
                        }
                        userUpdate.setKeyForUpdate(fonctionUserPreferences.getPrivateKeyUser().getKeyUpdate());
                        webSocketHiF.sendMsgUpdateUser(userUpdate);
                        if (popupWindow != null && popupWindow.isShowing()) popupWindow.dismiss();
                    }

                    @Override
                    public void onFailure(@Nullable String reason) {
                        modifFailed(application);
                    }
                });
    }

    /**
     * La modification n'est pas passée : la fenêtre reste ouverte pour un nouvel essai. Un toast, car
     * un Snackbar serait caché derrière cette fenêtre.
     */
    private static void modifFailed(@NonNull Context context) {
        Toast.makeText(context, R.string.error_text_inconnue, Toast.LENGTH_LONG).show();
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
        final Context context = getContext();
        final String idCurrent = fonctionUserPreferences.getIdUserCurrent();
        final fonctionCompilCircleRule rule = new fonctionCompilCircleRule(idCurrent, null);
        final modelCircle actual = rule.getActualCircle();
        // sans profil ni cercles reçus il n'y a rien à décrire (et les règles courante et ancienne lèvent
        // une exception sans cercle courant)
        if (context == null || !rule.isResolved() || actual == null) return resume;

        if (fonctionUser.checkReportUserActual(context, getReportModelIdUser(idCurrent), false)) {
            resume[0] += context.getString(R.string.user_circle_warning_13ème_debut) + " " + getReportModelIdUser(idCurrent).getNumberReport() + " " + context.getString(R.string.user_circle_warning_13ème_fin) + "\n";
        }

        fonctionFindCircleRuleCurrent circleRuleCurrent = new fonctionFindCircleRuleCurrent(idCurrent);
        fonctionFindCircleRuleLegacy circleRuleLegacy = new fonctionFindCircleRuleLegacy(idCurrent);

        if (rule.infoCircleWs(R.integer.IMAGE, false)) {
            if (circleRuleCurrent.getSizeRule() != 0)
                resume[0] += context.getString(R.string.user_circle_avantage_image_debut) + " " + circleRuleCurrent.getSizeRule() + " " + context.getString(R.string.user_circle_avantage_image_fin) + "\n";
            if (circleRuleLegacy.getSizeRule() != 0)
                resume[1] += context.getString(R.string.user_circle_avantage_image_debut) + " " + circleRuleLegacy.getSizeRule() + " " + context.getString(R.string.user_circle_avantage_image_fin) + "\n";
        }
        // la durée d'un média est en minutes (le texte l'annonce) alors que la règle est en millisecondes
        if (rule.infoCircleWs(R.integer.VIDEO, false)) {
            if (circleRuleCurrent.getTimeDisplayMessageRule() != 0)
                resume[0] += context.getString(R.string.user_circle_avantage_video_debut) + " " + TimeUnit.MILLISECONDS.toMinutes(circleRuleCurrent.getTimeDisplayMessageRule()) + " " + context.getString(R.string.user_circle_avantage_son_video_fin) + "\n";
            if (circleRuleLegacy.getTimeDisplayMessageRule() != 0)
                resume[1] += context.getString(R.string.user_circle_avantage_video_debut) + " " + TimeUnit.MILLISECONDS.toMinutes(circleRuleLegacy.getTimeDisplayMessageRule()) + " " + context.getString(R.string.user_circle_avantage_son_video_fin) + "\n";

        }
        if (rule.infoCircleWs(R.integer.SON, false)) {
            if (circleRuleCurrent.getTimeDisplayMessageRule() != 0)
                resume[0] += context.getString(R.string.user_circle_avantage_son_debut) + " " + TimeUnit.MILLISECONDS.toMinutes(circleRuleCurrent.getTimeDisplayMessageRule()) + " " + context.getString(R.string.user_circle_avantage_son_video_fin) + "\n";
            if (circleRuleLegacy.getTimeDisplayMessageRule() != 0)
                resume[1] += context.getString(R.string.user_circle_avantage_son_debut) + " " + TimeUnit.MILLISECONDS.toMinutes(circleRuleLegacy.getTimeDisplayMessageRule()) + " " + context.getString(R.string.user_circle_avantage_son_video_fin) + "\n";
        }
        if (circleRuleCurrent.getNumberRule() != 0)
            resume[0] += context.getString(R.string.user_circle_avantage_number) + " " + circleRuleCurrent.getNumberRule() + " " + context.getString(R.string.user_circle_avantage_number_suite) + "\n";
        if (circleRuleLegacy.getNumberRule() != 0)
            resume[1] += context.getString(R.string.user_circle_avantage_number) + " " + circleRuleLegacy.getNumberRule() + " " + context.getString(R.string.user_circle_avantage_number_suite) + "\n";

        if (circleRuleCurrent.getNumberUserConversRule() != 0)
            resume[0] += context.getString(R.string.user_circle_avantage_nb_user) + " " + circleRuleCurrent.getNumberUserConversRule() + " " + context.getString(R.string.user_circle_avantage_nb_user_suite) + "\n";
        if (circleRuleLegacy.getNumberUserConversRule() != 0)
            resume[1] += context.getString(R.string.user_circle_avantage_nb_user) + " " + circleRuleLegacy.getNumberUserConversRule() + " " + context.getString(R.string.user_circle_avantage_nb_user_suite) + "\n";

        if (circleRuleCurrent.getTimeDisplayMessageRule() != 0)
            resume[0] += context.getString(R.string.user_circle_avantage_time_display) + " " + TimeUnit.MILLISECONDS.toHours(circleRuleCurrent.getTimeDisplayMessageRule()) + " " + context.getString(R.string.user_circle_avantage_time_hours) + "\n";
        if (circleRuleLegacy.getTimeDisplayMessageRule() != 0)
            resume[1] += context.getString(R.string.user_circle_avantage_time_display) + " " + TimeUnit.MILLISECONDS.toHours(circleRuleLegacy.getTimeDisplayMessageRule()) + " " + context.getString(R.string.user_circle_avantage_time_hours) + "\n";

        resume[2] = actual.getName() != null ? actual.getName() : "";
        return resume;
    }

    /**
     * Remplit l'écran Cercle (nom, avantages, points) : le même remplissage sert à l'ouverture et à
     * chaque changement de cercle. Les deux blocs d'avantages sont remontrés avant d'être éventuellement
     * masqués, puisqu'un nouvel achat peut en faire apparaître un.
     */
    private void bindCircleTexts(@Nullable TextView labelAvantage, @Nullable TextView labelLegacyAvantage) {
        if (circle == null || avantage == null || legacyAvantage == null || point == null) return;
        String[] rules = compilRuleCircle();
        circle.setText(rules[2]);
        if (rules[0].isEmpty()) {
            if (labelAvantage != null) labelAvantage.setText(R.string.Bienvenue_avantage_none);
            avantage.setVisibility(GONE);
        } else {
            if (labelAvantage != null) labelAvantage.setText(R.string.Bienvenue_avantage);
            avantage.setVisibility(View.VISIBLE);
            avantage.setText(rules[0]);
        }
        if (rules[1].isEmpty()) {
            if (labelLegacyAvantage != null) labelLegacyAvantage.setText(R.string.Bienvenue_avantage_none);
            legacyAvantage.setVisibility(GONE);
        } else {
            if (labelLegacyAvantage != null) labelLegacyAvantage.setText(R.string.Bienvenue_avantage);
            legacyAvantage.setVisibility(View.VISIBLE);
            legacyAvantage.setText(rules[1]);
        }

        point.setText(PointsText.format(point.getResources(), fonctionUserPreferences.getPoints()));
    }

    private void showCircle() {
        layout = rootView.findViewById(R.id.layout_circle);
        TextView label_avantage = rootView.findViewById(R.id.label_avantage_circle);
        TextView labelLegacyAvantage = rootView.findViewById(R.id.label_avantage_legacy_circle);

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
        bindCircleTexts(label_avantage, labelLegacyAvantage);
    }

    /**
     * Show purchase.
     */
    private void showPurchase() {
        // la vue peut avoir été détruite entre la demande et l'exécution
        if (rootView == null || getActivity() == null) return;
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

        adapterPurchaseCircleUser purchaseCircleUser = new adapterPurchaseCircleUser(getActivity(), listCircle, this::notifyCircleChange);
        listCircle.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        fonctionUserPreferences.ApplyThemeForView(listCircle, -1);
        listCircle.setAdapter(purchaseCircleUser);
        final RecyclerView list = listCircle;
        new fonctionModificationInterface(getContext(), getActivity()).playCircleAnimation(list, list.getBackground(), null, false, true, new interfaceCircleAnimFinish() {
            @Override
            public void animateFinish() {
                list.setVisibility(View.VISIBLE);
            }
        });
    }

    /**
     * Remet à jour l'affichage du cercle de cet onglet. Sans effet sur un onglet qui n'est pas le
     * Cercle, ou dont la vue n'existe pas.
     *
     * <p>L'onglet Achats enregistre ce rappel auprès de son adaptateur, mais celui-ci ne l'appelle
     * jamais (AD-143). Quand il le fera, c'est l'onglet Cercle qu'il faudra atteindre — par un état
     * partagé du profil plutôt que par une vue — car l'instance Achats n'a pas les vues du Cercle :
     * ses champs sont vides, et le rappel qu'elle enregistre ne fait donc rien. C'est le comportement
     * d'aujourd'hui, où le rappel n'a jamais lieu.
     */
    @Override
    public void notifyCircleChange() {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            // les libellés sont retrouvés à côté du nom du cercle, et rien ne se passe tant que l'onglet
            // n'est pas affiché
            if (circle == null || !(circle.getParent() instanceof View)) return;
            final View host = (View) circle.getParent();
            bindCircleTexts(host.findViewById(R.id.label_avantage_circle), host.findViewById(R.id.label_avantage_legacy_circle));
        });

    }
}
