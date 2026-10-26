package com.project_t48.t8.shell;

import static com.project_t48.t8.model.modelCommonWs.getUserService;

import android.graphics.Color;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.PointsText;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.enums.enumRefUserUpdate;
import com.projectt48.T6.model.modelUserUpdate;

/**
 * Le nom et les points de l'utilisateur connecté, dans l'en-tête du tiroir.
 *
 * <p>Tout se passe sur le fil d'affichage : l'écran principal y renvoie les rappels du flux et du
 * minuteur avant d'appeler ici.
 */
public final class UserHeader {

    private final TextView name;
    private final TextView points;

    /**
     * Câble l'en-tête et y écrit le nom et les points connus.
     *
     * @param header la vue {@code header_menu}
     */
    public UserHeader(@NonNull View header) {
        name = header.findViewById(R.id.nav_header_name_user);
        points = header.findViewById(R.id.nav_header_point_user);
        // l'en-tête est posé sur une photo : le texte est blanc dans les deux thèmes
        name.setTextColor(Color.WHITE);
        points.setTextColor(Color.WHITE);

        final var currentUser = getUserService(fonctionUserPreferences.getIdUserCurrent());
        if (currentUser != null) name.setText(currentUser.getName());
        refreshPoints();
    }

    /**
     * Relit le solde de points.
     */
    public void refreshPoints() {
        points.setText(PointsText.format(points.getResources(), fonctionUserPreferences.getPoints()));
    }

    /**
     * Applique un changement de profil reçu du flux. Le flux annonce aussi ceux des autres membres :
     * l'en-tête n'affiche que le nom de l'utilisateur connecté.
     */
    public void onUserUpdate(@NonNull modelUserUpdate update) {
        if (update.getRefUpdate() != enumRefUserUpdate.name) return;
        if (!fonctionUserPreferences.getIdUserCurrent().equals(update.getIdUser())) return;
        final var user = getUserService(update.getIdUser());
        if (user != null) name.setText(user.getName());
    }
}
