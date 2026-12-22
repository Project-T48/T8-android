package com.project_t48.t8.adapter.publicinfo;

import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.model.modelPublicInfo;
import com.project_t48.t8.session.ChatSession;

import java.util.List;

/**
 * The pages of the public sheet, in the dialog's ViewPager2: the user, the group, its members and a message,
 * according to what the dialog received. Each page is a holder ({@link PublicInfoHolder}); this adapter only chooses
 * which one, from the sheet's type.
 */
public class PublicInfoAdapter extends RecyclerView.Adapter<PublicInfoHolder> {

    @NonNull
    private final List<modelPublicInfo> infos;
    /**
     * The listener of the actions on the message, or {@code null} when the sheet does not come from a chat. It was
     * static: the last dialog opened replaced it, and it outlived the dialog's closing while retaining the chat.
     */
    @Nullable
    private final fonctionT8Dialog.ListenerActionButtonChat listener;
    /**
     * The chat session, given to each page: profiles, exclusions, connected groups, avatars.
     */
    @NonNull
    private final ChatSession session;

    public PublicInfoAdapter(@NonNull List<modelPublicInfo> infos,
                             @Nullable fonctionT8Dialog.ListenerActionButtonChat listener,
                             @NonNull ChatSession session) {
        this.infos = infos;
        this.listener = listener;
        this.session = session;
    }

    @Override
    public int getItemViewType(int position) {
        return infos.get(position).getType();
    }

    @NonNull
    @Override
    public PublicInfoHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        switch (viewType) {
            case modelPublicInfo.User:
                return PublicInfoUserHolder.create(parent, session);
            case modelPublicInfo.Group:
                return PublicInfoGroupHolder.create(parent, session);
            case modelPublicInfo.UserGroup:
                return PublicInfoUserInGroupHolder.create(parent, session);
            case modelPublicInfo.Message:
                return PublicInfoMessageHolder.create(parent, listener, session);
            default:
                // an onCreateViewHolder never returns null: otherwise RecyclerView throws an error without a cause
                throw new IllegalArgumentException("viewType " + viewType);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull PublicInfoHolder holder, int position) {
        holder.bind(infos.get(position));
    }

    @Override
    public int getItemCount() {
        return infos.size();
    }
}
