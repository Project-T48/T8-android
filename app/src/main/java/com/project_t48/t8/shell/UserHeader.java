package com.project_t48.t8.shell;

import com.project_t48.t8.client.AppAccount;
import android.graphics.Color;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.PointsText;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.session.ChatSession;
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
     * La session de chat : le nom de l'utilisateur connecté se lit dans son annuaire.
     */
    @NonNull
    private final ChatSession session;

    /**
     * Câble l'en-tête et y écrit le nom et les points connus.
     *
     * @param header  la vue {@code header_menu}
     * @param session la session de chat du processus
     */
    public UserHeader(@NonNull View header, @NonNull ChatSession session) {
        this.session = session;
        name = header.findViewById(R.id.nav_header_name_user);
        points = header.findViewById(R.id.nav_header_point_user);
        // l'en-tête est posé sur une photo : le texte est blanc dans les deux thèmes
        name.setTextColor(Color.WHITE);
        points.setTextColor(Color.WHITE);

        final var currentUser = session.users().await(fonctionUserPreferences.getIdUserCurrent());
        if (currentUser != null) name.setText(currentUser.getName());
        refreshPoints();
    }

    /**
     * Relit le solde de points.
     */
    public void refreshPoints() {
        points.setText(PointsText.format(points.getResources(), (float) AppAccount.state().points()));
    }

    /**
     * Applique un changement de profil reçu du flux. Le flux annonce aussi ceux des autres membres :
     * l'en-tête n'affiche que le nom de l'utilisateur connecté.
     */
    public void onUserUpdate(@NonNull modelUserUpdate update) {
        if (update.getRefUpdate() != enumRefUserUpdate.name) return;
        if (!fonctionUserPreferences.getIdUserCurrent().equals(update.getIdUser())) return;
        final var user = session.users().await(update.getIdUser());
        if (user != null) name.setText(user.getName());
    }
}
