package com.project_t48.t8.adapter;


import android.content.Context;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.adapter.publicinfo.PublicInfoGroupHolder;
import com.project_t48.t8.adapter.publicinfo.PublicInfoMessageHolder;
import com.project_t48.t8.adapter.publicinfo.PublicInfoUserHolder;
import com.project_t48.t8.adapter.publicinfo.PublicInfoUserInGroupHolder;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.model.modelPublicInfo;

import java.util.ArrayList;

public class adapterViewPagerInfoPublic extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private final Context context;
    private final ArrayList<modelPublicInfo> infos;
    /**
     * L'écouteur des actions sur le message. Il était statique : le dernier dialogue ouvert le
     * remplaçait, et il survivait à la fermeture du dialogue en retenant le chat.
     */
    @Nullable
    private final fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat;

    public adapterViewPagerInfoPublic(Context context, ArrayList<modelPublicInfo> infos, @Nullable fonctionT8Dialog.ListenerActionButtonChat listenerActionButtonChat) {

        this.context = context;
        this.infos = infos;
        this.listenerActionButtonChat = listenerActionButtonChat;
    }

    @Override
    public int getItemViewType(int position) {
        return infos.get(position).getType();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        switch (viewType) {
            case modelPublicInfo.User:
                return PublicInfoUserHolder.create(parent);
            case modelPublicInfo.Group:
                return PublicInfoGroupHolder.create(parent);
            case modelPublicInfo.UserGroup:
                return PublicInfoUserInGroupHolder.create(parent);
            case modelPublicInfo.Message:
                return PublicInfoMessageHolder.create(parent, listenerActionButtonChat);
            default:
                // un onCreateViewHolder ne rend jamais null : RecyclerView lève sinon une erreur sans cause
                throw new IllegalArgumentException("viewType " + viewType);
        }

    }

    @Nullable
    public modelPublicInfo getInfos(int Type) {
        modelPublicInfo publicInfo = null;
        for (modelPublicInfo info : infos) {
            if (info.getType() == Type) {
                publicInfo = info;
                break;
            }
        }

        return publicInfo;
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {

        switch (getItemViewType(position)) {
            case modelPublicInfo.User:
                ((PublicInfoUserHolder) holder).bind(infos.get(position));
                break;
            case modelPublicInfo.Group:
                ((PublicInfoGroupHolder) holder).bind(infos.get(position));
                break;
            case modelPublicInfo.UserGroup:
                ((PublicInfoUserInGroupHolder) holder).bind(infos.get(position));
                break;
            case modelPublicInfo.Message:
                ((PublicInfoMessageHolder) holder).bind(infos.get(position));
                break;
            default:
        }
    }

    @Override
    public int getItemCount() {
        return infos.size();
    }
}
