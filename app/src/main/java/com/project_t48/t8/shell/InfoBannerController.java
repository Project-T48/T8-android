package com.project_t48.t8.shell;

import android.app.Activity;
import android.view.View;
import android.widget.ImageButton;
import android.widget.ImageView;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterInfoT8;
import com.project_t48.t8.fonction.fonctionCallHandlerSecure;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.model.modelInfoT8;

import java.util.ArrayList;

/**
 * Le bandeau d'information de T8 : un bouton, en haut à droite de l'écran principal, qui déplie la
 * liste des cartes (erreurs, nouveautés) que l'application a à dire.
 *
 * <p>Les cartes viennent de n'importe quel fil ; elles se posent sur le fil d'affichage. Le bandeau
 * démarre replié ; le bouton prend une teinte propre au thème tant qu'une carte attend d'être lue, et
 * redevient blanc quand le bandeau se replie.
 */
public final class InfoBannerController {

    private final ImageButton button;
    private final ImageView triangle;
    private final RecyclerView list;
    private final adapterInfoT8 adapter;

    /**
     * Câble le bandeau de l'écran principal : ses trois vues sont cherchées dans l'activité.
     */
    public InfoBannerController(@NonNull Activity activity) {
        triangle = activity.findViewById(R.id.triangle_info_T8);
        fonctionUserPreferences.ApplyThemeForView(triangle, R.color.color_Blue_Grey_var_2);

        list = activity.findViewById(R.id.ListtViewInfoT8);
        fonctionUserPreferences.ApplyThemeForView(list, R.color.color_Blue_Grey_var_2);
        adapter = new adapterInfoT8(activity, new ArrayList<>());
        list.setLayoutManager(new LinearLayoutManager(activity, LinearLayoutManager.VERTICAL, false));
        list.setAdapter(adapter);

        triangle.setVisibility(View.GONE);
        list.setVisibility(View.GONE);

        button = activity.findViewById(R.id.button_recyclerViewStateT8);
        fonctionUserPreferences.ApplyThemeForView(button, R.color.color_White);
        button.setOnClickListener(view -> toggle());
    }

    /**
     * Ajoute une carte au bandeau.
     *
     * @param imageFond    l'image de la carte
     * @param titre        son titre
     * @param info         son texte
     * @param listener     ce que fait le bouton d'action de la carte, ou {@code null} s'il n'y en a pas
     * @param infoListener le texte de ce bouton
     */
    public void add(@DrawableRes int imageFond, @NonNull String titre, @NonNull String info,
                    @Nullable View.OnClickListener listener, @Nullable String infoListener) {
        fonctionCallHandlerSecure.runOnUiThread(() -> {
            // une carte attend : le bouton se teinte, pour qu'on la voie même bandeau replié
            fonctionUserPreferences.ApplyThemeForView(button, fonctionUserPreferences.isDarkTheme()
                    ? R.color.background_menu_DarkTheme : R.color.background_menu_clearTheme);
            final modelInfoT8 card = new modelInfoT8();
            card.setImageFond(imageFond);
            card.setInfo(info);
            card.setTitre(titre);
            card.setListener(listener);
            card.setInfoListener(infoListener);
            adapter.add(card);
        });
    }

    private void toggle() {
        if (list.getVisibility() == View.VISIBLE) {
            fonctionUserPreferences.ApplyThemeForView(button, R.color.color_White);
            triangle.setVisibility(View.GONE);
            list.setVisibility(View.GONE);
        } else {
            triangle.setVisibility(View.VISIBLE);
            list.setVisibility(View.VISIBLE);
        }
    }
}
