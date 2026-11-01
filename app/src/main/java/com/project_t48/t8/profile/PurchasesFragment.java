package com.project_t48.t8.profile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.adapter.adapterPurchaseCircleUser;
import com.project_t48.t8.databinding.InflaterPurchaseCircleBinding;
import com.project_t48.t8.fonction.fonctionModificationInterface;

/**
 * L'onglet Achats du profil : la progression des points vers chaque cercle et ses articles. Il n'existe
 * que pour un utilisateur non sanctionné.
 *
 * <p>Il n'achète rien. Quand un achat changera le cercle, l'adaptateur le dira par son rappel, branché sur
 * {@link ProfileViewModel#circleChanged()} : c'est l'onglet Cercle, qui observe l'état partagé, qui se
 * réécrit (AD-134, AD-143). Aujourd'hui l'adaptateur n'appelle jamais ce rappel.
 */
public class PurchasesFragment extends Fragment {

    /**
     * Les vues de l'onglet, de {@link #onCreateView} à {@link #onDestroyView}.
     */
    @Nullable
    private InflaterPurchaseCircleBinding views;

    @NonNull
    public static PurchasesFragment newInstance() {
        return new PurchasesFragment();
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        views = InflaterPurchaseCircleBinding.inflate(inflater, container, false);
        return views.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // l'animation d'ouverture a besoin d'une vue attachée : elle part après l'affichage
        view.post(this::showPurchase);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        views = null;
    }

    private void showPurchase() {
        // la vue peut avoir été détruite entre la demande et l'exécution
        if (views == null || getActivity() == null) return;
        views.labelInfoPurchaseBienvenue.setText(R.string.bienvenue_purchase);
        views.nameOfPurchaseLabel.setText(R.string.bienvenue_avantage_purchase);
        final RecyclerView list = views.purchaseAndItem;
        list.setVisibility(View.GONE);

        final adapterPurchaseCircleUser purchases = new adapterPurchaseCircleUser(getActivity(), T8Context.session(), list,
                ProfileViewModel.of(this)::circleChanged);
        list.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        list.setAdapter(purchases);
        new fonctionModificationInterface(getContext(), getActivity()).playCircleAnimation(list, list.getBackground(),
                null, false, true, () -> list.setVisibility(View.VISIBLE));
    }
}
