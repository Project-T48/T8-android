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
 * <p>Il n'achète rien. Quand le flux apprend que les cercles de l'utilisateur ont changé
 * ({@link CircleChangeWatcher}, AD-143), l'état partagé relit le cercle ({@link ProfileViewModel#circleChanged()}) :
 * l'onglet Cercle se réécrit, et cet onglet refait sa liste, que l'adaptateur relève une fois à sa création.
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
        // un changement de cercle annoncé après l'ouverture : la liste est relevée de nouveau. La première
        // valeur (celle de l'ouverture) est déjà montrée par showPurchase.
        final boolean[] first = {true};
        ProfileViewModel.of(this).circle().observe(getViewLifecycleOwner(), circle -> {
            if (first[0]) {
                first[0] = false;
                return;
            }
            if (views != null) views.purchaseAndItem.setAdapter(
                    new adapterPurchaseCircleUser(requireActivity(), T8Context.session(), views.purchaseAndItem));
        });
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

        final adapterPurchaseCircleUser purchases = new adapterPurchaseCircleUser(getActivity(), T8Context.session(), list);
        list.setLayoutManager(new LinearLayoutManager(getContext(), LinearLayoutManager.HORIZONTAL, false));
        list.setAdapter(purchases);
        new fonctionModificationInterface(getContext(), getActivity()).playCircleAnimation(list, list.getBackground(),
                null, false, true, () -> list.setVisibility(View.VISIBLE));
    }
}
