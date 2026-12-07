package com.project_t48.t8.fragment;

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
     * Le bouton de validation de l'activité hôte, relu à chaque reprise.
     */
    @Nullable
    private Button validation;
    private ViewGroup rootView;
    private TextView message;
    private EditText identifiant_edit;
    private EditText password_edit;
    /** La connexion par T10-rest en cours, s'il y en a une. */
    @Nullable
    private RestLoginFlow restFlow;

    /**
     * Constructeur sans argument : le FragmentManager recrée le fragment par réflexion après une rotation
     * ou un changement de thème.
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
     * Traduit la décision du serveur en message lisible.
     *
     * <p>L'ancien protocole ne savait dire que « mauvais mot de passe ». T10 distingue : un compte
     * verrouillé après trop de tentatives n'est pas un identifiant erroné, et l'utilisateur n'a pas
     * à réessayer trois fois pour le découvrir.
     */
    private int messageErreur(@Nullable String raison) {
        if (raison == null) return R.string.connect_error_user;
        return switch (raison) {
            case "invalid" -> R.string.login_error_invalid;
            case "locked" -> R.string.login_error_locked;
            case "blocked" -> R.string.login_error_blocked;
            case "otp" -> R.string.login_error_otp;
            case "loginDisabled", "systemDisabled" -> R.string.login_error_disabled;
            // T10 doit encore une étape au compte (mot de passe à remplacer, clés de secours...) : elle se fait
            // dans un navigateur, sur le site
            case "arrivalRequired" -> R.string.login_error_arrival_required;
            case "network" -> R.string.login_error_network;
            case "pendingExpired" -> R.string.login_error_pending_expired;
            case "keysNotNoted" -> R.string.login_error_keys_not_noted;
            case "cancelled" -> R.string.login_error_cancelled;
            // T10 opened the session, HiF refuses it: its journal and console give T10's reason (HiF beta-72)
            case "session", "renewalRefused" -> R.string.login_error_session;
            // the account is still arriving from another server (HiF IDENTITY.md §5.4): not here yet
            case "arriving" -> R.string.login_error_arriving;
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
     * La connexion par T10-rest ({@link RestLoginFlow}) : second facteur, étape de navigateur et ordres en attente se
     * passent dans l'application. Le profil T8 se lit ensuite chez HiF avec le jeton de T10 ({@code selectUserProfile}).
     */
    private void loginByRest(@NonNull String email, @NonNull String motDePasse,
                             @NonNull fonctionDisposeProgressButton disposeProgressButton) {
        if (restFlow != null) restFlow.stop();
        restFlow = new RestLoginFlow(requireActivity(), t8Rest.get(requireContext()), new RestLoginFlow.Listener() {
            @Override
            public void opened() {
                // la session de T10 est ouverte et rangée : le profil T8 se lit chez HiF avec son jeton
                t8Call.run(() -> t8Client.get(T8Context.getAppContext()).accounts().profile(),
                        afterLogin(disposeProgressButton, motDePasse, LoginTrace.STAGE_PROFILE));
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

    /** Le motif d'un échec à l'écran ; rien si l'écran est déjà parti (la réponse arrive après lui). */
    private void showFailure(@NonNull fonctionDisposeProgressButton disposeProgressButton, @NonNull String stage,
                             @Nullable String raison) {
        // the reason and the stage it was born at in Logcat (tag T8Login), even when the screen is gone
        LoginTrace.refused(stage, raison);
        if (!isAdded() || getActivity() == null) return;
        disposeProgressButton.Dispose();
        final int text = messageErreur(raison);
        message.setText(text == R.string.connect_error_user && raison != null
                ? getString(R.string.login_error_other, raison) : getString(text));
        message.setTextColor(ContextCompat.getColor(getActivity(), R.color.v2_error));
        rootView.startAnimation(Motion.load(getActivity(), R.anim.vibration_ecran));
    }

    /**
     * Ce qui suit une connexion réussie, par mot de passe comme par T10-rest : le profil T8 rangé, puis l'application.
     */
    private t8Call.onResult<modelUserExtra> afterLogin(@NonNull fonctionDisposeProgressButton disposeProgressButton,
                                                       @NonNull String motDePasse, @NonNull String stage) {
        return new t8Call.onResult<modelUserExtra>() {

            @Override
            public void onSuccess(modelUserExtra user) {
                // Une session expirée laisse sur le disque les données du compte qui s'y
                // était connecté : si c'est un autre compte qui se connecte, il ne doit pas
                // en hériter. Le même compte, lui, retrouve ses données. Avant de ranger le
                // profil du nouveau, que cet effacement emporterait. Les envois en attente
                // sont laissés : celui d'une photo d'inscription toute fraîche est peut-être
                // en cours.
                if (com.projectt48.T7.account.AccountState.shouldPurgeOnLogin(
                        fonctionUserPreferences.getIdUserCurrent(), user.getIdUser())) {
                    AccountDataPurge.run(T8Context.getAppContext(), false);
                }
                // le jeton de session est déjà rangé par T7 ; il ne reste que le
                // profil à mémoriser
                fonctionUserPreferences.setUsersExtra(user);
                // rien du compte précédent ne doit rester en mémoire : un rappel tardif de
                // l'ancien flux a pu y écrire après la déconnexion
                T8Context.session().clear();
                fonctionUserPreferences.setIdUserCurrent(user.getIdUser());
                LoginTrace.step("profil rangé, application ouverte");
                // the identity kept for an emergency and this device's key registered in the card (§5.7)
                com.project_t48.t8.identity.AppMigration.afterLogin(motDePasse);

                // la session est ouverte et le profil rangé même si l'écran est parti entre-temps (écran tourné,
                // application quittée) : l'application s'ouvre alors depuis le contexte de l'application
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
                showFailure(disposeProgressButton, stage, raison);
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

                // Le mot de passe part tel quel dans le canal chiffré : c'est le serveur qui le
                // hache, avec sel et coût. L'empreinte SHA-512 que le client calculait traversait
                // la politique de mot de passe sans la respecter.
                t8Call.run(() -> t8Client.get(getActivity()).accounts().login(email, motDePasse),
                        afterLogin(disposeProgressButton, motDePasse, LoginTrace.STAGE_PASSWORD));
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
