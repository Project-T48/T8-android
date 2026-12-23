package com.project_t48.t8.event;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.chip.ChipGroup;
import com.google.gson.Gson;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.design.ActionButton;
import com.project_t48.t8.design.Backdrop;
import com.project_t48.t8.design.GlassViews;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.StateBanner;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.CallFailureText;
import com.project_t48.t8.fonction.InstanceContents;
import com.project_t48.t8.map.MapPoint;
import com.project_t48.t8.map.MapRules;
import com.project_t48.t8.map.activityMap;
import com.project_t48.t8.survey.SurveyViews;
import com.projectt48.T6.enums.enumGroupContent;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelGroupEvent;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * The events of a group (HiF CARTE.md §4): the coming and ongoing ones first, then the past ones (30 days), and « new
 * event » for the members who bought the right to create complex contents. A tap opens one. The map shows only the
 * places this account receives (hidden by default).
 *
 * <p>v2 (HiF INTERFACE-V2-PARTIES.md, part 7; owner, 2026-12-01: « Cartes avec la date »): on the page of the web, the
 * title in a pill, « Nouvel événement » main and « Voir sur la carte » neutral, then one glass card per event as in
 * T9's agenda: its day and month in a column at the start, its title, its hours, its place or zone, and chips for its
 * phase, its registrants and this account's registration; a past event is pale.
 */
public class activityEvents extends activityBase {

    private static final String EXTRA_GROUP = "idGroup";
    private static final String EXTRA_SPACE = "spaceOf";
    private static final String EXTRA_NAME = "groupName";
    private static final String EXTRA_ALLOWED = "eventsAllowed";
    private static final String EXTRA_CREATOR = "idCreator";

    /** A past event, as T9's faded steps ({@code opacity: .6}). */
    static final float PAST_ALPHA = 0.6f;

    private static final Gson GSON = new Gson();

    private String idGroup;
    /** The account's own personal space, where it has the rights of the Masters. */
    private boolean ownSpace;
    private String idCreator;
    private LinearLayout list;
    private ProgressBar progress;
    private StateBanner status;
    private Button onMap;
    private List<modelGroupEvent> shown = new ArrayList<>();

    /** The screen of this group's events. */
    @NonNull
    public static Intent intent(@NonNull Context context, @NonNull modelGroup group) {
        // the server of the screen that opens it (HiF DISCUSSION.md, one path for every server)
        return com.project_t48.t8.chat.ChatServers.tag(new Intent(context, activityEvents.class)
                .putExtra(EXTRA_GROUP, group.getIdGroup())
                .putExtra(EXTRA_SPACE, group.getSpaceOf())
                .putExtra(EXTRA_NAME, group.getName())
                .putExtra(EXTRA_ALLOWED, group.allows(enumGroupContent.event))
                .putExtra(EXTRA_CREATOR, group.getIdUser()), context);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        idGroup = getIntent().getStringExtra(EXTRA_GROUP);
        final String spaceOf = getIntent().getStringExtra(EXTRA_SPACE);
        ownSpace = spaceOf != null && spaceOf.equals(server().idUser());
        idCreator = getIntent().getStringExtra(EXTRA_CREATOR);
        if (idGroup == null) {
            finish();
            return;
        }
        final String name = getIntent().getStringExtra(EXTRA_NAME);
        final boolean allowed = getIntent().getBooleanExtra(EXTRA_ALLOWED, true);

        Backdrop.install(this,this.getWindow().getDecorView(), false);
        setContentView(R.layout.activity_events);
        final Look look = Look.of(this);
        final TextView title = findViewById(R.id.events_title);
        title.setText(getString(R.string.event_list_title, name == null ? "" : name));
        title.setBackground(look.micro(true));

        final TextView reason = findViewById(R.id.events_reason);
        if (!allowed) {
            showReason(reason, look, R.string.event_refused_forbidden);
        } else if (EventRules.canCreate(server().rightsIn(ownSpace), true)) {
            final Button create = findViewById(R.id.events_new);
            ActionButton.dress(create, WaveWindow.Kind.MAIN);
            create.setVisibility(View.VISIBLE);
            create.setOnClickListener(v -> startActivity(activityEventCreate.intent(this, idGroup, ownSpace)));
        } else {
            showReason(reason, look, R.string.event_needs_complex);
        }

        onMap = findViewById(R.id.events_map);
        ActionButton.dress(onMap, WaveWindow.Kind.NEUTRAL);
        onMap.setOnClickListener(v -> showMap(name == null ? getString(R.string.map_title) : name));

        progress = findViewById(R.id.events_progress);
        progress.setIndeterminateTintList(ColorStateList.valueOf(look.ambiance().accent()));
        status = findViewById(R.id.events_status);
        list = findViewById(R.id.events_list);
    }

