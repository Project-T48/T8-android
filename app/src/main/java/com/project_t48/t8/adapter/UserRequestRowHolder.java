package com.project_t48.t8.adapter;

import static com.project_t48.t8.model.modelCommonWs.getKnownUser;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.UserAvatarLoader;
import com.project_t48.t8.fonction.Views;
import com.project_t48.t8.fonction.fonctionDisposeProgressButton;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.model.modelUserWs;

/**
 * La ligne d'un utilisateur dans une liste de groupe : une demande d'adhésion à un groupe privé
 * (onglet des demandes) ou un membre du groupe (fiche publique). Les deux listes la dessinaient chacune
 * avec leur copie du même code ; ici elle est écrite une fois.
 *
 * <p>La ligne a un titre, un sous-titre, l'avatar de l'utilisateur et deux boutons que seul le
 * propriétaire du groupe voit (bannir, accepter). Ce que disent le titre et le sous-titre, et quels
 * boutons paraissent, c'est à la liste de le décider : elle appelle {@link #bind} ou {@link #clear}, puis
 * {@link #setActions}.
 */
public final class UserRequestRowHolder extends RecyclerView.ViewHolder {

    /**
     * La taille demandée pour l'avatar d'une ligne (la vue en fait 50) : le double, comme avant, pour
     * rester net sur un écran dense.
     */
    private static final int AVATAR_DP = 100;

    /**
     * Ce que fait un bouton de la ligne. La position se lit au clic et non à la liaison : la liste a
     * pu changer entre-temps.
     */
    public interface OnAction {
        /**
         * @param progress l'indicateur d'attente du bouton cliqué
         * @param position la position de la ligne dans son adaptateur, à l'instant du clic
         */
        void run(@NonNull fonctionDisposeProgressButton progress, int position);
    }

    private final TextView title;
    private final TextView subtitle;
    private final ImageView photo;
    private final Button accept;
    private final Button banned;
    private final fonctionDisposeProgressButton disposeBanned;
    private final fonctionDisposeProgressButton disposeAccept;

    private UserRequestRowHolder(@NonNull View view) {
        super(view);
        title = view.findViewById(R.id.Title);
        subtitle = view.findViewById(R.id.Connected);
        photo = view.findViewById(R.id.PhotoUser);
        accept = view.findViewById(R.id.buttonAccept);
        banned = view.findViewById(R.id.buttonBanned);

        // les couleurs d'attente sont celles d'origine : « Bannir » vert, « Accepter » rouge clair
        // (AD-27 demande de les inverser, à valider à l'écran)
        final Context context = view.getContext();
        disposeBanned = new fonctionDisposeProgressButton(context, banned,
                ContextCompat.getColor(context, R.color.color_Green), 10, 8, true);
        disposeAccept = new fonctionDisposeProgressButton(context, accept,
                ContextCompat.getColor(context, R.color.color_Red_Light), 10, 8, true);

        fonctionUserPreferences.ApplyThemeForCardView(view.findViewById(R.id.cardViewGroup), -1);
        fonctionUserPreferences.ApplyThemeForView(view.findViewById(R.id.layoutBackround), -1);
        fonctionUserPreferences.ApplyThemeForView(title, -1);
        fonctionUserPreferences.ApplyThemeForView(subtitle, -1);
        fonctionUserPreferences.ApplyThemeForView(view.findViewById(R.id.Date), -1);
    }

    /**
     * Gonfle une ligne dans la liste donnée.
     *
     * @param inflater le gonfleur du contexte de la liste
     */
    @NonNull
    public static UserRequestRowHolder inflate(@NonNull LayoutInflater inflater, @NonNull ViewGroup parent) {
        return new UserRequestRowHolder(inflater.inflate(R.layout.item_request_private_group, parent, false));
    }

    /**
     * Ouvre la fiche publique de l'utilisateur. Le visiteur est l'utilisateur courant et la cible celui
     * de la ligne : le même profil des deux côtés ferait afficher la fiche d'un autre comme celle de son
     * propre profil. Sans le profil courant, rien ne s'ouvre.
     *
     * @param anchor la vue sous laquelle la fiche se pose
     */
    public static void openProfile(@NonNull Context context, @NonNull View anchor, @NonNull modelUserWs target) {
        final modelUserWs me = getKnownUser(fonctionUserPreferences.getIdUserCurrent());
        if (me != null) new fonctionT8Dialog(context).dialogInfoPublic(anchor, me, target, null, null, null);
    }

    /**
     * Montre l'utilisateur dans la ligne. L'avatar de la ligne recyclée n'est pas gardé pendant le
     * téléchargement du nouveau.
     *
     * @param onAvatarClick ce que fait le clic sur l'avatar
     */
    public void bind(@NonNull modelUserWs user, @NonNull CharSequence titleText,
                     @Nullable CharSequence subtitleText, @NonNull View.OnClickListener onAvatarClick) {
        title.setText(titleText);
        subtitle.setText(subtitleText);
        UserAvatarLoader.load(photo, user, AVATAR_DP);
        photo.setOnClickListener(onAvatarClick);
    }

    /**
     * Vide la ligne : le profil de l'utilisateur (ou le groupe) manque encore. Une ligne vide n'a ni
     * avatar ni action, et ne garde rien de l'élément qu'elle montrait avant.
     *
     * @param subtitleText ce que la ligne dit malgré tout, ou {@code null}
     */
    public void clear(@Nullable CharSequence subtitleText) {
        title.setText("");
        subtitle.setText(subtitleText);
        UserAvatarLoader.clear(photo);
        photo.setOnClickListener(null);
        setActions(false, false, null, null);
    }

    /**
     * Montre ou masque les deux boutons, à chaque liaison : une ligne recyclée repart de l'état par
     * défaut, et un bouton masqué pour un élément ne doit pas le rester pour le suivant.
     *
     * @param canBan    montrer « Bannir »
     * @param canAccept montrer « Accepter »
     * @param onBan     ce que fait « Bannir » (ignoré s'il est masqué)
     * @param onAccept  ce que fait « Accepter » (ignoré s'il est masqué)
     */
    public void setActions(boolean canBan, boolean canAccept,
                           @Nullable OnAction onBan, @Nullable OnAction onAccept) {
        bindAction(banned, disposeBanned, R.string.BannedUser, canBan, onBan);
        bindAction(accept, disposeAccept, R.string.AcceptUser, canAccept, onAccept);
    }

    private void bindAction(@NonNull Button button, @NonNull fonctionDisposeProgressButton progress,
                            int label, boolean shown, @Nullable OnAction action) {
        Views.setVisible(button, shown);
        if (!shown || action == null) {
            button.setOnClickListener(null);
            return;
        }
        button.setEnabled(true);
        button.setText(label);
        button.setOnClickListener(v -> action.run(progress, getBindingAdapterPosition()));
    }
}
