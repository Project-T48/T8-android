package com.project_t48.t8.identity;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.view.ViewCompat;
import androidx.core.widget.TextViewCompat;
import androidx.fragment.app.Fragment;

import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.chat.ChatServers;
import com.project_t48.t8.design.Backdrop;
import com.project_t48.t8.design.Look;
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
        final boolean ephemeral = EPHEMERAL.equals(getIntent().getStringExtra(EXTRA_ACTION));
        // v2 (HiF INTERFACE-V2-PARTIES.md, part 4): on the page of the web, its bubbles still, the title in a pill as
        // the top bar of the main screen, then the screen
        Backdrop.install(this,this.getWindow().getDecorView(), true);
        final LinearLayout page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        final TextView title = new TextView(this);
        TextViewCompat.setTextAppearance(title, R.style.TextAppearance_T8_V2_Title);
        title.setText(ephemeral ? R.string.item_menu_mesh : R.string.tab_new_group);
        title.setBackground(Look.of(this).micro(true));
        ViewCompat.setAccessibilityHeading(title, true);
        final int space = getResources().getDimensionPixelSize(R.dimen.v2_space_l);
        final int small = getResources().getDimensionPixelSize(R.dimen.v2_space_s);
        title.setPadding(space, small, space, small);
        final LinearLayout.LayoutParams titleParams = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        titleParams.setMargins(space, getResources().getDimensionPixelSize(R.dimen.v2_space_m), space, small);
        page.addView(title, titleParams);
        final FrameLayout frame = new FrameLayout(this);
        // the id the two screens replace themselves in (the ephemeral group opens its discussion there)
        frame.setId(R.id.content_frame);
        page.addView(frame, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        setContentView(page);
        if (savedInstanceState != null) return;
        final Fragment screen = ephemeral ? new MeshFragment() : NewGroupFragment.newInstance();
        getSupportFragmentManager().beginTransaction().replace(R.id.content_frame, screen).commit();
    }
}