    /** Why no event can be created here, in a micro-card where the action would be. */
    private static void showReason(@NonNull TextView reason, @NonNull Look look, int text) {
        reason.setText(text);
        reason.setBackground(look.micro(false));
        reason.setVisibility(View.VISIBLE);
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
                onMap.setVisibility(View.GONE);
                final int refusal = EventRules.refusalOf(reason);
                status.show(StateBanner.Kind.ERROR, refusal != 0 ? getString(refusal)
                        : CallFailureText.of(getResources(), reason, null));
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
        if (events.isEmpty()) status.show(StateBanner.Kind.EMPTY, getString(R.string.event_list_empty));
        else status.hide();
        final ZoneId zone = ZoneId.systemDefault();
        final Locale locale = getResources().getConfiguration().getLocales().get(0);
        for (modelGroupEvent event : events) {
            final LinearLayout card = card(event, receivedAt, zone, locale);
            card.setOnClickListener(v -> startActivity(activityEvent.intent(this, GSON.toJson(event), idCreator)));
            list.addView(card, GlassViews.wide(this, R.dimen.v2_space_s));
        }
    }

    /** One event as a line of T9's agenda: the date at the start, then what it is. */
    @NonNull
    private LinearLayout card(@NonNull modelGroupEvent event, long now, @NonNull ZoneId zone, @NonNull Locale locale) {
        final Look look = Look.of(this);
        final LinearLayout card = GlassViews.card(this, true);
        card.setOrientation(LinearLayout.HORIZONTAL);

        final LinearLayout date = new LinearLayout(this);
        date.setOrientation(LinearLayout.VERTICAL);
        date.setGravity(Gravity.CENTER_HORIZONTAL);
        date.setBackground(look.micro(false));
        final int space = getResources().getDimensionPixelSize(R.dimen.v2_space_s);
        date.setPadding(space, space, space, space);
        date.setMinimumWidth(getResources().getDimensionPixelSize(R.dimen.v2_tile));
        final TextView day = GlassViews.text(this, R.style.TextAppearance_T8_V2_Headline,
                EventTexts.day(event.getStartsAt(), zone));
        day.setTextColor(look.color(R.color.v2_text));
        date.addView(day);
        final TextView month = GlassViews.text(this, R.style.TextAppearance_T8_V2_Small,
                EventTexts.month(event.getStartsAt(), zone, locale));
        month.setTextColor(look.color(R.color.v2_text_secondary));
        date.addView(month);
        card.addView(date, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));

        final LinearLayout what = new LinearLayout(this);
        what.setOrientation(LinearLayout.VERTICAL);
        final TextView title = GlassViews.text(this, R.style.TextAppearance_T8_V2_Title, event.getTitle());
        title.setTextColor(look.color(R.color.v2_text));
        what.addView(title);
        final TextView hours = GlassViews.text(this, R.style.TextAppearance_T8_V2_Body,
                EventTexts.hours(event.getStartsAt(), event.getEndsAt(), zone, locale));
        hours.setTextColor(look.color(R.color.v2_text_secondary));
        what.addView(hours);
        final TextView place = GlassViews.text(this, R.style.TextAppearance_T8_V2_Small,
                EventTexts.place(getResources(), event));
        place.setTextColor(look.color(R.color.v2_text_secondary));
        what.addView(place, GlassViews.wide(this, R.dimen.v2_space_xs));
        final ChipGroup chips = GlassViews.chips(this, chips(event, now));
        if (chips != null) what.addView(chips, GlassViews.wide(this, R.dimen.v2_space_s));
        final LinearLayout.LayoutParams rest = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        rest.setMarginStart(getResources().getDimensionPixelSize(R.dimen.v2_space_m));
        card.addView(what, rest);

        if (EventRules.phase(event, now) == EventRules.Phase.past) card.setAlpha(PAST_ALPHA);
        return card;
    }

    /** Its phase, its registrants, this account's registration, the requests waiting for its organiser. */
    @NonNull
    private List<String> chips(@NonNull modelGroupEvent event, long now) {
        final List<String> chips = new ArrayList<>();
        chips.add(getString(EventRules.phaseChip(EventRules.phase(event, now))));
        chips.add(EventTexts.counts(getResources(), event));
        final int mine = EventRules.chipOf(event);
        if (mine != 0) chips.add(getString(mine));
        if (event.getIdAuthor().equals(server().idUser()) && !event.getRequested().isEmpty()) {
            chips.add(getResources().getQuantityString(R.plurals.event_chip_requests, event.getRequested().size(),
                    event.getRequested().size()));
        }
        return chips;
    }
}
