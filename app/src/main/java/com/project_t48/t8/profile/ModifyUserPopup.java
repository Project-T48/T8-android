package com.project_t48.t8.profile;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupWindow;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.databinding.ContentBlockModifUserBinding;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.session.ChatSession;
import com.project_t48.t8.webSocket.webSocketHiF;
import com.projectt48.T6.enums.enumRefUserUpdate;
import com.projectt48.T6.model.modelUserUpdate;

/**
 * La fenêtre qui modifie le nom, la signature ou la lecture des contenus signalés (13ème cercle) de
 * l'utilisateur connecté. Seul l'onglet Compte l'ouvre.
 *
 * <p>Elle se pose en haut de la vue qui la porte ({@code anchor}) et vit avec elle : l'onglet la ferme
 * en perdant sa vue. Le nom et la signature se saisissent ({@link #editText}), la lecture se coche
 * ({@link #editCheck}) ; le bouton envoie la modification au serveur par HTTP, puis la diffuse aux autres
 * sessions par le flux. L'affichage du profil ne change pas ici : il suit la confirmation que le flux
 * renvoie (voir {@code ProfileViewModel}).
 *
 * <p>Sans service global prêt l'envoi échouerait : la fenêtre ne s'ouvre pas, un dialogue le dit. Un
 * refus du serveur ou une panne laisse la fenêtre ouverte pour un nouvel essai, et le dit par un toast
 * (un {@code Snackbar} serait caché derrière cette fenêtre, qui prend le focus).
 */
public final class ModifyUserPopup {

    /**
     * Les retours par lesquels le serveur nomme ce qu'il a refusé ; tout autre retour vaut acceptation.
     */
    private static final String REFUSED_REF = "refNoExist", REFUSED_USER = "userNoExist", REFUSED_INTERNAL = "internal";

    @NonNull
    private final View anchor;
    /**
     * La session de chat : elle dit si le flux est ouvert, sans quoi la modification ne partirait pas.
     */
    @NonNull
    private final ChatSession session;
    @Nullable
    private PopupWindow window;
    @Nullable
    private ContentBlockModifUserBinding views;

    /**
     * @param anchor  la vue qui porte la fenêtre : elle se pose à son angle haut-gauche
     * @param session la session de chat du processus
     */
    public ModifyUserPopup(@NonNull View anchor, @NonNull ChatSession session) {
        this.anchor = anchor;
        this.session = session;
    }

    /**
     * Le retour du serveur à une modification est-il un refus ?
     */
    static boolean isRefused(@Nullable String reply) {
        return REFUSED_REF.equals(reply) || REFUSED_USER.equals(reply) || REFUSED_INTERNAL.equals(reply);
    }

    /**
     * Le texte qui nomme ce que la fenêtre modifie, ou 0 pour une modification qu'elle ne propose pas.
     */
    @StringRes
    static int label(@NonNull enumRefUserUpdate ref) {
        return switch (ref) {
            case name -> R.string.change_name;
            case signature -> R.string.change_signe;
            case read13Circle -> R.string.change_read13_circle;
            default -> 0;
        };
    }

    public boolean isShowing() {
        return window != null && window.isShowing();
    }

    /**
     * Ferme la fenêtre si elle est ouverte.
     */
    public void dismiss() {
        if (window != null && window.isShowing()) window.dismiss();
    }

    /**
     * Propose de saisir le nom ou la signature.
     *
     * @param ref      {@code name} ou {@code signature}
     * @param idUser   l'utilisateur modifié
     * @param oldValue la valeur actuelle, proposée dans le champ
     */
    public void editText(@NonNull enumRefUserUpdate ref, @NonNull String idUser, @Nullable String oldValue) {
        final ContentBlockModifUserBinding form = open();
        if (form == null) return;
        form.modifText.setVisibility(View.VISIBLE);
        form.modifText.setText(oldValue != null ? oldValue : "");
        form.modifCheckbox.setVisibility(View.GONE);
        setLabel(form, ref, R.id.modifText);

        final modelUserUpdate update = update(ref, idUser);
        form.buttonModif.setText(R.string.button_submit);
        form.buttonModif.setOnClickListener(v -> {
            update.setValueUpdate(form.modifText.getText().toString());
            send(update);
        });
    }

