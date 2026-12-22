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
 * The row of a user in a group list: a membership request for a private group (requests tab) or a member of the group
 * (public sheet). The two lists each drew it with their copy of the same code; here it is written once.
 *
 * <p>The row has a title, a subtitle, the user's avatar and two buttons that only the group's owner sees (ban,
 * accept). What the title and subtitle say, and which buttons appear, is for the list to decide: it calls {@link
 * #bind} or {@link #clear}, then {@link #setActions}.
 */
public final class UserRequestRowHolder extends RecyclerView.ViewHolder {

    /**
     * The size requested for a row's avatar (the view is 50): double, as before, to stay sharp on a dense screen.
     */
    private static final int AVATAR_DP = 100;

    /**
     * What a button of the row does. The position is read at the click and not at binding: the list may have changed
     * in between.
     */
    public interface OnAction {
        /**
         * @param progress the waiting indicator of the clicked button
         * @param position the row's position in its adapter, at the moment of the click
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
     * Inflates a row in the given list.
     *
     * @param inflater the inflater of the list's context
     * @param avatars  the cache the row reads avatars from
     */
    @NonNull
    public static UserRequestRowHolder inflate(@NonNull LayoutInflater inflater, @NonNull ViewGroup parent,
                                               @NonNull AvatarCache avatars) {
        return new UserRequestRowHolder(ItemRequestPrivateGroupBinding.inflate(inflater, parent, false), avatars);
    }

    /**
     * Opens the user's public sheet. The visitor is the current user and the target is the row's: the same profile on
     * both sides would display someone else's sheet as one's own profile. Without the current profile, nothing opens.
     *
     * @param users  the directory where the current profile is read
     * @param anchor the view under which the sheet is placed
     */
    public static void openProfile(@NonNull Context context, @NonNull UserDirectory users, @NonNull View anchor,
                                   @NonNull modelUserWs target) {
        // the visitor as the server of the request knows them (a favourite gives the account an id of its own)
        final modelUserWs me = users.peek(com.project_t48.t8.chat.ChatServers.of(context).idUser());
        if (me != null) new fonctionT8Dialog(context).dialogInfoPublic(anchor, me, target, null, null, null);
    }

    /**
     * Shows the user in the row. The avatar of the recycled row is not kept while the new one downloads.
     *
     * @param onAvatarClick what clicking the avatar does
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
     * Empties the row: the user's profile (or the group) is still missing. An empty row has neither avatar nor
     * action, and keeps nothing of the element it showed before.
     *
     * @param subtitleText what the row says all the same, or {@code null}
     */
    public void clear(@Nullable CharSequence subtitleText) {
        views.Title.setText("");
        views.Connected.setText(subtitleText);
        UserAvatarLoader.clear(views.PhotoUser);
        views.PhotoUser.setOnClickListener(null);
        setActions(false, false, null, null);
    }

    /**
     * Shows or hides the two buttons, at each binding: a recycled row does not start again from the default state,
     * and a button hidden for one element must not stay hidden for the next.
     *
     * @param canBan    show « Bannir »
     * @param canAccept show « Accepter »
     * @param onBan     what « Bannir » does (ignored if it is hidden)
     * @param onAccept  what « Accepter » does (ignored if it is hidden)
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
