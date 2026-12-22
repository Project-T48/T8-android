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
 * The profile's « Cercle » tab: the circle's name and the benefits of the current circle.
 *
 * <p>It writes what {@link ProfileViewModel#circle()} gives it, on opening as at each circle change: the same filling
 * serves both, and no other class reaches its views (the purchase callback of the « Achats » tab went through a view
 * this tab did not have: AD-134).
 *
 * <p>v2 (HiF INTERFACE-V2-PARTIES.md, part 6): the circle in a glass card, its name as a chip of the ambiance, the
 * advantages in a second card. The balance of points left this page for the header of the profile, above the pills,
 * as on « Moi ».
 */
public class CircleRulesFragment extends Fragment {

    /**
     * The tab's views, from {@link #onCreateView} to {@link #onDestroyView}: the fragment may outlive its view (back
     * stack, page off the screen) and must retain neither the activity nor its views.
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
     * Fills the screen (name, benefits). The benefits block is shown again before possibly being hidden, since a new
     * purchase may fill it.
     */
    private void bind(@NonNull ProfileCircle circle) {
        if (views == null) return;
        final CircleRulesFormatter.Summary summary = CircleRulesFormatter.format(
                StringSource.of(views.getRoot().getContext()), circle.rules());
        views.nameOfCircle.setText(summary.circleName());
        showBlock(views.labelAvantageCircle, views.avantageCircle, summary.current());
    }

    /**
     * A benefits block with its label: the text if there is one, otherwise « aucun avantage » and the block hidden.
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
