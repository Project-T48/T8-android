package com.project_t48.t8.fragment;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AnimationUtils;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Switch;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterPicker;
import com.project_t48.t8.adapter.adapterViewPagerConnectionCreationCompte;
import com.project_t48.t8.activity.activityFirst;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.fonctionDisposeProgressButton;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionPickerSelect;
import com.project_t48.t8.fonction.fonctionProtectedUser;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.projectt48.T6.model.modelCirclePurchase;
import com.projectt48.T6.model.modelMedia;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class fragmentCreateCompte extends Fragment implements fonctionPickerSelect.FonctionPickerResult {

    final Calendar myCalendar = Calendar.getInstance();
    /**
     * Le bouton de validation de l'activité hôte, relu à chaque reprise.
     */
    @Nullable
    private Button validation;
    private EditText identifiant_edit;
    private EditText nom_edit;
    private EditText password_edit, signature;
    private EditText verification_edit;
    private EditText date_edit;
    private ImageView photo_edit;
    private Switch switchRead_13_circle;
    private boolean read_13_cercle;
    private long DateNaissance;
    private modelCirclePurchase temposModel;
    private fonctionDisposeProgressButton disposeProgressButton;
    private ViewGroup rootView;
    @Nullable
    private modelMedia selected;

    /**
     * Constructeur sans argument : le FragmentManager recrée le fragment par réflexion après une rotation
     * ou un changement de thème.
     */
    public fragmentCreateCompte() {
    }

    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        rootView = (ViewGroup) inflater.inflate(R.layout.fragment_new_compte, container, false);

        TextView message = rootView.findViewById(R.id.message_inscription);
        message.setText(R.string.Inscription_message);

        TextView identifiant = rootView.findViewById(R.id.textidentifiant_inscription);
        identifiant.setText(R.string.Inscription_identifiant);

        TextView password = rootView.findViewById(R.id.text_password_inscription);
        password.setText(R.string.Inscription_mots_de_passe);

        TextView password_verification = rootView.findViewById(R.id.textpassword2);
        password_verification.setText(R.string.Inscription_verification_mots_de_passe);

        TextView nom = rootView.findViewById(R.id.textnom);
        nom.setText(R.string.Inscription_Nom);

        TextView photo = rootView.findViewById(R.id.text_photo);
        photo.setText(R.string.Inscription_Photo);
        TextView date = rootView.findViewById(R.id.text_date);
        date.setText(R.string.Inscription_Date);

        TextView text_signature = rootView.findViewById(R.id.text_signature);
        text_signature.setText(R.string.Inscription_Signature);

        TextView read_13_circle = rootView.findViewById(R.id.text_read_13_circle);
        read_13_circle.setText(R.string.Inscription_Read);

        identifiant_edit = rootView.findViewById(R.id.identifiant_inscription);

        password_edit = rootView.findViewById(R.id.pasword_inscription);

        verification_edit = rootView.findViewById(R.id.pasword2);

        nom_edit = rootView.findViewById(R.id.nom);

        date_edit = rootView.findViewById(R.id.date);

        signature = rootView.findViewById(R.id.signature);

        switchRead_13_circle = rootView.findViewById(R.id.read_13_circle);

        photo_edit = rootView.findViewById(R.id.photo);

        DatePickerDialog.OnDateSetListener onDateSetListener = (view, year, month, day) -> {
            myCalendar.set(Calendar.YEAR, year);
            myCalendar.set(Calendar.MONTH, month);
            myCalendar.set(Calendar.DAY_OF_MONTH, day);

            String myFormat = "MM/dd/yy";
            SimpleDateFormat dateFormat = new SimpleDateFormat(myFormat, Locale.US);
            date_edit.setText(dateFormat.format(myCalendar.getTime()));
            DateNaissance = myCalendar.getTimeInMillis();

        };

        temposModel = new modelCirclePurchase();
        temposModel.setCircle(true);
        temposModel.setNumberExtraUser(true);
        temposModel.setSizeExtraUser(true);
        temposModel.setTimeDisplays(true);
        temposModel.setIdCircle("bN82j4Wi");

        return rootView;
    }

    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    }

    @Override
    public void onResume() {
        super.onResume();
        validation = adapterViewPagerConnectionCreationCompte.validationButtonOf(getActivity());
        if (validation == null) return;
        validation.setText(R.string.Inscription_validation);
        show(validation);
    }

    private void show(@NonNull Button validation) {
        disposeProgressButton = new fonctionDisposeProgressButton(getActivity(), validation, ContextCompat.getColor(getActivity(), R.color.color_White),
                10, 8, true);
        photo_edit.setOnClickListener(v -> {
            new fonctionModificationInterface(getContext(), getActivity()).ListenerPickerMedia(rootView.findViewById(R.id.include_media_picker),
                    null, false, false, this, R.color.color_Cyan_Light, true);

        });

        validation.setOnClickListener(v -> {
            disposeProgressButton.left();
            new fonctionModificationInterface(getContext(), getActivity()).ListenerPickerMedia(rootView.findViewById(R.id.include_media_picker), null,
                    false, false, this, R.color.color_Blue_Light, false);
            read_13_cercle = false;
            read_13_cercle = switchRead_13_circle.isChecked();

            if (identifiant_edit.getText().length() != 0
                    && fonctionProtectedUser.isValidEmailAddress(identifiant_edit.getText().toString())
                    && password_edit.getText().length() != 0
                    && password_edit.getText().length() >= 8
                    && verification_edit.getText().length() != 0
                    && verification_edit.getText().length() >= 8
                    && password_edit.getText().toString().equals(verification_edit.getText().toString())
                    && nom_edit.getText().length() != 0) {
                final String email = identifiant_edit.getText().toString();
                final String motDePasse = password_edit.getText().toString();
                final String confirmation = verification_edit.getText().toString();
                final String nom = nom_edit.getText().toString();
                final String signatureTexte = signature.getText().toString();

                // La vérification d'existence se faisait par un appel réseau bloquant, sur le fil
                // d'interface. Elle part maintenant en arrière-plan, et la création s'enchaîne
                // dans sa réponse.
                t8Call.run(() -> t8Client.get(getActivity()).accounts().emailTaken(email),
                        new t8Call.onResult<Boolean>() {

                            @Override
                            public void onSuccess(Boolean dejaPris) {
                                if (dejaPris) {
                                    erreurCompte(R.string.error_Compte_Exist);
                                    return;
                                }
                                creerCompte(email, motDePasse, confirmation, nom, signatureTexte);
                            }

                            @Override
                            public void onFailure(@Nullable String raison) {
                                // la vérification n'a pas abouti : on ne sait pas si l'adresse est prise
                                erreurCompte("network".equals(raison)
                                        ? R.string.login_error_network : R.string.error_text_inconnue);
                            }
                        });
            } else {
                disposeProgressButton.Dispose();
                if (!fonctionProtectedUser.isValidEmailAddress(identifiant_edit.getText().toString())) {
                    fonctionSnackBarService.make(getActivity(), getActivity().getString(R.string.error_Email_Invalid), Snackbar.LENGTH_LONG).show();
                    identifiant_edit.startAnimation(AnimationUtils.loadAnimation(getActivity(), R.anim.vibration_text));
                }
                if (identifiant_edit.getText().length() == 0) {
                    identifiant_edit.startAnimation(AnimationUtils.loadAnimation(getActivity(), R.anim.vibration_text));
                }
                if (password_edit.getText().length() == 0 || password_edit.getText().length() < 8) {
                    password_edit.startAnimation(AnimationUtils.loadAnimation(getActivity(), R.anim.vibration_text));
                }
                if (verification_edit.getText().length() == 0 || verification_edit.getText().length() < 8 || !password_edit.getText().toString().equals(verification_edit.getText().toString())) {
                    verification_edit.startAnimation(AnimationUtils.loadAnimation(getActivity(), R.anim.vibration_text));
                    password_edit.startAnimation(AnimationUtils.loadAnimation(getActivity(), R.anim.vibration_text));
                }
                if (nom_edit.getText().length() == 0) {
                    nom_edit.startAnimation(AnimationUtils.loadAnimation(getActivity(), R.anim.vibration_text));
                }
                rootView.findViewById(R.id.content_compte).startAnimation(AnimationUtils.loadAnimation(getActivity(), R.anim.vibration_ecran));

            }

        });
    }

    @Override
    public void PickerResult(@NonNull ConcurrentHashMap<String, adapterPicker.selected> multipleSelect, Boolean remove) {

        new Thread(() -> {

            for (Map.Entry<String, adapterPicker.selected> entry : multipleSelect.entrySet()) {
                if (entry.getValue().isSelected()) {
                    selected = entry.getValue().getMediaSelectedBrut();
                    getActivity().runOnUiThread(() -> photo_edit.setImageBitmap(BitmapFactory.decodeFile(entry.getValue().getMediaSelectedBrut().getPath())));
                    break;
                } else {
                    selected = null;
                    requireActivity().runOnUiThread(() -> photo_edit.setImageBitmap(null));
                }
            }
        }).start();
    }

    /**
     * Crée le compte, puis ouvre l'application.
     *
     * <p>Deux choses ont disparu par rapport à l'ancienne version : l'identifiant d'utilisateur,
     * que le client fabriquait et que le serveur attribue désormais, et l'empreinte SHA-512 du mot
     * de passe — c'est le serveur qui hache, avec sel et coût.
     *
     * <p>La photo de profil n'est pas encore envoyée : son dépôt passait par le FTP, déprécié et en
     * attente de remplacement. Le compte est créé avec la photo par défaut.
     */
    private void creerCompte(String email, String motDePasse, String confirmation,
                             String nom, String signatureTexte) {
        t8Call.run(() -> t8Client.get(getActivity()).accounts()
                        .create(email, motDePasse, confirmation, nom, signatureTexte, null,
                                DateNaissance, read_13_cercle),
                new t8Call.onResult<String>() {

                    @Override
                    public void onSuccess(String idUser) {
                        disposeProgressButton.Dispose();
                        Intent intent = new Intent(getActivity(), activityFirst.class);
                        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                    }

                    @Override
                    public void onFailure(@Nullable String raison) {
                        // refused : email déjà pris, ou mot de passe hors politique du serveur
                        erreurCompte("refused".equals(raison)
                                ? R.string.error_Compte_Exist : R.string.error_text_inconnue);
                    }
                });
    }

    /**
     * Rend la main et signale l'échec sur les deux champs concernés.
     */
    private void erreurCompte(int message) {
        disposeProgressButton.Dispose();
        fonctionSnackBarService.make(getActivity(), getActivity().getString(message), Snackbar.LENGTH_LONG).show();
        identifiant_edit.startAnimation(AnimationUtils.loadAnimation(getActivity(), R.anim.vibration_text));
        password_edit.startAnimation(AnimationUtils.loadAnimation(getActivity(), R.anim.vibration_text));
    }
}
