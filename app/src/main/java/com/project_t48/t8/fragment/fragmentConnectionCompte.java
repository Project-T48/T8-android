package com.project_t48.t8.fragment;

import com.project_t48.t8.client.ExclusionNotice;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.activity.activityFirst;
import com.project_t48.t8.adapter.adapterViewPagerConnectionCreationCompte;
import com.project_t48.t8.client.AccountData;
import com.project_t48.t8.client.AccountDataPurge;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.fonction.LoginTrace;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.client.t8Rest;
import com.project_t48.t8.design.EdgeField;
import com.project_t48.t8.fonction.fonctionDisposeProgressButton;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.fonction.Motion;
import com.projectt48.T6.model.modelUserExtra;

public class fragmentConnectionCompte extends Fragment {

    /**
     * The host activity's confirm button, read again at each resume.
     */
    @Nullable
    private Button validation;
    private ViewGroup rootView;
    private TextView message;
    private EditText identifiant_edit;
    private EditText password_edit;
    /** The login through T10-rest in progress, if there is one. */
    @Nullable
    private RestLoginFlow restFlow;

    /**
     * No-argument constructor: the FragmentManager recreates the fragment by reflection after a rotation or a theme
     * change.
     */
    public fragmentConnectionCompte() {
    }

    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        rootView = (ViewGroup) inflater.inflate(R.layout.fragment_connection, container, false);
        message = rootView.findViewById(R.id.message_connection);
        message.setText(R.string.inscription_message);

        identifiant_edit = rootView.findViewById(R.id.identifiant_connection);

        password_edit = rootView.findViewById(R.id.pasword_connection);
        // the T9 fields of the web (HiF INTERFACE-V2-PARTIES.md, part 2)
        EdgeField.dress(identifiant_edit);
        EdgeField.dress(password_edit);

