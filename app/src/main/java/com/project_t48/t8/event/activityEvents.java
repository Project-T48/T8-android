package com.project_t48.t8.event;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.gson.Gson;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.fonction.CallFailureText;
import com.project_t48.t8.fonction.InstanceContents;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.map.MapPoint;
import com.project_t48.t8.map.MapRules;
import com.project_t48.t8.map.activityMap;
import com.project_t48.t8.survey.SurveyViews;
import com.projectt48.T6.enums.enumGroupContent;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelGroupEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * The events of a group (HiF CARTE.md §4): the coming and ongoing ones first, then the past ones (30 days), and « new
 * event » for the members who bought the right to create complex contents. A tap opens one. The map shows only the
 * places this account receives (hidden by default).
 */
public class activityEvents extends activityBase {

    private static final String EXTRA_GROUP = "idGroup";
    private static final String EXTRA_NAME = "groupName";
    private static final String EXTRA_ALLOWED = "eventsAllowed";
    private static final String EXTRA_CREATOR = "idCreator";

    private static final Gson GSON = new Gson();

    private String idGroup;
    private String idCreator;
    private LinearLayout list;
    private ProgressBar progress;
    private TextView empty;
    private Button onMap;
    private List<modelGroupEvent> shown = new ArrayList<>();

    /** The screen of this group's events. */
    @NonNull
    public static Intent intent(@NonNull Context context, @NonNull modelGroup group) {
        // the server of the screen that opens it (HiF DISCUSSION.md, one path for every server)
        return com.project_t48.t8.chat.ChatServers.tag(new Intent(context, activityEvents.class)
                .putExtra(EXTRA_GROUP, group.getIdGroup())
                .putExtra(EXTRA_NAME, group.getName())
                .putExtra(EXTRA_ALLOWED, group.allows(enumGroupContent.event))
                .putExtra(EXTRA_CREATOR, group.getIdUser()), context);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        idGroup = getIntent().getStringExtra(EXTRA_GROUP);
        idCreator = getIntent().getStringExtra(EXTRA_CREATOR);
        if (idGroup == null) {
            finish();
            return;
        }
        final String name = getIntent().getStringExtra(EXTRA_NAME);
        final boolean allowed = getIntent().getBooleanExtra(EXTRA_ALLOWED, true);

        final LinearLayout page = SurveyViews.page(this);
        page.addView(SurveyViews.title(this, getString(R.string.event_list_title, name == null ? "" : name)));
        if (!allowed) {
            page.addView(SurveyViews.text(this, getString(R.string.event_refused_forbidden)), SurveyViews.wide(this, 8));
        } else if (EventRules.canCreate(fonctionUserPreferences.getCircleRights(), true)) {
            final Button create = SurveyViews.button(this, R.string.event_new);
            create.setOnClickListener(v -> startActivity(activityEventCreate.intent(this, idGroup)));
            page.addView(create, SurveyViews.wide(this, 12));
        } else {
            page.addView(SurveyViews.text(this, getString(R.string.event_needs_complex)), SurveyViews.wide(this, 8));
        }

        onMap = SurveyViews.quietButton(this, R.string.map_show);
        onMap.setVisibility(View.GONE);
        onMap.setOnClickListener(v -> showMap(name == null ? getString(R.string.map_title) : name));
        page.addView(onMap, SurveyViews.wide(this, 8));

        progress = new ProgressBar(this);
        page.addView(progress, SurveyViews.wide(this, 16));
        empty = SurveyViews.text(this, getString(R.string.event_list_empty));
        empty.setVisibility(View.GONE);
        page.addView(empty, SurveyViews.wide(this, 16));
        list = SurveyViews.column(this);
        page.addView(list, SurveyViews.wide(this, 8));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (idGroup != null) load();
    }

    private void load() {
        progress.setVisibility(View.VISIBLE);
        server().callAs((client, me) -> client.events().ofGroup(me, idGroup), new t8Call.onResult<>() {
            @Override
            public void onSuccess(List<modelGroupEvent> events) {
                if (isFinishing() || isDestroyed()) return;
                show(events, System.currentTimeMillis());
            }

            @Override
            public void onFailure(@Nullable String reason) {
                if (isFinishing() || isDestroyed()) return;
                progress.setVisibility(View.GONE);
                list.removeAllViews();
                final int refusal = EventRules.refusalOf(reason);
                list.addView(SurveyViews.text(activityEvents.this, refusal != 0 ? getString(refusal)
                        : CallFailureText.of(getResources(), reason, null)));
            }
        });
    }

    /** The places of the events read last, on the map. */
    private void showMap(@NonNull String title) {
        final List<MapPoint> points = new ArrayList<>();
        for (modelGroupEvent event : shown) {
            if (event.isPlaceShown() && MapRules.onEarth(event.getLatitude(), event.getLongitude())) {
                points.add(new MapPoint(event.getLatitude(), event.getLongitude(), event.getTitle(),
                        SurveyViews.date(event.getStartsAt())));
            }
        }
        if (points.isEmpty()) return;
        startActivity(activityMap.intent(this, title, points, 0, 0, 0));
    }

    private void show(@NonNull List<modelGroupEvent> events, long receivedAt) {
        progress.setVisibility(View.GONE);
        list.removeAllViews();
        shown = events;
        onMap.setVisibility(InstanceContents.mapOffered(this) && events.stream().anyMatch(event -> event.isPlaceShown()
                && MapRules.onEarth(event.getLatitude(), event.getLongitude())) ? View.VISIBLE : View.GONE);
        empty.setVisibility(events.isEmpty() ? View.VISIBLE : View.GONE);
        for (modelGroupEvent event : events) {
            final LinearLayout card = SurveyViews.column(this);
            final int padding = SurveyViews.dp(this, 12);
            card.setPadding(padding, padding, padding, padding);
            card.setBackgroundResource(R.drawable.bg_survey_card);
            card.addView(SurveyViews.heading(this, event.getTitle()));
            card.addView(SurveyViews.text(this, EventTexts.state(getResources(), event, receivedAt)));
            card.addView(SurveyViews.text(this, EventTexts.place(getResources(), event)));
            card.addView(SurveyViews.text(this, EventTexts.counts(getResources(), event)));
            final int mine = EventRules.stateOf(event);
            if (mine != 0) card.addView(SurveyViews.text(this, getString(mine)));
            if (event.getIdAuthor().equals(server().idUser()) && !event.getRequested().isEmpty()) {
                card.addView(SurveyViews.text(this, getResources().getQuantityString(R.plurals.event_requests_waiting,
                        event.getRequested().size(), event.getRequested().size())));
            }
            card.setOnClickListener(v -> startActivity(activityEvent.intent(this, GSON.toJson(event), idCreator)));
            list.addView(card, SurveyViews.wide(this, 8));
        }
    }

}
