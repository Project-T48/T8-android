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
import com.project_t48.t8.fonction.PointsText;
import com.project_t48.t8.fonction.StringSource;

/**
 * L'onglet Cercle du profil : le nom du cercle, les avantages du cercle courant et de l'ancien, et le
 * solde de points.
 *
 * <p>Il écrit ce que {@link ProfileViewModel#circle()} lui donne, à l'ouverture comme à chaque changement
 * de cercle : le même remplissage sert aux deux, et aucune autre classe n'atteint ses vues (le rappel
 * d'achat de l'onglet Achats passait par une vue que cet onglet n'avait pas : AD-134).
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
        views.labelInfoCircleBienvenue.setText(R.string.bienvenue_cercle);
        ProfileViewModel.of(this).circle().observe(getViewLifecycleOwner(), this::bind);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        views = null;
    }

    /**
     * Remplit l'écran (nom, avantages, points). Les deux blocs d'avantages sont remontrés avant d'être
     * éventuellement masqués, puisqu'un nouvel achat peut en faire apparaître un.
     */
    private void bind(@NonNull ProfileCircle circle) {
        if (views == null) return;
        final CircleRulesFormatter.Summary summary = CircleRulesFormatter.format(
                StringSource.of(views.getRoot().getContext()), circle.rules());
        views.nameOfCircle.setText(summary.circleName());
        showBlock(views.labelAvantageCircle, views.avantageCircle, summary.current());
        showBlock(views.labelAvantageLegacyCircle, views.avantageLegacyCircle, summary.legacy());
        views.nbPointUser.setText(PointsText.format(views.nbPointUser.getResources(), circle.points()));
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
