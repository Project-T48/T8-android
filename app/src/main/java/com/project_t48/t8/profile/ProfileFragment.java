package com.project_t48.t8.profile;

import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CompoundButton;
import android.widget.ImageButton;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.databinding.InflaterCompteUserBinding;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.T9Switch;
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
 *
 * <p>v2 (HiF INTERFACE-V2-PARTIES.md, part 6): the account in a glass card, the edit actions as round micro-cards;
 * the reading of the 13th circle is a T9 switch in its own card, which asks before sending (owner, 2026-12-01) and
 * goes back to the account when the change is not accepted.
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
    /** True while the page writes the switch itself: only a touch of the user asks for a change. */
    private boolean binding;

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
        dress(views);
        views.dateNaissanceLabel.setText(R.string.bienvenue_date_naissance);
        views.DateInscriptionLabel.setText(R.string.bienvenue_date_inscription);

        final ModifyUserPopup modify = new ModifyUserPopup(requireContext(), T8Context.session());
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
        // the switch asks; it shows the account again when the change is cancelled or refused
        views.Read13Circle.setOnCheckedChangeListener((CompoundButton button, boolean wanted) -> {
            if (binding) return;
            final ProfileAccount account = model.account().getValue();
            if (account == null || account.read13Circle() == wanted) {
                showRead13(account);
                return;
            }
            modify.confirmCheck(account.idUser(), wanted, () -> showRead13(model.account().getValue()));
        });
        model.account().observe(getViewLifecycleOwner(), this::bind);
    }

    /** The glass of the page: two cards, the edit actions and the identifier as micro-cards, the T9 switch. */
    private static void dress(@NonNull InflaterCompteUserBinding views) {
        final Look look = Look.of(views.getRoot().getContext());
        views.layoutUser.setBackground(look.card(false));
        views.profileRead13Card.setBackground(look.card(false));
        views.idUser.setBackground(look.micro(false));
        for (ImageButton edit : new ImageButton[]{views.modifName, views.modifSignature}) {
            // a square of 48 dp with the pill radius: a round micro-card
            edit.setBackground(look.pressable(look.micro(true)));
            edit.setImageTintList(ColorStateList.valueOf(look.ambiance().accent()));
        }
        T9Switch.dress(views.Read13Circle);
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

    /** Writes the reading held by the account on the switch, without asking for a change. */
    private void showRead13(@Nullable ProfileAccount account) {
        if (views == null || account == null) return;
        binding = true;
        views.Read13Circle.setChecked(account.read13Circle());
        binding = false;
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
        showRead13(account);

        final fonctionDate dates = new fonctionDate(views.getRoot().getContext());
        if (account.hasBirthDate()) {
            views.dateNaissance.setVisibility(View.VISIBLE);
            views.dateNaissanceLabel.setVisibility(View.VISIBLE);
            dates.DateDynamiqueForTexView(account.birthDate(), views.dateNaissance, false, false);
        } else {
            views.dateNaissance.setVisibility(View.GONE);
            views.dateNaissanceLabel.setVisibility(View.GONE);
        }
        if (account.registrationDate() != null) {
            dates.DateDynamiqueForTexView(account.registrationDate(), views.DateInscription, false);
        }
    }
}
