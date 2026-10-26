package com.project_t48.t8.fragment;

import android.app.Activity;
import android.app.DatePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.util.Log;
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
import com.project_t48.t8.activity.activityPermission;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.fonctionDecodeBitmap;
import com.project_t48.t8.fonction.fonctionDisposeProgressButton;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionPickerSelect;
import com.project_t48.t8.fonction.fonctionProtectedUser;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.service.serviceLinkAvatar;
import com.projectt48.T6.model.modelUserExtra;

import java.util.Calendar;
import java.util.Date;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class fragmentCreateCompte extends Fragment implements fonctionPickerSelect.FonctionPickerResult {

    /**
     * Le dossier distant de la photo de profil, sous {@code RessourceUser/<idUser>/}, et le nom du fichier.
     * Hypothèse : le serveur de ressources range ce dépôt comme ceux des médias de message.
     */
    private static final String AVATAR_DIR = "ressources_Profil";
    private static final String AVATAR_NAME = "avatar.jpg";
    /**
     * La taille visée, en kilo-octets, de la photo de profil déposée.
     */
    private static final int AVATAR_MAX_KB = 200;
    private static final String STATE_BIRTH = "birth";
    private static final String STATE_PHOTO = "photo";
    /**
     * L'âge proposé à l'ouverture du sélecteur de date de naissance.
     */
    private static final int DEFAULT_AGE_YEARS = 18;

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
    /**
     * La date de naissance choisie, en millisecondes ; 0 tant qu'aucune n'est choisie.
     */
    private long DateNaissance;
    private fonctionDisposeProgressButton disposeProgressButton;
    private ViewGroup rootView;
    /**
     * Le chemin local de la photo de profil choisie, ou {@code null}.
     */
    @Nullable
    private volatile String photoPath;

    /**
     * Constructeur sans argument : le FragmentManager recrée le fragment par réflexion après une rotation
     * ou un changement de thème.
     */
    public fragmentCreateCompte() {
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // la date et la photo choisies survivent à une rotation
        if (savedInstanceState != null) {
            DateNaissance = savedInstanceState.getLong(STATE_BIRTH, 0L);
            photoPath = savedInstanceState.getString(STATE_PHOTO);
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(STATE_BIRTH, DateNaissance);
        outState.putString(STATE_PHOTO, photoPath);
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

        // la date de naissance se choisit dans un sélecteur ; elle s'affiche dans le format de la langue
        if (DateNaissance > 0) date_edit.setText(formatBirth(DateNaissance));
        date_edit.setOnClickListener(v -> showDatePicker());
        final String chosenPhoto = photoPath;
        if (chosenPhoto != null) new Thread(() -> showPhoto(chosenPhoto)).start();

        return rootView;
    }

    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
    }

    @NonNull
    private String formatBirth(long millis) {
        return DateFormat.getMediumDateFormat(requireContext()).format(new Date(millis));
    }

    /**
     * Ouvre le sélecteur de date de naissance : sur la date déjà choisie, à défaut sur un adulte, et sans
     * date future.
     */
    private void showDatePicker() {
        final Calendar start = Calendar.getInstance();
        if (DateNaissance > 0) start.setTimeInMillis(DateNaissance);
        else start.add(Calendar.YEAR, -DEFAULT_AGE_YEARS);

        final DatePickerDialog dialog = new DatePickerDialog(requireContext(), (picker, year, month, day) -> {
            final Calendar chosen = Calendar.getInstance();
            chosen.clear();
            chosen.set(year, month, day);
            DateNaissance = chosen.getTimeInMillis();
            date_edit.setText(formatBirth(DateNaissance));
        }, start.get(Calendar.YEAR), start.get(Calendar.MONTH), start.get(Calendar.DAY_OF_MONTH));
        dialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        dialog.show();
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
        photo_edit.setOnClickListener(v ->
                // la galerie ne s'ouvre qu'avec l'accès aux photos, demandé à ce moment-là
                activityPermission.ensure(requireContext(), activityPermission.Kind.MEDIA, () -> {
                    // l'écran a pu être recréé pendant la demande : la prochaine pression rouvrira la galerie
                    if (!isAdded() || getActivity() == null) return;
                    new fonctionModificationInterface(getContext(), getActivity()).ListenerPickerMedia(rootView.findViewById(R.id.include_media_picker),
                            null, false, false, this, R.color.color_Cyan_Light, true);
                }));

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
                // le contexte est pris ici : les appels partent sur un autre fil, où le fragment peut être détaché
                final Context application = requireContext().getApplicationContext();

                // La vérification d'existence se faisait par un appel réseau bloquant, sur le fil
                // d'interface. Elle part maintenant en arrière-plan, et la création s'enchaîne
                // dans sa réponse.
                t8Call.run(() -> t8Client.get(application).accounts().emailTaken(email),
                        new t8Call.onResult<Boolean>() {

                            @Override
                            public void onSuccess(Boolean dejaPris) {
                                if (dejaPris) {
                                    erreurCompte(R.string.error_Compte_Exist);
                                    return;
                                }
                                creerCompte(application, email, motDePasse, confirmation, nom, signatureTexte);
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
            String chosen = null;
            for (Map.Entry<String, adapterPicker.selected> entry : multipleSelect.entrySet()) {
                if (entry.getValue().isSelected()) {
                    chosen = entry.getValue().getMediaSelectedBrut().getPath();
                    break;
                }
            }
            photoPath = chosen;
            showPhoto(chosen);
        }).start();
    }

    /**
     * Montre la photo choisie. L'image est décodée en réduction ici, sur un fil de travail : seul le
     * résultat est posé sur le fil d'affichage.
     */
    private void showPhoto(@Nullable String path) {
        final Bitmap preview = path != null ? fonctionDecodeBitmap.decodeSampledBitmapFromResource(path, 200, 200) : null;
        final Activity activity = getActivity();
        if (activity == null) return;
        activity.runOnUiThread(() -> {
            if (photo_edit != null && isAdded()) photo_edit.setImageBitmap(preview);
        });
    }

    /**
     * Crée le compte, puis ouvre l'application.
     *
     * <p>Deux choses ont disparu par rapport à l'ancienne version : l'identifiant d'utilisateur,
     * que le client fabriquait et que le serveur attribue désormais, et l'empreinte SHA-512 du mot
     * de passe — c'est le serveur qui hache, avec sel et coût.
     *
     * <p>La photo de profil choisie est déposée après la création : le dépôt demande une session, que
     * seule une connexion ouvre. Le compte est donc connecté une fois, en silence, avec les identifiants
     * qui viennent d'être saisis. Le dépôt est suivi, dans la même chaîne de travaux, du rattachement de
     * la photo au profil ({@link serviceLinkAvatar}) : il ne part qu'une fois le fichier arrivé.
     */
    private void creerCompte(Context application, String email, String motDePasse, String confirmation,
                             String nom, String signatureTexte) {
        t8Call.run(() -> t8Client.get(application).accounts()
                        .create(email, motDePasse, confirmation, nom, signatureTexte, null,
                                DateNaissance, read_13_cercle),
                new t8Call.onResult<String>() {

                    @Override
                    public void onSuccess(String idUser) {
                        final String photo = photoPath;
                        if (photo == null) {
                            ouvrirApplication();
                            return;
                        }
                        deposerPhoto(application, email, motDePasse, photo);
                    }

                    @Override
                    public void onFailure(@Nullable String raison) {
                        if ("pending".equals(raison)) {
                            // la demande est enregistrée mais le compte n'existe pas encore : ce n'est pas une erreur
                            disposeProgressButton.Dispose();
                            fonctionSnackBarService.make(getActivity(), getActivity().getString(R.string.Inscription_pending), Snackbar.LENGTH_LONG).show();
                            return;
                        }
                        // refused : adresse déjà prise (course avec la vérification) ou mot de passe hors politique
                        erreurCompte("refused".equals(raison) ? R.string.error_Compte_Refused
                                : "registrationClosed".equals(raison) ? R.string.Inscription_closed
                                : R.string.error_text_inconnue);
                    }
                });
    }

    /**
     * Ouvre une session avec les identifiants saisis, puis fait déposer la photo de profil et la
     * rattacher au compte. Un échec ne bloque pas l'inscription : le compte existe, seule la photo manque.
     */
    private void deposerPhoto(Context application, String email, String motDePasse, String photo) {
        t8Call.run(() -> t8Client.get(application).accounts().login(email, motDePasse),
                new t8Call.onResult<modelUserExtra>() {

                    @Override
                    public void onSuccess(modelUserExtra user) {
                        final String idUser = user.getIdUser();
                        if (idUser == null || idUser.isEmpty()) {
                            Log.w("fragmentCreateCompte", "photo de profil non déposée : compte sans identifiant");
                            ouvrirApplication();
                            return;
                        }
                        // le profil ne désigne la photo qu'une fois le fichier arrivé : le rattachement est
                        // enchaîné au dépôt, il ne part pas si celui-ci échoue
                        fragmentUploadImage.enqueue(application, AVATAR_DIR, AVATAR_NAME, photo, AVATAR_MAX_KB,
                                "avatar_" + idUser,
                                serviceLinkAvatar.request(idUser,
                                        fragmentUploadImage.remotePath(idUser, AVATAR_DIR, AVATAR_NAME)));
                        ouvrirApplication();
                    }

                    @Override
                    public void onFailure(@Nullable String raison) {
                        Log.w("fragmentCreateCompte", "photo de profil non déposée : " + raison);
                        ouvrirApplication();
                    }
                });
    }

    private void ouvrirApplication() {
        disposeProgressButton.Dispose();
        final Activity activity = getActivity();
        if (activity == null) return;
        Intent intent = new Intent(activity, activityFirst.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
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