    /**
     * Propose de cocher ou décocher la lecture des contenus signalés.
     *
     * @param ref      {@code read13Circle}
     * @param idUser   l'utilisateur modifié
     * @param oldValue la valeur actuelle, proposée dans la case
     */
    public void editCheck(@NonNull enumRefUserUpdate ref, @NonNull String idUser, boolean oldValue) {
        final ContentBlockModifUserBinding form = open();
        if (form == null) return;
        form.modifText.setVisibility(View.GONE);
        form.modifCheckbox.setVisibility(View.VISIBLE);
        form.modifCheckbox.setChecked(oldValue);
        setLabel(form, ref, R.id.modifCheckbox);

        final modelUserUpdate update = update(ref, idUser);
        form.buttonModif.setText(R.string.button_submit);
        form.buttonModif.setOnClickListener(v -> {
            update.setValueUpdate(String.valueOf(form.modifCheckbox.isChecked()));
            send(update);
        });
    }

    /**
     * Nomme la modification et relie ce libellé au champ qu'il décrit (pour les lecteurs d'écran).
     */
    private static void setLabel(@NonNull ContentBlockModifUserBinding form, @NonNull enumRefUserUpdate ref, @IdRes int field) {
        final int label = label(ref);
        if (label != 0) form.labelModifView.setText(label);
        form.labelModifView.setLabelFor(field);
    }

    @NonNull
    private static modelUserUpdate update(@NonNull enumRefUserUpdate ref, @NonNull String idUser) {
        final modelUserUpdate update = new modelUserUpdate();
        update.setIdUser(idUser);
        update.setRefUpdate(ref);
        return update;
    }

    /**
     * Ouvre la fenêtre si elle ne l'est pas, ou rend celle qui l'est. {@code null} quand elle ne peut pas
     * s'ouvrir : la vue qui la porte n'est plus à l'écran, ou le service global n'est pas prêt.
     */
    @Nullable
    private ContentBlockModifUserBinding open() {
        if (!anchor.isAttachedToWindow()) return null;
        if (!session.isStreamOpen()) {
            new fonctionT8Dialog(anchor.getContext()).popupInfo(R.string.error_service_missing_title,
                    R.string.error_service_missing_profile, false).show();
            return null;
        }
        if (window != null && window.isShowing() && views != null) return views;

        final Rect where = fonctionModificationInterface.locateView(anchor);
        if (where == null) return null;
        final ContentBlockModifUserBinding form = ContentBlockModifUserBinding.inflate(LayoutInflater.from(anchor.getContext()));
        final PopupWindow popup = new PopupWindow(form.getRoot(), ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        popup.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        popup.setOutsideTouchable(true);
        popup.setFocusable(true);
        // chaque ouverture choisit ce qu'elle montre : ni le champ ni la case ne sont là d'avance
        form.modifCheckbox.setVisibility(View.GONE);
        form.modifText.setVisibility(View.GONE);
        popup.showAtLocation(anchor, Gravity.TOP | Gravity.START, where.left, where.top);
        window = popup;
        views = form;
        return form;
    }

    /**
     * Envoie la modification. Le contexte d'application est pris ici : la réponse arrive plus tard, quand
     * l'écran peut déjà être parti.
     */
    private void send(@NonNull modelUserUpdate update) {
        final Context application = anchor.getContext().getApplicationContext();

        t8Call.run(() -> t8Client.get(application).users().updateProfile(
                        update.getIdUser(), update.getRefUpdate(), update.getValueUpdate()),
                new t8Call.onResult<String>() {
                    @Override
                    public void onSuccess(String reply) {
                        // seule une modification acceptée mérite d'être diffusée aux autres sessions
                        if (isRefused(reply)) {
                            failed(application);
                            return;
                        }
                        update.setKeyForUpdate(fonctionUserPreferences.getPrivateKeyUser().getKeyUpdate());
                        webSocketHiF.sendMsgUpdateUser(update);
                        dismiss();
                    }

                    @Override
                    public void onFailure(@Nullable String reason) {
                        failed(application);
                    }
                });
    }

    /**
     * La modification n'est pas passée : la fenêtre reste ouverte pour un nouvel essai.
     */
    private static void failed(@NonNull Context context) {
        fonctionSnackBarService.make(context, R.string.error_text_inconnue, Snackbar.LENGTH_LONG).show();
    }
}