        return rootView;
    }

    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {

    }

    @Override
    public void onResume() {
        super.onResume();
        validation = adapterViewPagerConnectionCreationCompte.validationButtonOf(getActivity());
        if (validation == null) return;
        validation.setText(R.string.enregistrement_connect);
        show(validation);

    }

    /**
     * Translates the server's decision into a readable message.
     *
     * <p>The old protocol could only say « wrong password ». T10 makes the distinction: an account locked after too
     * many attempts is not a wrong identifier, and the user does not have to try three more times to find out.
     */
    static int messageErreur(@Nullable String raison) {
        if (raison == null) return R.string.connect_error_user;
        return switch (raison) {
            case "invalid" -> R.string.login_error_invalid;
            case "locked" -> R.string.login_error_locked;
            case "blocked" -> R.string.login_error_blocked;
            case "otp" -> R.string.login_error_otp;
            case "loginDisabled", "systemDisabled" -> R.string.login_error_disabled;
            // the account still owes T10 a step (password to replace, rescue keys...): it is done in a browser, on
            // the site
            case "arrivalRequired" -> R.string.login_error_arrival_required;
            case "network" -> R.string.login_error_network;
            case "pendingExpired" -> R.string.login_error_pending_expired;
            case "keysNotNoted" -> R.string.login_error_keys_not_noted;
            case "cancelled" -> R.string.login_error_cancelled;
            // T10 opened the session, HiF refuses it: its journal and console give T10's reason (HiF beta-72)
            case "session", "renewalRefused" -> R.string.login_error_session;
            // the account is still arriving from another server (HiF IDENTITY.md §5.4): not here yet
            case "arriving" -> R.string.login_error_arriving;
            // the last tier excludes the account from this server; the date is added when HiF told it
            case com.projectt48.T7.api.exclusion.REASON -> R.string.excluded_plain;
            // T10 knows the account, HiF has no profile for it and it was not created again
            case com.projectt48.T7.api.accounts.PROFILE_MISSING -> R.string.login_error_profile_missing;
            default -> R.string.connect_error_user;
        };
    }

    @Override
    public void onDestroyView() {
        if (restFlow != null) restFlow.stop();
        restFlow = null;
        super.onDestroyView();
    }

    /**
     * The login through T10-rest ({@link RestLoginFlow}): second factor, browser step and pending orders take place
     * in the application. The T8 profile is then read from HiF with T10's token ({@code selectUserProfile}).
     */
    private void loginByRest(@NonNull String email, @NonNull String motDePasse,
                             @NonNull fonctionDisposeProgressButton disposeProgressButton) {
        if (restFlow != null) restFlow.stop();
        restFlow = new RestLoginFlow(requireActivity(), t8Rest.get(requireContext()), new RestLoginFlow.Listener() {
            @Override
            public void opened() {
                // T10's session is open and stored: the T8 profile is read from HiF with its token, then stored
                AccountEntry.enter(getActivity(), motDePasse, LoginTrace.STAGE_PROFILE,
                        afterLogin(disposeProgressButton));
            }

            @Override
            public void erased() {
                if (!isAdded()) return;
                disposeProgressButton.Dispose();
                message.setText(R.string.rest_login_erased);
            }

            @Override
            public void failed(@Nullable String raison) {
                showFailure(disposeProgressButton, LoginTrace.STAGE_REST, raison);
            }
        });
        restFlow.start(email, motDePasse);
    }

    /** The reason of a failure on the screen; nothing if the screen has already left (the answer arrives after it). */
    private void showFailure(@NonNull fonctionDisposeProgressButton disposeProgressButton, @NonNull String stage,
                             @Nullable String raison) {
        // the reason and the stage it was born at in Logcat (tag T8Login), even when the screen is gone
        LoginTrace.refused(stage, raison);
        displayFailure(disposeProgressButton, raison);
    }

    private void displayFailure(@NonNull fonctionDisposeProgressButton disposeProgressButton, @Nullable String raison) {
        if (!isAdded() || getActivity() == null) return;
        disposeProgressButton.Dispose();
        final int text = messageErreur(raison);
        final String excluded = ExclusionNotice.is(raison) ? ExclusionNotice.text(getActivity()) : null;
        if (excluded != null) message.setText(excluded);
        else message.setText(text == R.string.connect_error_user && raison != null
                ? getString(R.string.login_error_other, raison) : getString(text));
        message.setTextColor(ContextCompat.getColor(getActivity(), R.color.v2_error));
        rootView.startAnimation(Motion.load(getActivity(), R.anim.vibration_ecran));
    }

    /**
     * What follows a login, by password as well as through T10-rest: the account is stored ({@link AccountEntry}), the
     * application opens.
     */
    private t8Call.onResult<modelUserExtra> afterLogin(@NonNull fonctionDisposeProgressButton disposeProgressButton) {
        return new t8Call.onResult<modelUserExtra>() {

            @Override
            public void onSuccess(modelUserExtra user) {
                // the session is open and the profile stored even if the screen left in the meantime (screen rotated,
                // application left): the application then opens from the application's context
                if (isAdded()) disposeProgressButton.Dispose();
                final android.content.Context from = getActivity() != null ? getActivity() : T8Context.getAppContext();
                Intent intent = new Intent(from, activityFirst.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                from.startActivity(intent);
                // the login screen stayed under the application (seen 2026-12-07): Back from it came back here, signed in
                if (getActivity() != null) getActivity().finish();
            }

            @Override
            public void onFailure(@Nullable String raison) {
                // AccountEntry has told the stage in Logcat already
                displayFailure(disposeProgressButton, raison);
            }
        };
    }

    private void show(@NonNull Button validation) {
        fonctionDisposeProgressButton disposeProgressButton = new fonctionDisposeProgressButton(getActivity(), validation, ContextCompat.getColor(getActivity(), R.color.v2_text), 10, 8, true);

        validation.setOnClickListener(v -> {
            if (identifiant_edit.getText().length() != 0 && password_edit.getText().length() != 0 && password_edit.getText().length() >= 8) {
                disposeProgressButton.left();
                InputMethodManager imm = (InputMethodManager) getActivity().getSystemService(getActivity().INPUT_METHOD_SERVICE);
                imm.hideSoftInputFromWindow(rootView.getWindowToken(), 0);
                final String email = identifiant_edit.getText().toString();
                final String motDePasse = password_edit.getText().toString();

                if (RestLoginFlow.ENABLED) {
                    loginByRest(email, motDePasse, disposeProgressButton);
                    return;
                }

                // The password goes as is in the encrypted channel: the server is what hashes it, with salt and cost.
                // The SHA-512 digest the client used to compute went through the password policy without respecting
                // it.
                AccountEntry.enterByPassword(getActivity(), email, motDePasse, LoginTrace.STAGE_PASSWORD,
                        afterLogin(disposeProgressButton));
            } else {
                if (identifiant_edit.getText().length() == 0) {
                    identifiant_edit.startAnimation(Motion.load(getActivity(), R.anim.vibration_text));
                    EdgeField.invalid(identifiant_edit, true);
                }
                if (password_edit.getText().length() == 0 || password_edit.getText().length() < 8) {
                    password_edit.startAnimation(Motion.load(getActivity(), R.anim.vibration_text));
                    EdgeField.invalid(password_edit, true);
                }
                rootView.startAnimation(Motion.load(getActivity(), R.anim.vibration_ecran));
            }

        });
    }
}
