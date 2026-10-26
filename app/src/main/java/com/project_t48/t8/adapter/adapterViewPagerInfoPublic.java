package com.project_t48.t8.adapter;

import static android.view.View.GONE;
import static android.view.View.VISIBLE;
import static com.project_t48.t8.model.modelCommonWs.isUserReported24h;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.adapter.publicinfo.PublicInfoGroupHolder;
import com.project_t48.t8.adapter.publicinfo.PublicInfoMessageHolder;
import com.project_t48.t8.fonction.fonctionCompilCircleRule;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.projectt48.T6.model.modelCircle;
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
        View view;

        switch (viewType) {
            case modelPublicInfo.User:
                view = LayoutInflater.from(context).inflate(R.layout.item_public_user, parent, false);
                return new itemUser(view, context, getInfos(modelPublicInfo.User));
            case modelPublicInfo.Group:
                return PublicInfoGroupHolder.create(parent);
            case modelPublicInfo.UserGroup:
                view = LayoutInflater.from(context).inflate(R.layout.fragment_group_list, parent, false);
                return new itemUserGroup(view, context, getInfos(modelPublicInfo.UserGroup));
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
                ((itemUser) holder).createView();
                break;
            case modelPublicInfo.Group:
                ((PublicInfoGroupHolder) holder).bind(infos.get(position));
                break;
            case modelPublicInfo.UserGroup:
                ((itemUserGroup) holder).createView();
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

    /**
     * Un bouton inerte avec son libellé : {@code setEnabled(false)} suffit à le rendre inerte.
     */
    private static void disable(@NonNull Button button, @StringRes int text) {
        button.setText(text);
        button.setEnabled(false);
    }

    private static void enable(@NonNull Button button, @StringRes int text) {
        button.setText(text);
        button.setEnabled(true);
    }

    private static class itemUser extends RecyclerView.ViewHolder {
        private final Context context;
        private final TextView titleUser;
        private final TextView cercleUser;
        private final TextView nbMessageUser;
        private final TextView signatureUser;
        private final Button signalUser;
        private final modelPublicInfo info;
        private final String circleName;

        public itemUser(@NonNull View view, Context context, @NonNull modelPublicInfo info) {
            super(view);
            this.context = context;
            this.info = info;

            // un utilisateur sans cercle connu n'a pas de nom de cercle
            final modelCircle circle = new fonctionCompilCircleRule(info.getUserInfo().getIdUser(), null).getActualCircle();
            circleName = circle != null ? circle.getName() : "—";

            titleUser = view.findViewById(R.id.titleInfoUser);
            cercleUser = view.findViewById(R.id.CercleUser);
            nbMessageUser = view.findViewById(R.id.nbMessageUser);
            signatureUser = view.findViewById(R.id.SignatureUser);
            signalUser = view.findViewById(R.id.button_signal_user);
        }

        public void createView() {

            titleUser.setText(info.getUserInfo().getName());
            cercleUser.setText(context.getString(R.string.info_user_circle, circleName));
            final int messagesToday = info.getUserInfo().getNbMessageDay();
            nbMessageUser.setText(context.getResources().getQuantityString(R.plurals.info_user_messages_day, messagesToday, messagesToday));
            signatureUser.setText(context.getString(R.string.info_user_signature, info.getUserInfo().getSignature()));

            // on ne se signale pas soi-même : la cible de la fiche est comparée au visiteur, et non à elle-même
            if (info.getUserInfo().getIdUser().equals(info.getUserWs().getIdUser())) {
                disable(signalUser, R.string.report_user_disabled_autor);
                signalUser.setVisibility(GONE);
            } else {
                signalUser.setVisibility(VISIBLE);
                if (isUserReported24h(info.getUserInfo().getIdUser())) {
                    disable(signalUser, R.string.report_user_disabled_true_request);
                } else {
                    enable(signalUser, R.string.report_user_enable);
                    signalUser.setOnClickListener(v -> {
                        new fonctionT8Dialog(context, null).actionReport(info);
                        // l'utilisateur est signalé : le bouton ne peut plus resservir
                        disable(signalUser, R.string.report_user_disabled_true_request);
                    });
                }
            }

        }
    }

    private static class itemUserGroup extends RecyclerView.ViewHolder {
        private final TextView infoList;
        @NonNull
        private final Context context;
        private final modelPublicInfo info;
        private final RecyclerView listUser;

        public itemUserGroup(@NonNull View view, @NonNull Context context, modelPublicInfo info) {
            super(view);
            infoList = view.findViewById(R.id.infoReportGroup);
            this.context = context;
            this.info = info;
            infoList.setText(R.string.list_user_group);
            listUser = view.findViewById(R.id.dynamic);
            // ce fond n'est pas dans le layout, que partage la liste des groupes : il est teinté ici
            listUser.setBackground(ContextCompat.getDrawable(context, R.drawable.shadow_type2));
            fonctionUserPreferences.tintSurface(listUser);

            // la liste des membres ne dépend que de la fiche : gestionnaire et adaptateur sont posés une fois
            listUser.setLayoutManager(new LinearLayoutManager(context));
            listUser.setAdapter(new adapterInfoUserInGroup(context, info));
        }

        public void createView() {
        }
    }
}
