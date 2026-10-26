package com.project_t48.t8.adapter;

import static android.view.View.GONE;
import static com.project_t48.t8.model.modelCommonWs.getUserService;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;
import android.widget.ToggleButton;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.fragment.app.Fragment;

import com.project_t48.t8.R;
import com.projectt48.T6.enums.enumRefUserUpdate;
import com.project_t48.t8.fonction.fonctionDate;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.profile.ModifyUserPopup;
import com.projectt48.T6.model.modelUserExtra;
import com.projectt48.T6.model.modelUserUpdate;
import com.projectt48.T6.model.modelUserWs;



/**
 * The type Adapter inflater fragment resume user.
 */
public class adapterInflaterFragmentResumeUser extends Fragment {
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
    private ModifyUserPopup modifyPopup;
    /**
     * Les vues de l'onglet Compte : la signature, le nom et la lecture des contenus signalés.
     */
    @Nullable
    private TextView signature, nom;
    @Nullable
    private ToggleButton read_13_circle;
    /**
     * The Selected.
     */
    @Nullable
    private String selected;
    private ConstraintLayout layout;

    private View rootView;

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
        rootView = inflater.inflate(R.layout.inflater_compte_user, container, false);
        showUser();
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
        if (modifyPopup != null) {
            modifyPopup.dismiss();
            modifyPopup = null;
        }
        nom = null;
        signature = null;
        read_13_circle = null;
        layout = null;
        rootView = null;
    }

    /**
     * Applique au profil affiché la modification que le serveur vient de confirmer, et ferme la
     * fenêtre de modification si elle est ouverte. Sans effet quand la vue est détruite : l'onglet se
     * remplit de nouveau à son prochain affichage.
     *
     * <p>Appelée par {@link adapterResumeUser#modifyUser} sur chacune des pages du profil ; seule la page
     * Compte est de cette classe.
     *
     * @param userUpdate la modification confirmée
     */
    public void userUpdate(@NonNull modelUserUpdate userUpdate) {
        if (modifyPopup != null) modifyPopup.dismiss();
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

        label_date_naissance.setText(rootView.getResources().getString(R.string.bienvenue_date_naissance));
        label_date_inscription.setText(rootView.getResources().getString(R.string.bienvenue_date_inscription));

        // le profil et les infos du compte peuvent ne pas être arrivés : l'écran s'affiche vide plutôt que de planter
        final String idCurrent = fonctionUserPreferences.getIdUserCurrent();
        final modelUserWs user = getUserService(idCurrent);
        final modelUserExtra extra = fonctionUserPreferences.getUsersExtra(idCurrent);

        nom.setText(user != null ? user.getName() : "");
        // la fenêtre se pose à l'angle de la vue du compte
        final ModifyUserPopup popup = new ModifyUserPopup(layout);
        modifyPopup = popup;
        modifNom.setOnClickListener(v -> {
            final modelUserWs now = getUserService(idCurrent);
            popup.editText(enumRefUserUpdate.name, idCurrent, now != null ? now.getName() : "");
        });
        modifSignature.setOnClickListener(v -> {
            final modelUserWs now = getUserService(idCurrent);
            popup.editText(enumRefUserUpdate.signature, idCurrent, now != null ? now.getSignature() : "");
        });
        modifRead_13_circle.setOnClickListener(v -> {
            final modelUserExtra now = fonctionUserPreferences.getUsersExtra(idCurrent);
            popup.editCheck(enumRefUserUpdate.read13Circle, idCurrent, now != null && now.isRead13Circle());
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
}
