package com.project_t48.t8.fragment;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterViewPagerConnectionCreationCompte;
import com.project_t48.t8.activity.activityFirst;
import com.project_t48.t8.activity.activityMasterServer;
import com.project_t48.t8.activity.activityPermission;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.fonction.LoginTrace;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.ChosenImage;
import com.project_t48.t8.fonction.fonctionDisposeProgressButton;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionProtectedUser;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.design.EdgeField;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.fonction.Motion;
import com.project_t48.t8.fonction.PasswordRule;
import com.project_t48.t8.service.serviceLinkAvatar;
import com.projectt48.T6.model.modelUserExtra;
import com.projectt48.T7.api.capacity;
import com.projectt48.T7.api.resources;

import java.util.Calendar;
import java.util.Date;

public class fragmentCreateCompte extends Fragment {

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
    private MaterialSwitch switchRead_13_circle;
    private boolean read_13_cercle;
    /**
     * La date de naissance choisie, en millisecondes ; 0 tant qu'aucune n'est choisie.
     */
    private long DateNaissance;
    private fonctionDisposeProgressButton disposeProgressButton;
    private ViewGroup rootView;
    /**
     * La photo de profil choisie dans la galerie, partagée avec le fond d'un nouveau groupe : son chemin local
     * est celui qui sera déposé, son aperçu est décodé hors du fil d'affichage.
     */
    private final ChosenImage chosenPhoto = new ChosenImage(this, this::showPhoto);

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
            chosenPhoto.restore(savedInstanceState.getString(STATE_PHOTO));
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putLong(STATE_BIRTH, DateNaissance);
        outState.putString(STATE_PHOTO, chosenPhoto.path());
    }

    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        rootView = (ViewGroup) inflater.inflate(R.layout.fragment_new_compte, container, false);

        TextView message = rootView.findViewById(R.id.message_inscription);
        message.setText(R.string.inscription_message);

        TextView photo = rootView.findViewById(R.id.text_photo);
        photo.setText(R.string.inscription_photo);

        identifiant_edit = rootView.findViewById(R.id.identifiant_inscription);

        password_edit = rootView.findViewById(R.id.pasword_inscription);

        verification_edit = rootView.findViewById(R.id.pasword2);

        nom_edit = rootView.findViewById(R.id.nom);

        date_edit = rootView.findViewById(R.id.date);

        signature = rootView.findViewById(R.id.signature);

        switchRead_13_circle = rootView.findViewById(R.id.read_13_circle);
        // sans texte « oui / non » : SwitchCompat mesurait un texte nul et faisait tomber l'application quand la page se
        // remesurait (fenêtre « session expirée » ouverte par-dessus, Android 17)
        switchRead_13_circle.setShowText(false);
        switchRead_13_circle.setTextOn("");
        switchRead_13_circle.setTextOff("");
        // the switch of T9, as everywhere (part 6)
        com.project_t48.t8.design.T9Switch.dress(switchRead_13_circle);

        photo_edit = rootView.findViewById(R.id.photo);
        // the T9 fields of the web (HiF INTERFACE-V2-PARTIES.md, part 2); the photo on a micro-card
        for (EditText field : new EditText[]{identifiant_edit, password_edit, verification_edit, nom_edit, date_edit,
                signature}) {
            EdgeField.dress(field);
        }
        photo_edit.setBackground(Look.of(requireContext()).micro(false));
        photo_edit.setClipToOutline(true);

        // la date de naissance se choisit dans un sélecteur ; elle s'affiche dans le format de la langue
        if (DateNaissance > 0) date_edit.setText(formatBirth(DateNaissance));
        date_edit.setOnClickListener(v -> showDatePicker());
        chosenPhoto.showPreview();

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

        // the one popup model of T8 (owner, 2026-12-14): the wave window, with the date on wheels
        final com.project_t48.t8.design.WaveWindow window = com.project_t48.t8.design.WaveWindow.create(requireContext())
                .title(R.string.inscription_date);
        final android.widget.DatePicker picker = (android.widget.DatePicker) window.content(R.layout.window_birth_date);
        picker.setMaxDate(System.currentTimeMillis());
        picker.updateDate(start.get(Calendar.YEAR), start.get(Calendar.MONTH), start.get(Calendar.DAY_OF_MONTH));
        window.action(R.string.event_start_validate, com.project_t48.t8.design.WaveWindow.Kind.MAIN, shown -> {
            final Calendar chosen = Calendar.getInstance();
            chosen.clear();
            chosen.set(picker.getYear(), picker.getMonth(), picker.getDayOfMonth());
            DateNaissance = chosen.getTimeInMillis();
            date_edit.setText(formatBirth(DateNaissance));
            shown.dismiss();
        });
        window.action(R.string.action_cancel, com.project_t48.t8.design.WaveWindow.Kind.NEUTRAL, null);
        window.show("birth date");
    }

    @Override
    public void onResume() {
        super.onResume();
        validation = adapterViewPagerConnectionCreationCompte.validationButtonOf(getActivity());
        if (validation == null) return;
        validation.setText(R.string.inscription_validation);
        show(validation);
    }

    private void show(@NonNull Button validation) {
        disposeProgressButton = new fonctionDisposeProgressButton(getActivity(), validation, ContextCompat.getColor(getActivity(), R.color.v2_text),
                10, 8, true);
        photo_edit.setOnClickListener(v ->
                // la galerie ne s'ouvre qu'avec l'accès aux photos, demandé à ce moment-là
                activityPermission.ensure(requireContext(), activityPermission.Kind.MEDIA, () -> {
                    // l'écran a pu être recréé pendant la demande : la prochaine pression rouvrira la galerie
                    if (!isAdded() || getActivity() == null) return;
                    new fonctionModificationInterface(getContext(), getActivity()).ListenerPickerMedia(rootView.findViewById(R.id.include_media_picker), false, false, chosenPhoto, R.color.color_Cyan_Light, true);
                }));

        validation.setOnClickListener(v -> {
            disposeProgressButton.left();
            new fonctionModificationInterface(getContext(), getActivity()).ListenerPickerMedia(rootView.findViewById(R.id.include_media_picker),
                    false, false, chosenPhoto, R.color.color_Blue_Light, false);
            read_13_cercle = false;
            read_13_cercle = switchRead_13_circle.isChecked();

            if (identifiant_edit.getText().length() != 0
                    && fonctionProtectedUser.isValidEmailAddress(identifiant_edit.getText().toString())
                    && PasswordRule.accepts(password_edit.getText())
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
                                    erreurCompte(R.string.error_compte_exist);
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
                    fonctionSnackBarService.make(getActivity(), getActivity().getString(R.string.error_email_invalid), Snackbar.LENGTH_LONG).show();
                    identifiant_edit.startAnimation(Motion.load(getActivity(), R.anim.vibration_text));
                    EdgeField.invalid(identifiant_edit, true);
                }
                if (identifiant_edit.getText().length() == 0) {
                    identifiant_edit.startAnimation(Motion.load(getActivity(), R.anim.vibration_text));
                    EdgeField.invalid(identifiant_edit, true);
                }
                if (!PasswordRule.accepts(password_edit.getText())) {
                    // HiF's rule, said before sending: the server's refusal would not say why
                    fonctionSnackBarService.make(getActivity(), getActivity().getString(R.string.password_rule,
                            PasswordRule.MIN_LENGTH, PasswordRule.SPECIAL), Snackbar.LENGTH_LONG).show();
                    password_edit.startAnimation(Motion.load(getActivity(), R.anim.vibration_text));
                    EdgeField.invalid(password_edit, true);
                }
                if (verification_edit.getText().length() == 0 || !password_edit.getText().toString().equals(verification_edit.getText().toString())) {
                    verification_edit.startAnimation(Motion.load(getActivity(), R.anim.vibration_text));
                    password_edit.startAnimation(Motion.load(getActivity(), R.anim.vibration_text));
                    EdgeField.invalid(verification_edit, true);
                }
                if (nom_edit.getText().length() == 0) {
                    nom_edit.startAnimation(Motion.load(getActivity(), R.anim.vibration_text));
                    EdgeField.invalid(nom_edit, true);
                }
                rootView.findViewById(R.id.content_compte).startAnimation(Motion.load(getActivity(), R.anim.vibration_ecran));

            }

        });
    }

    /**
     * Montre la photo choisie, ou la retire quand plus aucune n'est choisie. Appelée sur le fil d'affichage :
     * l'image est déjà décodée en réduction.
     */
    private void showPhoto(@Nullable Bitmap preview) {
        if (photo_edit != null) photo_edit.setImageBitmap(preview);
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
                        final String photo = chosenPhoto.path();
                        if (photo == null) {
                            ouvrirApplication();
                            return;
                        }
                        deposerPhoto(application, email, motDePasse, photo);
                    }

                    @Override
                    public void onFailure(@Nullable String raison) {
                        // la réponse arrive après l'écran (retour arrière, écran tourné) : rien à y montrer
                        if (getActivity() == null || !isAdded()) return;
                        if ("pending".equals(raison)) {
                            // la demande est enregistrée mais le compte n'existe pas encore : ce n'est pas une erreur
                            disposeProgressButton.Dispose();
                            fonctionSnackBarService.make(getActivity(), getActivity().getString(R.string.inscription_pending), Snackbar.LENGTH_LONG).show();
                            return;
                        }
                        if (capacity.full(raison)) {
                            serverFull();
                            return;
                        }
                        if (capacity.BUSY.equals(raison)) {
                            // overloaded, or a measure HiF could not take: nothing to choose, only to wait a little
                            disposeProgressButton.Dispose();
                            fonctionSnackBarService.make(getActivity(), getActivity().getString(R.string.inscription_server_busy), Snackbar.LENGTH_LONG).show();
                            return;
                        }
                        // refused : adresse déjà prise (course avec la vérification) ou mot de passe hors politique
                        erreurCompte("refused".equals(raison) ? R.string.error_compte_refused
                                : "registrationClosed".equals(raison) ? R.string.inscription_closed
                                : R.string.error_text_inconnue);
                    }
                });
    }

    /**
     * Ouvre une session avec les identifiants saisis, puis fait déposer la photo de profil et la
     * rattacher au compte. Un échec ne bloque pas l'inscription : le compte existe, seule la photo manque.
     */
    private void deposerPhoto(Context application, String email, String motDePasse, String photo) {
        final t8Call.onResult<modelUserExtra> afterLogin = photoAfterLogin(application, photo, motDePasse);
        final Activity activity = getActivity();
        if (RestLoginFlow.ENABLED && activity != null) {
            // la première connexion d'un compte neuf passe par T10-rest : clés de secours et autres ordres se font
            // dans l'application, puis le profil se lit chez HiF avec le jeton de T10
            new RestLoginFlow(activity, t8Client.rest(application), new RestLoginFlow.Listener() {
                @Override
                public void opened() {
                    t8Call.run(() -> t8Client.get(application).accounts().profile(),
                            LoginTrace.failing(LoginTrace.STAGE_REGISTRATION_PROFILE, afterLogin));
                }

                @Override
                public void erased() {
                    afterLogin.onFailure("erased");
                }

                @Override
                public void failed(@Nullable String reason) {
                    LoginTrace.refused(LoginTrace.STAGE_REGISTRATION_REST, reason);
                    afterLogin.onFailure(reason);
                }
            }).start(email, motDePasse);
            return;
        }
        t8Call.run(() -> t8Client.get(application).accounts().login(email, motDePasse),
                LoginTrace.failing(LoginTrace.STAGE_PASSWORD, afterLogin));
    }

    /** Le dépôt de la photo de profil, une fois la session ouverte ; l'application s'ouvre dans tous les cas. */
    private t8Call.onResult<modelUserExtra> photoAfterLogin(Context application, String photo, String motDePasse) {
        return
                new t8Call.onResult<modelUserExtra>() {

                    @Override
                    public void onSuccess(modelUserExtra user) {
                        // the identity kept for an emergency and this device's key registered in the card (§5.7)
                        com.project_t48.t8.identity.AppMigration.afterLogin(motDePasse);
                        final String idUser = user.getIdUser();
                        if (idUser == null || idUser.isEmpty()) {
                            Log.w("fragmentCreateCompte", "photo de profil non déposée : compte sans identifiant");
                            ouvrirApplication();
                            return;
                        }
                        final String remote = fragmentUploadImage.remotePath(idUser,
                                resources.PROFILE_DIR, resources.PROFILE_PHOTO_NAME);
                        if (remote == null) {
                            Log.w("fragmentCreateCompte", "profile photo not uploaded: no valid path for this account");
                            ouvrirApplication();
                            return;
                        }
                        // The profile points to the photo only once the file is stored: the link is chained to
                        // the upload and does not start if it fails. The link records the path the upload
                        // returns (the server's answer), this one is the path computed in advance.
                        fragmentUploadImage.enqueue(application, resources.PROFILE_DIR, resources.PROFILE_PHOTO_NAME,
                                photo, AVATAR_MAX_KB, "avatar_" + idUser, serviceLinkAvatar.request(idUser, remote));
                        ouvrirApplication();
                    }

                    @Override
                    public void onFailure(@Nullable String raison) {
                        // the refusal itself is in Logcat under T8Login, with its stage
                        Log.w("fragmentCreateCompte", "pas de session après l'inscription (" + raison
                                + ") : photo de profil non déposée, application ouverte");
                        ouvrirApplication();
                    }
                };
    }

    private void ouvrirApplication() {
        disposeProgressButton.Dispose();
        final Activity activity = getActivity();
        if (activity == null) return;
        Intent intent = new Intent(activity, activityFirst.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        // the first screen opens a new login screen: this one goes, or they pile up (seen 2026-12-07)
        activity.finish();
    }

    /**
     * The HiF is full (HiF capacity, owner 2026-11-14): it takes no new account. No account exists yet, so T8
     * proposes to choose another HiF, on the screen of the first start.
     */
    private void serverFull() {
        final Activity activity = getActivity();
        if (activity == null || !isAdded()) return;
        disposeProgressButton.Dispose();
        fonctionSnackBarService.make(activity, activity.getString(R.string.inscription_server_full), Snackbar.LENGTH_INDEFINITE)
                .setAction(activity.getString(R.string.inscription_other_server), v -> {
                    fonctionUserPreferences.markMasterServerPending();
                    startActivity(new Intent(activity, activityMasterServer.class));
                    activity.finish();
                })
                .show();
    }

    /**
     * Rend la main et signale l'échec sur les deux champs concernés.
     */
    private void erreurCompte(int message) {
        if (getActivity() == null || !isAdded()) return;
        disposeProgressButton.Dispose();
        fonctionSnackBarService.make(getActivity(), getActivity().getString(message), Snackbar.LENGTH_LONG).show();
        identifiant_edit.startAnimation(Motion.load(getActivity(), R.anim.vibration_text));
        password_edit.startAnimation(Motion.load(getActivity(), R.anim.vibration_text));
    }
}
