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
import com.project_t48.t8.client.AccountDataPurge;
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
     * The size aimed at, in kilobytes, for the uploaded profile photo.
     */
    private static final int AVATAR_MAX_KB = 200;
    private static final String STATE_BIRTH = "birth";
    private static final String STATE_PHOTO = "photo";
    /**
     * The age offered when the date of birth picker opens.
     */
    private static final int DEFAULT_AGE_YEARS = 18;

    /**
     * The host activity's confirm button, read again at each resume.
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
     * The chosen date of birth, in milliseconds; 0 as long as none is chosen.
     */
    private long DateNaissance;
    private fonctionDisposeProgressButton disposeProgressButton;
    /** The first login of the new account through T10-rest, while it runs. */
    @Nullable
    private RestLoginFlow restFlow;
    private ViewGroup rootView;
    /**
     * The profile photo chosen in the gallery, shared with the background of a new group: its local path is the one
     * that will be uploaded, its preview is decoded off the display thread.
     */
    private final ChosenImage chosenPhoto = new ChosenImage(this, this::showPhoto);

    /**
     * No-argument constructor: the FragmentManager recreates the fragment by reflection after a rotation or a theme
     * change.
     */
    public fragmentCreateCompte() {
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // the chosen date and photo survive a rotation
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
        // without a « yes / no » text: SwitchCompat measured a null text and crashed the application when the page
        // was measured again (« session expirée » window opened on top, Android 17)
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

        // the date of birth is chosen in a picker; it is displayed in the language's format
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
     * Opens the date of birth picker: on the date already chosen, failing that on an adult, and without a future
     * date.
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
                // the gallery only opens with access to the photos, asked for at that moment
                activityPermission.ensure(requireContext(), activityPermission.Kind.MEDIA, () -> {
                    // the screen may have been recreated during the request: the next press will reopen the gallery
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
                // the context is taken here: the calls run on another thread, where the fragment may be detached
                final Context application = requireContext().getApplicationContext();

                // The existence check was done by a blocking network call, on the interface thread. It now runs in
                // the background, and the creation follows in its answer.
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
                                // the check did not succeed: it is not known whether the address is taken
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
     * Shows the chosen photo, or removes it when none is chosen any more. Called on the display thread: the image is
     * already decoded at a reduced size.
     */
    private void showPhoto(@Nullable Bitmap preview) {
        if (photo_edit != null) photo_edit.setImageBitmap(preview);
    }

    /**
     * Creates the account, then opens the application.
     *
     * <p>Two things have disappeared compared with the old version: the user identifier, which the client made up and
     * the server now assigns, and the SHA-512 digest of the password — the server is what hashes, with salt and cost.
     *
     * <p>The chosen profile photo is uploaded after the creation: the upload requires a session, which only a login
     * opens. The account is signed in with the credentials that have just been entered ({@link #signIn}). The upload
     * is followed, in the same chain of jobs, by attaching the photo to the profile ({@link
     * serviceLinkAvatar}): it only starts once the file has arrived.
     */
    private void creerCompte(Context application, String email, String motDePasse, String confirmation,
                             String nom, String signatureTexte) {
        t8Call.run(() -> t8Client.get(application).accounts()
                        .create(email, motDePasse, confirmation, nom, signatureTexte, null,
                                DateNaissance, read_13_cercle),
                new t8Call.onResult<String>() {

                    @Override
                    public void onSuccess(String idUser) {
                        // what is left of an account signed out on this phone never meets the new one
                        AccountEntry.leave(application);
                        signIn(application, email, motDePasse, RegistrationPhoto.keep(application, chosenPhoto.path()));
                    }

                    @Override
                    public void onFailure(@Nullable String raison) {
                        // the answer arrives after the screen (back navigation, screen rotated): nothing to show
                        // there
                        if (getActivity() == null || !isAdded()) return;
                        if ("pending".equals(raison)) {
                            // the request is recorded but the account does not exist yet: this is not an error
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
                        // refused: address already taken (race with the check) or password outside the policy
                        erreurCompte("refused".equals(raison) ? R.string.error_compte_refused
                                : "registrationClosed".equals(raison) ? R.string.inscription_closed
                                : R.string.error_text_inconnue);
                    }
                });
    }

    /**
     * Signs the new account in with the credentials entered, through the same steps as the login screen: what T10 asks
     * before the first use (rescue keys to note, second factor, browser step), the profile, then the application, signed
     * in. The photo, if there is one, is uploaded once the session is open.
     *
     * <p>Bug of 2026-12-18: without a photo the application opened at once, without the new account; the start then
     * resumed what was left of the account before, and the steps T10 required were only met at the next login. A login
     * that does not end is not an error of the registration: the account exists, the login screen takes over.
     */
    private void signIn(@NonNull Context application, @NonNull String email, @NonNull String motDePasse,
                        @Nullable String photo) {
        final t8Call.onResult<modelUserExtra> entered = new t8Call.onResult<modelUserExtra>() {
            @Override
            public void onSuccess(modelUserExtra user) {
                if (photo != null) uploadPhoto(application, user.getIdUser(), photo);
                ouvrirApplication();
            }

            @Override
            public void onFailure(@Nullable String raison) {
                notSignedIn(application, raison);
            }
        };
        final Activity activity = getActivity();
        if (activity == null) {
            // the screen left during the creation: nothing can be asked, the login screen will do it
            notSignedIn(application, "cancelled");
            return;
        }
        if (!RestLoginFlow.ENABLED) {
            AccountEntry.enterByPassword(activity, email, motDePasse, LoginTrace.STAGE_PASSWORD, entered);
            return;
        }
        if (restFlow != null) restFlow.stop();
        restFlow = new RestLoginFlow(activity, t8Client.rest(application), new RestLoginFlow.Listener() {
            @Override
            public void opened() {
                AccountEntry.enter(getActivity(), motDePasse, LoginTrace.STAGE_REGISTRATION_PROFILE, entered);
            }

            @Override
            public void erased() {
                notSignedIn(application, "erased");
            }

            @Override
            public void failed(@Nullable String reason) {
                LoginTrace.refused(LoginTrace.STAGE_REGISTRATION_REST, reason);
                notSignedIn(application, reason);
            }
        });
        restFlow.start(email, motDePasse);
    }

    /** The account exists, but its first login did not end: why is said, and the login screen opens. */
    private void notSignedIn(@NonNull Context application, @Nullable String raison) {
        RegistrationPhoto.forget(application);
        final int text = fragmentConnectionCompte.messageErreur(raison);
        AccountEntry.tellNotSignedIn(application, application.getString(R.string.inscription_not_signed_in,
                text == R.string.connect_error_user && raison != null
                        ? application.getString(R.string.login_error_other, raison) : application.getString(text)));
        ouvrirApplication();
    }

    /**
     * Uploads the profile photo of the account just signed in. The profile points to the photo only once the file is
     * stored: the link is chained to the upload and does not start if it fails. A failure blocks nothing: only the
     * photo is missing.
     */
    private static void uploadPhoto(@NonNull Context application, @Nullable String idUser, @NonNull String photo) {
        final String remote = idUser == null || idUser.isEmpty() ? null : fragmentUploadImage.remotePath(idUser,
                resources.PROFILE_DIR, resources.PROFILE_PHOTO_NAME);
        if (remote == null) {
            Log.w("fragmentCreateCompte", "photo de profil non déposée : pas de chemin valable pour ce compte");
            return;
        }
        final Thread upload = new Thread(() -> {
            try {
                // the data of an account left on this phone are being erased, reduced images included
                AccountDataPurge.awaitCleaned();
                // The link records the path the upload returns (the server's answer), this one is the path computed in
                // advance.
                fragmentUploadImage.enqueueNow(application, resources.PROFILE_DIR, resources.PROFILE_PHOTO_NAME,
                        photo, AVATAR_MAX_KB, "avatar_" + idUser, serviceLinkAvatar.request(idUser, remote));
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (RuntimeException e) {
                Log.w("fragmentCreateCompte", "photo de profil non déposée : " + e);
            } finally {
                RegistrationPhoto.forget(application);
            }
        }, "registrationPhoto");
        upload.start();
    }

    @Override
    public void onDestroyView() {
        if (restFlow != null) restFlow.stop();
        restFlow = null;
        super.onDestroyView();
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
     * Hands back and reports the failure on both fields concerned.
     */
    private void erreurCompte(int message) {
        if (getActivity() == null || !isAdded()) return;
        disposeProgressButton.Dispose();
        fonctionSnackBarService.make(getActivity(), getActivity().getString(message), Snackbar.LENGTH_LONG).show();
        identifiant_edit.startAnimation(Motion.load(getActivity(), R.anim.vibration_text));
        password_edit.startAnimation(Motion.load(getActivity(), R.anim.vibration_text));
    }
}
