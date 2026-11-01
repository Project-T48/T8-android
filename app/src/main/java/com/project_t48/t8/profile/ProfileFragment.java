package com.project_t48.t8.profile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.databinding.InflaterCompteUserBinding;
import com.project_t48.t8.fonction.fonctionDate;
import com.projectt48.T6.enums.enumRefUserUpdate;

/**
 * L'onglet Compte du profil : le nom, la signature, l'adresse de connexion, les dates et la lecture des
 * contenus signalés de l'utilisateur connecté. C'est le seul onglet qui modifie le profil, par
 * {@link ModifyUserPopup}.
 *
 * <p>Il écrit ce que {@link ProfileViewModel#account()} lui donne. Une modification confirmée par le serveur
 * arrive par le même chemin : le compte change, l'onglet se réécrit et ferme la fenêtre qui l'avait
 * demandée. Il n'y a plus de vue statique (AD-130) ni de parcours des fragments pour l'atteindre (AD-131).
 */
public class ProfileFragment extends Fragment {

    /**
     * Les vues de l'onglet, de {@link #onCreateView} à {@link #onDestroyView}.
     */
    @Nullable
    private InflaterCompteUserBinding views;
    /**
     * La fenêtre de modification : elle vit avec la vue et se ferme avec elle.
     */
    @Nullable
    private ModifyUserPopup popup;

    @NonNull
    public static ProfileFragment newInstance() {
        return new ProfileFragment();
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        views = InflaterCompteUserBinding.inflate(inflater, container, false);
        return views.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        views.dateNaissanceLabel.setText(R.string.bienvenue_date_naissance);
        views.DateInscriptionLabel.setText(R.string.bienvenue_date_inscription);
        // la lecture se montre, elle ne se change que par la fenêtre de modification
        views.Read13Circle.setClickable(false);

        // la fenêtre se pose à l'angle de la vue du compte
        final ModifyUserPopup modify = new ModifyUserPopup(views.layoutUser, T8Context.session());
        popup = modify;
        final ProfileViewModel model = ProfileViewModel.of(this);
        views.modifName.setOnClickListener(v -> {
            final ProfileAccount account = model.account().getValue();
            if (account != null) modify.editText(enumRefUserUpdate.name, account.idUser(), account.name());
        });
        views.modifSignature.setOnClickListener(v -> {
            final ProfileAccount account = model.account().getValue();
            if (account != null) modify.editText(enumRefUserUpdate.signature, account.idUser(), account.signature());
        });
        views.modifRead13Circle.setOnClickListener(v -> {
            final ProfileAccount account = model.account().getValue();
            if (account != null) modify.editCheck(enumRefUserUpdate.read13Circle, account.idUser(), account.read13Circle());
        });
        model.account().observe(getViewLifecycleOwner(), this::bind);
    }

    /**
     * La fenêtre de modification est fermée avec la vue : le fragment peut lui survivre (pile arrière,
     * page hors écran) et ne doit retenir ni l'activité ni une fenêtre détruite.
     */
    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (popup != null) {
            popup.dismiss();
            popup = null;
        }
        views = null;
    }

    /**
     * Écrit le compte, et ferme la fenêtre de modification si elle est ouverte : le compte ne change que
     * si le serveur a confirmé la modification demandée.
     */
    private void bind(@NonNull ProfileAccount account) {
        if (views == null) return;
        if (popup != null) popup.dismiss();

        views.NameUser.setText(account.name());
        views.Signature.setText(account.signature());
        views.identifiantUser.setText(account.email());
        views.idUser.setText(account.idUser());
        views.Read13Circle.setChecked(account.read13Circle());

        final fonctionDate dates = new fonctionDate(views.getRoot().getContext());
        if (account.hasBirthDate()) {
            views.dateNaissance.setVisibility(View.VISIBLE);
            views.dateNaissanceLabel.setVisibility(View.VISIBLE);
            dates.DateDynamiqueForTexView(account.birthDate(), views.dateNaissance, false);
        } else {
            views.dateNaissance.setVisibility(View.GONE);
            views.dateNaissanceLabel.setVisibility(View.GONE);
        }
        if (account.registrationDate() != null) {
            dates.DateDynamiqueForTexView(account.registrationDate(), views.DateInscription, false);
        }
    }
}
