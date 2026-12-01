package com.project_t48.t8.profile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.project_t48.t8.R;
import com.project_t48.t8.databinding.InflaterCircleUserBinding;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.fonction.StringSource;

/**
 * L'onglet Cercle du profil : le nom du cercle et les avantages du cercle courant.
 *
 * <p>Il écrit ce que {@link ProfileViewModel#circle()} lui donne, à l'ouverture comme à chaque changement
 * de cercle : le même remplissage sert aux deux, et aucune autre classe n'atteint ses vues (le rappel
 * d'achat de l'onglet Achats passait par une vue que cet onglet n'avait pas : AD-134).
 *
 * <p>v2 (HiF INTERFACE-V2-PARTIES.md, part 6): the circle in a glass card, its name as a chip of the ambiance, the
 * advantages in a second card. The balance of points left this page for the header of the profile, above the pills,
 * as on « Moi ».
 */
public class CircleRulesFragment extends Fragment {

    /**
     * Les vues de l'onglet, de {@link #onCreateView} à {@link #onDestroyView} : le fragment peut survivre
     * à sa vue (pile arrière, page hors écran) et ne doit retenir ni l'activité ni ses vues.
     */
    @Nullable
    private InflaterCircleUserBinding views;

    @NonNull
    public static CircleRulesFragment newInstance() {
        return new CircleRulesFragment();
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        views = InflaterCircleUserBinding.inflate(inflater, container, false);
        return views.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        final Look look = Look.of(view.getContext());
        views.layoutCircle.setBackground(look.card(false));
        views.circleAdvantagesCard.setBackground(look.card(false));
        views.nameOfCircle.setBackground(look.chip());
        views.labelInfoCircleBienvenue.setText(R.string.bienvenue_cercle);
        ProfileViewModel.of(this).circle().observe(getViewLifecycleOwner(), this::bind);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        views = null;
    }

    /**
     * Remplit l'écran (nom, avantages). Le bloc d'avantages est remontré avant d'être éventuellement
     * masqué, puisqu'un nouvel achat peut le remplir.
     */
    private void bind(@NonNull ProfileCircle circle) {
        if (views == null) return;
        final CircleRulesFormatter.Summary summary = CircleRulesFormatter.format(
                StringSource.of(views.getRoot().getContext()), circle.rules());
        views.nameOfCircle.setText(summary.circleName());
        showBlock(views.labelAvantageCircle, views.avantageCircle, summary.current());
    }

    /**
     * Un bloc d'avantages avec son libellé : le texte s'il y en a, sinon « aucun avantage » et le bloc masqué.
     */
    private static void showBlock(@NonNull TextView label, @NonNull TextView block, @NonNull String text) {
        label.setText(text.isEmpty() ? R.string.bienvenue_avantage_none : R.string.bienvenue_avantage);
        if (text.isEmpty()) {
            block.setVisibility(View.GONE);
        } else {
            block.setVisibility(View.VISIBLE);
            block.setText(text);
        }
    }
}
