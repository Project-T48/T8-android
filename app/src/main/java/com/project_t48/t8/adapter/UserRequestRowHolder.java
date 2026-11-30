package com.project_t48.t8.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.databinding.ItemRequestPrivateGroupBinding;
import com.project_t48.t8.design.ActionButton;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.UserAvatarLoader;
import com.project_t48.t8.fonction.Views;
import com.project_t48.t8.fonction.fonctionDisposeProgressButton;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.session.AvatarCache;
import com.projectt48.T6.model.modelUserWs;
import com.projectt48.T7.chat.UserDirectory;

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

    private final ItemRequestPrivateGroupBinding views;
    private final AvatarCache avatars;
    private final fonctionDisposeProgressButton disposeBanned;
    private final fonctionDisposeProgressButton disposeAccept;

    private UserRequestRowHolder(@NonNull ItemRequestPrivateGroupBinding views, @NonNull AvatarCache avatars) {
        super(views.getRoot());
        this.views = views;
        this.avatars = avatars;

        // v2 (HiF INTERFACE-V2-PARTIES.md, part 4): a glass card as a group's, the round avatar, « Bannir » destructive
        // and « Accepter » main as micro-cards; the waiting circle takes the opaque text colour, as in part 2 (this
        // also settles AD-27, the old green « Bannir » and light red « Accepter »)
        final Context context = views.getRoot().getContext();
        final Look look = Look.of(context);
        views.getRoot().setBackground(look.card(false));
        Look.round(views.PhotoUser);
        views.PhotoUser.setBackground(look.micro(true));
        ActionButton.dress(views.buttonBanned, WaveWindow.Kind.DESTRUCTIVE);
        ActionButton.dress(views.buttonAccept, WaveWindow.Kind.MAIN);
        final int waiting = ContextCompat.getColor(context, R.color.v2_text);
        disposeBanned = new fonctionDisposeProgressButton(context, views.buttonBanned, waiting, 10, 8, true);
        disposeAccept = new fonctionDisposeProgressButton(context, views.buttonAccept, waiting, 10, 8, true);
    }

    /**
     * Gonfle une ligne dans la liste donnée.
     *
     * @param inflater le gonfleur du contexte de la liste
     * @param avatars  le cache d'où la ligne lit les avatars
     */
    @NonNull
    public static UserRequestRowHolder inflate(@NonNull LayoutInflater inflater, @NonNull ViewGroup parent,
                                               @NonNull AvatarCache avatars) {
        return new UserRequestRowHolder(ItemRequestPrivateGroupBinding.inflate(inflater, parent, false), avatars);
    }

    /**
     * Ouvre la fiche publique de l'utilisateur. Le visiteur est l'utilisateur courant et la cible celui
     * de la ligne : le même profil des deux côtés ferait afficher la fiche d'un autre comme celle de son
     * propre profil. Sans le profil courant, rien ne s'ouvre.
     *
     * @param users  l'annuaire où se lit le profil courant
     * @param anchor la vue sous laquelle la fiche se pose
     */
    public static void openProfile(@NonNull Context context, @NonNull UserDirectory users, @NonNull View anchor,
                                   @NonNull modelUserWs target) {
        // the visitor as the server of the request knows them (a favourite gives the account an id of its own)
        final modelUserWs me = users.peek(com.project_t48.t8.chat.ChatServers.of(context).idUser());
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
        bind(user, titleText, subtitleText, onAvatarClick, null, avatars);
    }

    /**
     * The same for a request of a favourite: its avatar is read on that server ({@code avatarContext}, a
     * {@code chat.ServerContext}), into that server's cache.
     */
    public void bind(@NonNull modelUserWs user, @NonNull CharSequence titleText,
                     @Nullable CharSequence subtitleText, @NonNull View.OnClickListener onAvatarClick,
                     @Nullable Context avatarContext, @NonNull AvatarCache rowAvatars) {
        views.Title.setText(titleText);
        views.Connected.setText(subtitleText);
        if (avatarContext != null) UserAvatarLoader.load(avatarContext, rowAvatars, views.PhotoUser, user, AVATAR_DP);
        else UserAvatarLoader.load(rowAvatars, views.PhotoUser, user, AVATAR_DP);
        views.PhotoUser.setOnClickListener(onAvatarClick);
    }

    /**
     * Vide la ligne : le profil de l'utilisateur (ou le groupe) manque encore. Une ligne vide n'a ni
     * avatar ni action, et ne garde rien de l'élément qu'elle montrait avant.
     *
     * @param subtitleText ce que la ligne dit malgré tout, ou {@code null}
     */
    public void clear(@Nullable CharSequence subtitleText) {
        views.Title.setText("");
        views.Connected.setText(subtitleText);
        UserAvatarLoader.clear(views.PhotoUser);
        views.PhotoUser.setOnClickListener(null);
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
        bindAction(views.buttonBanned, disposeBanned, R.string.banned_user, canBan, onBan);
        bindAction(views.buttonAccept, disposeAccept, R.string.accept_user, canAccept, onAccept);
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
