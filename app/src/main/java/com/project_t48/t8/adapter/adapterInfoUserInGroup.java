package com.project_t48.t8.adapter;

import static com.project_t48.t8.model.modelCommonWs.getImageUser;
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
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.appelReseau.callDownloadImageUserWs;
import com.project_t48.t8.fonction.fonctionActionGroupSuivi;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.project_t48.t8.fonction.fonctionDisposeProgressButton;
import com.project_t48.t8.fonction.fonctionModificationInterface;
import com.project_t48.t8.fonction.fonctionRounted;
import com.project_t48.t8.fonction.fonctionSecureDataForSQL;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.model.modelPublicInfo;
import com.projectt48.T6.model.modelUserWs;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.Executors;

public class adapterInfoUserInGroup extends RecyclerView.Adapter {

    private final Context context;
    private final modelPublicInfo info;

    public adapterInfoUserInGroup(Context context, modelPublicInfo info) {
        this.context = context;
        this.info = info;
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
        return info.getGroup().getInfoUser().getMapUserAndStatus().size();
    }

    @Nullable
    public Map.Entry<String, enumRefActionGroupSuivi> getItemPosition(int position) {
        Map.Entry<String, enumRefActionGroupSuivi> entry = null;
        int i = 0;
        for (Map.Entry value : info.getGroup().getInfoUser().getMapUserAndStatus().entrySet()) {
            if (position == i) {
                entry = value;
                break;
            }
            i++;
        }
        return entry;
    }

    class item extends RecyclerView.ViewHolder {
        @NonNull
        private final fonctionDisposeProgressButton disposeBannedButton;
        @NonNull
        private final fonctionDisposeProgressButton disposeAcceptButton;
        Button accept, banned;
        TextView title, connected, date;
        ImageView photoUserRequest;
        private fonctionSecureDataForSQL.displayError displayError;

        public item(@NonNull View view, @NonNull modelPublicInfo info) {
            super(view);
            accept = view.findViewById(R.id.buttonAccept);
            banned = view.findViewById(R.id.buttonBanned);

            title = view.findViewById(R.id.Title);
            connected = view.findViewById(R.id.Connected);
            date = view.findViewById(R.id.Date);
            photoUserRequest = view.findViewById(R.id.PhotoUser);

            disposeBannedButton = new fonctionDisposeProgressButton(context, banned, context.getResources().getColor(R.color.color_Green), 10, 8, true);
            disposeAcceptButton = new fonctionDisposeProgressButton(context, accept, context.getResources().getColor(R.color.color_Red_Light), 10, 8, true);

            if (fonctionUserPreferences.getIdUserCurrent().equals(info.getGroup().getIdUser())) {
                accept.setVisibility(View.VISIBLE);
                accept.setText(R.string.AcceptUser);
                banned.setVisibility(View.VISIBLE);
                banned.setText(R.string.BannedUser);
            }
            fonctionUserPreferences.ApplyThemeForView(title, -1);
            fonctionUserPreferences.ApplyThemeForView(connected, -1);
            fonctionUserPreferences.ApplyThemeForView(view.findViewById(R.id.layoutBackround), -1);
            fonctionUserPreferences.ApplyThemeForCardView(view.findViewById(R.id.cardViewGroup), -1);
        }

        public void createView(int position) {
            Map.Entry<String, enumRefActionGroupSuivi> entry = getItemPosition(position);
            if (entry != null) {
                // request user

                modelUserWs userRequest = getUserService(entry.getKey());
                enumRefActionGroupSuivi refActionGroupSuivi = entry.getValue();

                title.setText(userRequest.getName());
                connected.setText(info.getGroup().getInfoUser().getUserStatus(userRequest.getIdUser()).toString());

                Bitmap photoUserBitmap = getImageUser(userRequest.getIdUser());

                if (photoUserBitmap != null) {
                    new fonctionRounted(photoUserBitmap, "#7CB342", context, photoUserRequest);
                } else {
                    ArrayList<modelUserWs> userWs = new ArrayList<modelUserWs>();
                    userWs.add(userRequest);
                    new callDownloadImageUserWs(context,
                            fonctionModificationInterface.convertDpToPx(context, 100)
                            , fonctionModificationInterface.convertDpToPx(context, 100),
                            true,
                            photoUserRequest,
                            (adapterGroupT8) null).executeOrder(Executors.newSingleThreadExecutor(), userWs);
                }
                photoUserRequest.setOnClickListener(v -> new fonctionT8Dialog(context).dialogInfoPublic(itemView, userRequest, userRequest, null, null, null));

                if (fonctionUserPreferences.getIdUserCurrent().equals(info.getGroup().getIdUser())) {
                    if (refActionGroupSuivi.equals(enumRefActionGroupSuivi.suivi)) {
                        banned.setOnClickListener(v -> new fonctionActionGroupSuivi(context, userRequest.getIdUser(),
                                new Timestamp(System.currentTimeMillis()).getTime(), info.getGroup(), enumRefActionGroupSuivi.banned,
                                adapterInfoUserInGroup.this,
                                disposeBannedButton, position, null).send());
                    } else banned.setVisibility(View.GONE);

                    if (refActionGroupSuivi.equals(enumRefActionGroupSuivi.request)) {
                        accept.setOnClickListener(v -> new fonctionActionGroupSuivi(context, userRequest.getIdUser(),
                                new Timestamp(System.currentTimeMillis()).getTime(), info.getGroup(), enumRefActionGroupSuivi.suivi,
                                adapterInfoUserInGroup.this,
                                disposeAcceptButton, position, null).send());
                    } else accept.setVisibility(View.GONE);
                } else {
                    accept.setVisibility(View.GONE);
                    banned.setVisibility(View.GONE);
                }
            }
        }
    }
}
