package com.project_t48.t8.exclusion;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.chat.ChatServer;
import com.project_t48.t8.chat.ChatServers;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.design.Backdrop;
import com.project_t48.t8.design.GlassViews;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.StateBanner;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.CallFailureText;
import com.project_t48.t8.fonction.StringSource;
import com.project_t48.t8.instances.InstanceIdentityView;
import com.project_t48.t8.survey.SurveyViews;
import com.projectt48.T6.model.modelGroupExclusion;

import java.util.List;

/**
 * « Bannissements » (HiF BANNISSEMENTS.md, owner 2026-12-23): what happened to the account, then what happened to the
 * others in the groups it created. Every server the account uses is read, each with its own lines. Kept for ever by HiF:
 * the older lines come on demand.
 */
public class activityExclusions extends activityBase {

    private LinearLayout mine;
    private LinearLayout groups;

    @NonNull
    public static Intent intent(@NonNull Context context) {
        return new Intent(context, activityExclusions.class);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Backdrop.install(this, this.getWindow().getDecorView(), true);
        setContentView(R.layout.activity_exclusions);
        findViewById(R.id.exclusions_title).setBackground(Look.of(this).micro(true));
        findViewById(R.id.exclusions_card).setBackground(Look.of(this).card(false));
        mine = findViewById(R.id.exclusions_mine);
        groups = findViewById(R.id.exclusions_groups);
        mine.addView(GlassViews.heading(this, getString(R.string.exclusions_mine)), GlassViews.fitted(this, R.dimen.v2_space_l));
        groups.addView(GlassViews.heading(this, getString(R.string.exclusions_groups)), GlassViews.fitted(this, R.dimen.v2_space_l));
        ChatServers.all(servers -> {
            if (gone()) return;
            for (ChatServer server : servers) {
                new Block(server, true, mine).next();
                new Block(server, false, groups).next();
            }
        });
    }

    private boolean gone() {
        return isFinishing() || isDestroyed();
    }

    /** The lines of one server in one section, page after page. */
    private final class Block {
        private final ChatServer server;
        private final boolean own;
        private final LinearLayout lines;
        private final ProgressBar progress;
        private final StateBanner status;
        private final Button more;
        private long last;

        Block(@NonNull ChatServer server, boolean own, @NonNull LinearLayout section) {
            final activityExclusions screen = activityExclusions.this;
            this.server = server;
            this.own = own;
            if (!server.address().isEmpty()) {
                section.addView(GlassViews.text(screen, R.style.TextAppearance_T8_V2_Action,
                        InstanceIdentityView.title(server.address())), GlassViews.wide(screen, R.dimen.v2_space_m));
            }
            lines = new LinearLayout(screen);
            lines.setOrientation(LinearLayout.VERTICAL);
            section.addView(lines, GlassViews.wide(screen, R.dimen.v2_space_xs));
            progress = new ProgressBar(screen);
            progress.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(Look.of(screen).ambiance().accent()));
            section.addView(progress, GlassViews.fitted(screen, R.dimen.v2_space_s));
            status = new StateBanner(screen);
            section.addView(status, GlassViews.wide(screen, R.dimen.v2_space_s));
            more = GlassViews.action(screen, R.string.exclusions_more, WaveWindow.Kind.NEUTRAL);
            more.setOnClickListener(v -> next());
            section.addView(more, GlassViews.wide(screen, R.dimen.v2_space_s));
        }

        void next() {
            more.setVisibility(View.GONE);
            status.hide();
            progress.setVisibility(View.VISIBLE);
            server.<List<modelGroupExclusion>>callAs((client, idUser) -> own ? client.groups().exclusions(idUser, last)
                    : client.groups().exclusionsInOwnGroups(idUser, last), new t8Call.onResult<>() {
                @Override
                public void onSuccess(List<modelGroupExclusion> page) {
                    if (gone()) return;
                    progress.setVisibility(View.GONE);
                    for (modelGroupExclusion line : page) lines.addView(card(line), GlassViews.wide(activityExclusions.this, R.dimen.v2_space_s));
                    if (!page.isEmpty()) {
                        last = page.get(page.size() - 1).idExclusion();
                        more.setVisibility(View.VISIBLE);
                    } else if (last == 0) {
                        status.show(StateBanner.Kind.EMPTY, getString(own ? R.string.exclusions_mine_none : R.string.exclusions_groups_none));
                    }
                }

                @Override
                public void onFailure(@Nullable String reason) {
                    if (gone()) return;
                    android.util.Log.w(ExclusionHistory.TAG, "bannissements non lus (" + (own ? "les miens" : "mes groupes") + ") : " + reason);
                    progress.setVisibility(View.GONE);
                    status.show(StateBanner.Kind.ERROR, CallFailureText.of(getResources(), reason, null));
                    // the same page again
                    more.setVisibility(View.VISIBLE);
                }
            });
        }

        @NonNull
        private View card(@NonNull modelGroupExclusion line) {
            final activityExclusions screen = activityExclusions.this;
            final StringSource texts = StringSource.of(screen);
            final String me = server.idUser() == null ? "" : server.idUser();
            final LinearLayout card = GlassViews.card(screen, false);
            card.addView(GlassViews.text(screen, R.style.TextAppearance_T8_V2_Action,
                    own ? ExclusionText.mine(texts, line) : ExclusionText.others(texts, line)));
            card.addView(GlassViews.text(screen, R.style.TextAppearance_T8_V2_Body, ExclusionText.by(texts, line, me)),
                    GlassViews.wide(screen, R.dimen.v2_space_xs));
            if (ExclusionText.hasReason(line)) {
                card.addView(GlassViews.text(screen, R.style.TextAppearance_T8_V2_Body,
                        getString(R.string.exclusion_reason, line.reason())), GlassViews.wide(screen, R.dimen.v2_space_xs));
            }
            card.addView(GlassViews.text(screen, R.style.TextAppearance_T8_V2_Small, SurveyViews.date(line.at())),
                    GlassViews.wide(screen, R.dimen.v2_space_xs));
            return card;
        }
    }
}
