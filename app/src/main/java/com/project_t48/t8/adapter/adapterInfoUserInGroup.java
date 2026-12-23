package com.project_t48.t8.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.fonctionActionGroupSuivi;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.model.modelPublicInfo;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelUserWs;

import java.util.ArrayList;
import java.util.Map;

public class adapterInfoUserInGroup extends RecyclerView.Adapter {

    private final Context context;
    /**
     * The chat session: the members' profiles and their avatars.
     */
    private final ChatSession session;
    private final modelPublicInfo info;
    /**
     * The members, in the order in which they were read at opening: the sheet's table has no guaranteed order, and
     * going through it at each binding gave two rows the same member. The statuses are read from the table at display
     * time.
     */
    @NonNull
    private final ArrayList<String> idUsers = new ArrayList<>();

    public adapterInfoUserInGroup(Context context, @NonNull ChatSession session, modelPublicInfo info) {
        this.context = context;
        this.session = session;
        this.info = info;
        if (info.getGroup() != null && info.getGroup().getInfoUser() != null
                && info.getGroup().getInfoUser().getMapUserAndStatus() != null) {
            idUsers.addAll(info.getGroup().getInfoUser().getMapUserAndStatus().keySet());
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return UserRequestRowHolder.inflate(LayoutInflater.from(context), parent, session.avatars());
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        bindMember((UserRequestRowHolder) holder, position);
    }

    @Override
    public int getItemCount() {
        return idUsers.size();
    }

    @StringRes
    private static int statusLabel(@Nullable enumRefActionGroupSuivi status) {
        if (status == null) return R.string.user_status_other;
        return switch (status) {
            case suivi -> R.string.user_status_suivi;
            case request -> R.string.user_status_request;
            case banned -> R.string.user_status_banned;
            default -> R.string.user_status_other;
        };
    }

    /**
     * Binds the row of a group member: their name, their status, and the owner's buttons.
     */
    private void bindMember(@NonNull UserRequestRowHolder row, int position) {
        if (position < 0 || position >= idUsers.size()) return;
        final String idUser = idUsers.get(position);
        final Map<String, enumRefActionGroupSuivi> statuses = info.getGroup().getInfoUser().getMapUserAndStatus();
        final enumRefActionGroupSuivi refActionGroupSuivi = statuses != null ? statuses.get(idUser) : null;

        // the status is displayed even when the member's profile is still missing
        final modelUserWs userRequest = session.users().await(idUser);
        // a banished member stays listed, with a tag (owner, 2026-11-14): HiF decided it (HiF APRES-TESTS.md §11)
        final CharSequence status = session.reports().inLastTier(idUser)
                ? context.getString(R.string.tag_13_circle_after, context.getText(statusLabel(refActionGroupSuivi)))
                : context.getText(statusLabel(refActionGroupSuivi));
        if (userRequest == null) {
            // the row is displayed without name or avatar, and without action
            row.clear(status);
            return;
        }

        row.bind(userRequest, userRequest.getName(), status,
                v -> UserRequestRowHolder.openProfile(context, session.users(), row.itemView, userRequest));

        // a recycled row does not start again from the default state: the buttons are shown again then hidden
        // according to the member's status
        // the creator as the server of the group knows the account (a favourite gives it an id of its own)
        final String me = com.project_t48.t8.chat.ChatServers.of(context).idUser();
        final boolean owner = me != null && me.equals(info.getGroup().getIdUser());
        // G5 (tests of 2026-11-24): nobody bans themselves, and HiF bans only in private groups (owner: hidden in the
        // open ones)
        final boolean canBan = owner && refActionGroupSuivi == enumRefActionGroupSuivi.suivi && !idUser.equals(me)
                && info.getGroup().getTypeGroup() == com.projectt48.T6.enums.enumTypeGroup.Private;
        final boolean canAccept = owner && refActionGroupSuivi == enumRefActionGroupSuivi.request;
        row.setActions(canBan, canAccept,
                (progress, pos) -> {
                    com.project_t48.t8.exclusion.ExclusionReason.ask(context, userRequest.getName(), reason -> {
                        // the button goes into waiting (and is disabled): a second press sent the action again
                        progress.right();
                        new fonctionActionGroupSuivi(context, userRequest.getIdUser(),
                                System.currentTimeMillis(), info.getGroup(), enumRefActionGroupSuivi.banned,
                                adapterInfoUserInGroup.this, progress, pos, null).because(reason).send();
                    });
                },
                (progress, pos) -> {
                    // the button goes into waiting (and is disabled): a second press sent the action again
                    progress.right();
                    new fonctionActionGroupSuivi(context, userRequest.getIdUser(),
                            System.currentTimeMillis(), info.getGroup(), enumRefActionGroupSuivi.suivi,
                            adapterInfoUserInGroup.this, progress, pos, null).send();
                });
    }
}
