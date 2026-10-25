package com.project_t48.t8.adapter;

import static com.project_t48.t8.model.modelCommonWs.getImageUser;
import static com.project_t48.t8.model.modelCommonWs.getKnownUser;
import static com.project_t48.t8.model.modelCommonWs.getUserService;

import android.content.Context;
import android.graphics.Bitmap;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.appelReseau.callDownloadImageUserWs;
import com.project_t48.t8.fonction.fonctionActionGroupSuivi;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.project_t48.t8.fonction.fonctionDisposeProgressButton;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionRounted;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.model.modelPublicInfo;
import com.projectt48.T6.model.modelUserWs;

import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.Executors;

public class adapterInfoUserInGroup extends RecyclerView.Adapter {

    private final Context context;
    private final modelPublicInfo info;
    /**
     * Les membres, dans l'ordre où ils ont été relevés à l'ouverture : la table de la fiche n'a pas
     * d'ordre garanti, et la parcourir à chaque liaison donnait à deux lignes le même membre. Les
     * statuts, eux, sont lus dans la table au moment d'afficher.
     */
    @NonNull
    private final ArrayList<String> idUsers = new ArrayList<>();

    public adapterInfoUserInGroup(Context context, modelPublicInfo info) {
        this.context = context;
        this.info = info;
        if (info.getGroup() != null && info.getGroup().getInfoUser() != null
                && info.getGroup().getInfoUser().getMapUserAndStatus() != null) {
            idUsers.addAll(info.getGroup().getInfoUser().getMapUserAndStatus().keySet());
        }
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {

        View view = LayoutInflater.from(context).inflate(R.layout.item_request_private_group, parent, false);
        return new item(view, info);
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ((item) holder).createView(position);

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

    class item extends RecyclerView.ViewHolder {
        @NonNull
        private final fonctionDisposeProgressButton disposeBannedButton;
        @NonNull
        private final fonctionDisposeProgressButton disposeAcceptButton;
        Button accept, banned;
        TextView title, connected, date;
        ImageView photoUserRequest;

        public item(@NonNull View view, @NonNull modelPublicInfo info) {
            super(view);
            accept = view.findViewById(R.id.buttonAccept);
            banned = view.findViewById(R.id.buttonBanned);

            title = view.findViewById(R.id.Title);
            connected = view.findViewById(R.id.Connected);
            date = view.findViewById(R.id.Date);
            photoUserRequest = view.findViewById(R.id.PhotoUser);

            disposeBannedButton = new fonctionDisposeProgressButton(context, banned, ContextCompat.getColor(context, R.color.color_Green), 10, 8, true);
            disposeAcceptButton = new fonctionDisposeProgressButton(context, accept, ContextCompat.getColor(context, R.color.color_Red_Light), 10, 8, true);

            accept.setText(R.string.AcceptUser);
            banned.setText(R.string.BannedUser);
            fonctionUserPreferences.ApplyThemeForView(title, -1);
            fonctionUserPreferences.ApplyThemeForView(connected, -1);
            fonctionUserPreferences.ApplyThemeForView(view.findViewById(R.id.layoutBackround), -1);
            fonctionUserPreferences.ApplyThemeForCardView(view.findViewById(R.id.cardViewGroup), -1);
        }

        public void createView(int position) {
            if (position < 0 || position >= idUsers.size()) return;
            final String idUser = idUsers.get(position);
            final Map<String, enumRefActionGroupSuivi> statuses = info.getGroup().getInfoUser().getMapUserAndStatus();
            final enumRefActionGroupSuivi refActionGroupSuivi = statuses != null ? statuses.get(idUser) : null;

            // request user
            final modelUserWs userRequest = getUserService(idUser);
            connected.setText(statusLabel(refActionGroupSuivi));

            // une ligne recyclée repart de l'état par défaut : les boutons sont remontrés puis masqués
            // selon le statut du membre
            final boolean owner = fonctionUserPreferences.getIdUserCurrent().equals(info.getGroup().getIdUser());
            final boolean canBan = owner && refActionGroupSuivi == enumRefActionGroupSuivi.suivi;
            final boolean canAccept = owner && refActionGroupSuivi == enumRefActionGroupSuivi.request;
            banned.setVisibility(canBan ? View.VISIBLE : View.GONE);
            accept.setVisibility(canAccept ? View.VISIBLE : View.GONE);
            banned.setEnabled(true);
            accept.setEnabled(true);

            // le profil du membre peut manquer : la ligne s'affiche sans nom ni avatar, et sans action
            if (userRequest == null) {
                title.setText("");
                photoUserRequest.setImageDrawable(null);
                photoUserRequest.setOnClickListener(null);
                banned.setVisibility(View.GONE);
                accept.setVisibility(View.GONE);
                return;
            }

            title.setText(userRequest.getName());

            Bitmap photoUserBitmap = getImageUser(userRequest.getIdUser());

            if (photoUserBitmap != null) {
                new fonctionRounted(photoUserBitmap, "#7CB342", context, photoUserRequest);
            } else {
                photoUserRequest.setImageDrawable(null);
                ArrayList<modelUserWs> userWs = new ArrayList<modelUserWs>();
                userWs.add(userRequest);
                new callDownloadImageUserWs(context,
                        fonctionModificationInterface.convertDpToPx(context, 100)
                        , fonctionModificationInterface.convertDpToPx(context, 100),
                        true,
                        photoUserRequest,
                        (adapterGroupT8) null).executeOrder(Executors.newSingleThreadExecutor(), userWs);
            }
            // le visiteur est l'utilisateur courant, la cible le membre : la fiche n'est pas celle de son propre profil
            photoUserRequest.setOnClickListener(v -> {
                final modelUserWs me = getKnownUser(fonctionUserPreferences.getIdUserCurrent());
                if (me != null) new fonctionT8Dialog(context).dialogInfoPublic(itemView, me, userRequest, null, null, null);
            });

            if (canBan) {
                banned.setOnClickListener(v -> new fonctionActionGroupSuivi(context, userRequest.getIdUser(),
                        System.currentTimeMillis(), info.getGroup(), enumRefActionGroupSuivi.banned,
                        adapterInfoUserInGroup.this,
                        disposeBannedButton, getBindingAdapterPosition(), null).send());
            }
            if (canAccept) {
                accept.setOnClickListener(v -> new fonctionActionGroupSuivi(context, userRequest.getIdUser(),
                        System.currentTimeMillis(), info.getGroup(), enumRefActionGroupSuivi.suivi,
                        adapterInfoUserInGroup.this,
                        disposeAcceptButton, getBindingAdapterPosition(), null).send());
            }
        }
    }
}
