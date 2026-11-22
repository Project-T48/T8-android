package com.project_t48.t8.identity;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.chat.ChatServers;
import com.project_t48.t8.mesh.MeshFragment;
import com.project_t48.t8.newgroup.NewGroupFragment;

/**
 * One action of the « Serveurs » screen run on one server (owner, 2026-11-22): the creation of a group, or the
 * account's ephemeral group, in the same screens as the drawer's, acting on that server
 * ({@link ChatServers#EXTRA_SERVER}: its account id, its session, its resource server).
 */
public class activityServerAction extends activityBase {

    static final String EXTRA_ACTION = "EXTRA_SERVER_ACTION";
    static final String GROUP = "group";
    static final String EPHEMERAL = "ephemeral";

    @NonNull
    static Intent intent(@NonNull Context context, @NonNull String server, @NonNull String action) {
        return new Intent(context, activityServerAction.class)
                .putExtra(ChatServers.EXTRA_SERVER, server)
                .putExtra(EXTRA_ACTION, action);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final FrameLayout frame = new FrameLayout(this);
        // the id the two screens replace themselves in (the ephemeral group opens its discussion there)
        frame.setId(R.id.content_frame);
        setContentView(frame);
        if (savedInstanceState != null) return;
        final Fragment screen = EPHEMERAL.equals(getIntent().getStringExtra(EXTRA_ACTION))
                ? new MeshFragment() : NewGroupFragment.newInstance();
        getSupportFragmentManager().beginTransaction().replace(R.id.content_frame, screen).commit();
    }
}
