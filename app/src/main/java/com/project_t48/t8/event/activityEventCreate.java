package com.project_t48.t8.event;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.core.view.ViewCompat;
import androidx.core.widget.TextViewCompat;

import com.google.android.material.chip.ChipGroup;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;
import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.design.ActionButton;
import com.project_t48.t8.design.Backdrop;
import com.project_t48.t8.design.CheckChip;
import com.project_t48.t8.design.EdgeField;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.PillTabs;
import com.project_t48.t8.design.T9Switch;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.CallFailureText;
import com.project_t48.t8.fonction.PointsText;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.map.MiniMap;
import com.project_t48.t8.map.activityMap;
import com.project_t48.t8.survey.SurveyViews;
import com.projectt48.T6.enums.enumEventPrivate;
import com.projectt48.T6.model.modelCircleRights;
import com.projectt48.T6.model.modelGroupEvent;
import com.projectt48.T6.model.modelSurvey;

import java.util.ArrayList;
import java.util.List;

/**
 * Creates an event in a group (HiF CARTE.md §4.2): a title, a description, a start and a duration, a rendezvous place
 * placed on the map (or the precise position of the phone), hidden by default, and optionally a private content handed
 * on the spot to the accepted registrants (a text, an https address, a survey of the group). It costs 5 points divided
 * by the weight of the circle; the price shown is HiF's.
 *
 * <p>v2 (HiF INTERFACE-V2-PARTIES.md, part 7; owner, 2026-12-01: « Cartes + pastilles », « Fenêtre à vague », « Puces +
 * − / + », « Panneau du bas »): on the page of the web, four glass cards. The start is a micro-card that opens the
 * calendar then the time in a wave window ({@link StartWindow}); the duration is the usual ones in chips and « − 3 h + »;
 * the place has its mini-map and the T9 switch; the kind of private content is in pills, its survey chosen in a bottom
 * panel; the price in a micro-card, « Créer l'événement » main.
 */
public class activityEventCreate extends activityBase {

    private static final String EXTRA_GROUP = "idGroup";
    /** Is the group the account's own personal space, where it has the rights of the Masters? */
    private static final String EXTRA_OWN_SPACE = "ownSpace";
    /** The kinds of private content, in the order of the pills. */
    private static final enumEventPrivate[] KINDS = {enumEventPrivate.none, enumEventPrivate.text, enumEventPrivate.url,
            enumEventPrivate.survey};
    private static final int[] KIND_LABELS = {R.string.event_private_none, R.string.event_private_text,
            R.string.event_private_url, R.string.event_private_survey};
    /** A step of the duration that can do nothing more. */
    private static final float DISABLED_ALPHA = 0.35f;

    private String idGroup;
    private boolean ownSpace;
    private EditText title;
    private EditText description;
    private Button start;
    private ChipGroup durations;
    private final List<CheckBox> durationChips = new ArrayList<>();
    private Button less;
    private Button more;
    private TextView hoursShown;
    private TextView placeChosen;
    private ImageView placeMap;
    private SwitchCompat placeVisible;
    private EditText privateText;
    private Button surveyChoice;
    private TextView surveysState;
    private Button send;
    private int maxHours;
    private int hours;

    private Long startsAt;
    private Double latitude;
    private Double longitude;
    private enumEventPrivate kind = enumEventPrivate.none;
    /** The open surveys of the group, once read; the one chosen. */
    @Nullable
    private List<modelSurvey> openSurveys;
    @Nullable
    private modelSurvey surveyChosen;

    private final ActivityResultLauncher<String> locationPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) locate();
                else snack(getString(R.string.event_location_denied));
            });

    private final ActivityResultLauncher<Intent> pickOnMap = registerForActivityResult(
            new ActivityResultContracts.StartActivityForResult(), result -> {
                final Intent data = result.getData();
                if (result.getResultCode() != RESULT_OK || data == null) return;
                latitude = data.getDoubleExtra(activityMap.RESULT_LATITUDE, 0);
                longitude = data.getDoubleExtra(activityMap.RESULT_LONGITUDE, 0);
                showPlace();
            });

    @NonNull
    public static Intent intent(@NonNull Context context, @NonNull String idGroup, boolean ownSpace) {
        return com.project_t48.t8.chat.ChatServers.tag(new Intent(context, activityEventCreate.class).putExtra(EXTRA_GROUP, idGroup)
                .putExtra(EXTRA_OWN_SPACE, ownSpace), context);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        idGroup = getIntent().getStringExtra(EXTRA_GROUP);
        ownSpace = getIntent().getBooleanExtra(EXTRA_OWN_SPACE, false);
        if (idGroup == null) {
            finish();
            return;
        }
        Backdrop.install(this,this.getWindow().getDecorView(), false);
        setContentView(R.layout.activity_event_create);
        final Look look = Look.of(this);
        findViewById(R.id.event_create_title).setBackground(look.micro(true));
        for (int card : new int[]{R.id.event_create_card_event, R.id.event_create_card_when, R.id.event_create_card_place,
                R.id.event_create_card_private}) {
            findViewById(card).setBackground(look.card(false));
        }

        title = findViewById(R.id.event_create_name);
        EdgeField.dress(title);
        title.setFilters(new InputFilter[]{new InputFilter.LengthFilter(EventRules.maxTitle())});
        description = findViewById(R.id.event_create_description);
        EdgeField.dress(description);
        description.setFilters(new InputFilter[]{new InputFilter.LengthFilter(EventRules.maxDescription())});

        start = findViewById(R.id.event_create_start);
        ActionButton.dress(start, WaveWindow.Kind.NEUTRAL);
        start.setOnClickListener(v -> StartWindow.show(this, startsAt, System.currentTimeMillis(), chosen -> {
            startsAt = chosen;
            start.setText(SurveyViews.date(chosen));
            start.setContentDescription(getString(R.string.event_start_chosen, SurveyViews.date(chosen)));
        }));

        durationSection(look);
        placeSection();
        privateSection(look);

        final modelCircleRights rights = server().rightsIn(ownSpace);
        final double cost = rights == null ? -1 : rights.cost("event");
        final TextView price = findViewById(R.id.event_create_cost);
        price.setText(cost < 0 ? getString(R.string.event_cost_unknown)
                : getString(R.string.event_cost, PointsText.number(getResources(), cost)));
        price.setBackground(look.micro(false));

        send = findViewById(R.id.event_create_send);
        ActionButton.dress(send, WaveWindow.Kind.MAIN);
        send.setOnClickListener(v -> send());
        send.setEnabled(maxHours >= 1);
    }

    // ------------------------------------------------------------------ the duration

    /** The usual durations the circle allows in chips, and « − 3 h + » hour by hour (owner, « Puces + − / + »). */
    private void durationSection(@NonNull Look look) {
        // the circle limits the duration: its display hours read as days (owner, 2026-11-14)
        maxHours = EventRules.maxHours(server().rightsIn(ownSpace));
        final TextView label = findViewById(R.id.event_create_duration_label);
        label.setText(getString(R.string.event_field_duration, maxHours / 24));
        if (maxHours < 1) findViewById(R.id.event_create_no_hours).setVisibility(View.VISIBLE);
        hours = Math.max(1, Math.min(2, maxHours));

        durations = findViewById(R.id.event_create_durations);
        for (int value : EventRules.durationChips(maxHours)) {
            final CheckBox chip = new CheckBox(this);
            chip.setText(duration(value));
            chip.setTag(value);
            CheckChip.dress(chip);
            chip.setOnClickListener(v -> setHours(value));
            durations.addView(chip);
            durationChips.add(chip);
        }

        final View stepper = findViewById(R.id.event_create_stepper);
        stepper.setBackground(look.micro(false));
        less = findViewById(R.id.event_create_less);
        more = findViewById(R.id.event_create_more);
        for (Button step : new Button[]{less, more}) {
            TextViewCompat.setTextAppearance(step, R.style.TextAppearance_T8_V2_Title);
            step.setTextColor(look.color(R.color.v2_text));
            step.setPadding(0, 0, 0, 0);
            step.setMinWidth(0);
            step.setMinimumWidth(0);
            step.setStateListAnimator(null);
            // the theme's tint would paint the whole micro-card with the primary colour
            ViewCompat.setBackgroundTintList(step, null);
            step.setBackground(look.pressable(new ColorDrawable(Color.TRANSPARENT)));
        }
        less.setOnClickListener(v -> setHours(hours - 1));
        more.setOnClickListener(v -> setHours(hours + 1));
        hoursShown = findViewById(R.id.event_create_hours);
        hoursShown.setTextColor(look.color(R.color.v2_text));
        setHours(hours);
    }

    private void setHours(int value) {
        hours = Math.max(1, Math.min(Math.max(1, maxHours), value));
        hoursShown.setText(duration(hours));
        for (CheckBox chip : durationChips) chip.setChecked(Integer.valueOf(hours).equals(chip.getTag()));
        final boolean usable = maxHours >= 1;
        step(less, usable && hours > 1);
        step(more, usable && hours < maxHours);
    }

    private static void step(@NonNull Button button, boolean enabled) {
        button.setEnabled(enabled);
        button.setAlpha(enabled ? 1f : DISABLED_ALPHA);
    }

    /** « 3 h », « 1 j », « 1 j 6 h ». */
    @NonNull
    private String duration(int value) {
        final int[] split = EventRules.split(value);
        if (split[0] == 0) return getString(R.string.event_duration_hours, split[1]);
        if (split[1] == 0) return getString(R.string.event_duration_days, split[0]);
        return getString(R.string.event_duration_days_hours, split[0], split[1]);
    }

    // ------------------------------------------------------------------ the place

    private void placeSection() {
        placeChosen = findViewById(R.id.event_create_place);
        placeMap = findViewById(R.id.event_create_place_map);
        placeMap.setBackground(Look.of(this).micro(false));
        placeMap.setClipToOutline(true);
        final Button onMap = findViewById(R.id.event_create_on_map);
        ActionButton.dress(onMap, WaveWindow.Kind.NEUTRAL);
        onMap.setOnClickListener(v -> pickOnMap.launch(activityMap.pick(this, getString(R.string.event_place_label),
                latitude, longitude)));
        final Button precise = findViewById(R.id.event_create_precise);
        ActionButton.dress(precise, WaveWindow.Kind.NEUTRAL);
        precise.setOnClickListener(v -> askPrecise());
        placeVisible = findViewById(R.id.event_create_place_visible);
        T9Switch.dress(placeVisible);
    }

    private void askPrecise() {
        if (PreciseLocation.granted(this)) locate();
        else locationPermission.launch(Manifest.permission.ACCESS_FINE_LOCATION);
    }

    private void locate() {
        placeChosen.setText(R.string.event_place_waiting);
        PreciseLocation.current(this, location -> {
            if (isFinishing() || isDestroyed()) return;
            if (location == null) {
                showPlace();
                snack(getString(R.string.event_place_failed));
                return;
            }
            latitude = location.getLatitude();
            longitude = location.getLongitude();
            showPlace();
        });
    }

    private void showPlace() {
        if (latitude == null || longitude == null) {
            placeChosen.setText(R.string.event_place_none);
            placeMap.setVisibility(View.GONE);
            return;
        }
        placeChosen.setText(getString(R.string.event_place_chosen_precise, EventTexts.position(latitude, longitude)));
        MiniMap.showPlace(placeMap, latitude, longitude);
    }

    // ------------------------------------------------------------------ the private content

    private void privateSection(@NonNull Look look) {
        privateText = findViewById(R.id.event_create_private_text);
        EdgeField.dress(privateText);
        surveyChoice = findViewById(R.id.event_create_survey);
        ActionButton.dress(surveyChoice, WaveWindow.Kind.NEUTRAL);
        surveyChoice.setOnClickListener(v -> chooseSurvey());
        surveysState = findViewById(R.id.event_create_survey_state);
        surveysState.setTextColor(look.color(R.color.v2_text));

        final TabLayout kinds = findViewById(R.id.event_create_kinds);
        PillTabs.dress(kinds);
        kinds.removeAllTabs();
        for (int label : KIND_LABELS) kinds.addTab(kinds.newTab().setText(label));
        kinds.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                final int position = tab.getPosition();
                kindChosen(position >= 0 && position < KINDS.length ? KINDS[position] : enumEventPrivate.none);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
        kindChosen(enumEventPrivate.none);
    }

    private void kindChosen(@NonNull enumEventPrivate chosen) {
        kind = chosen;
        privateText.setVisibility(chosen == enumEventPrivate.text || chosen == enumEventPrivate.url ? View.VISIBLE : View.GONE);
        if (chosen == enumEventPrivate.text) {
            privateText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE
                    | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
            privateText.setFilters(new InputFilter[]{new InputFilter.LengthFilter(EventRules.maxPrivateText())});
            privateText.setHint(R.string.event_private_text_hint);
        } else if (chosen == enumEventPrivate.url) {
            privateText.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
            privateText.setFilters(new InputFilter[]{new InputFilter.LengthFilter(EventRules.maxUrl())});
            privateText.setHint(R.string.event_private_url_hint);
        }
        final boolean survey = chosen == enumEventPrivate.survey;
        surveyChoice.setVisibility(survey ? View.VISIBLE : View.GONE);
        surveysState.setVisibility(View.GONE);
        if (survey && openSurveys == null) loadSurveys(false);
    }

    /** The open surveys of the group; {@code thenChoose} opens the panel once they are read. */
    private void loadSurveys(boolean thenChoose) {
        surveysState.setText(R.string.event_private_survey_loading);
        surveysState.setVisibility(View.VISIBLE);
        server().callAs((client, me) -> client.surveys().ofGroup(me, idGroup), new t8Call.onResult<>() {
            @Override
            public void onSuccess(List<modelSurvey> found) {
                if (isFinishing() || isDestroyed()) return;
                final long now = System.currentTimeMillis();
                final List<modelSurvey> open = new ArrayList<>();
                for (modelSurvey survey : found) if (!survey.isClosed(now)) open.add(survey);
                openSurveys = open;
                if (open.isEmpty()) {
                    surveysState.setText(R.string.event_private_survey_none);
                    return;
                }
                surveysState.setVisibility(View.GONE);
                if (thenChoose) chooseSurvey();
            }

            @Override
            public void onFailure(@Nullable String reason) {
                if (isFinishing() || isDestroyed()) return;
                surveysState.setText(CallFailureText.of(getResources(), reason, null));
            }
        });
    }

    /** The open surveys in a bottom panel, the one chosen bordered by the ambiance (owner, « Panneau du bas »). */
    private void chooseSurvey() {
        if (openSurveys == null) {
            loadSurveys(true);
            return;
        }
        if (openSurveys.isEmpty()) {
            surveysState.setText(R.string.event_private_survey_none);
            surveysState.setVisibility(View.VISIBLE);
            return;
        }
        final WaveWindow sheet = WaveWindow.sheet(this).title(R.string.event_private_survey_sheet);
        for (modelSurvey survey : openSurveys) {
            final boolean chosen = surveyChosen != null && surveyChosen.getIdSurvey().equals(survey.getIdSurvey());
            final Button choice = sheet.action(survey.getTitle(), chosen ? WaveWindow.Kind.MAIN : WaveWindow.Kind.NEUTRAL,
                    shown -> {
                        shown.dismiss();
                        surveyChosen = survey;
                        surveyChoice.setText(survey.getTitle());
                        surveyChoice.setContentDescription(getString(R.string.event_private_survey_chosen,
                                survey.getTitle()));
                    });
            if (chosen) choice.setContentDescription(getString(R.string.setting_choice_current, survey.getTitle()));
        }
        sheet.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
        sheet.show("événement : enquête remise sur place");
    }

    @NonNull
    private String privateValue(@NonNull enumEventPrivate chosen) {
        return switch (chosen) {
            case none -> "";
            case text, url -> privateText.getText().toString().strip();
            case survey -> surveyChosen == null ? "" : surveyChosen.getIdSurvey();
        };
    }

    // ------------------------------------------------------------------ sending

    private void send() {
        final String typedTitle = title.getText().toString().strip();
        final String typedDescription = description.getText().toString().strip();
        final long begin = startsAt == null ? -1 : startsAt;
        final String value = privateValue(kind);
        final int problem = EventRules.problemOf(typedTitle, typedDescription, latitude != null && longitude != null,
                begin, hours, maxHours, kind, value, System.currentTimeMillis());
        // a field that is wrong turns red, with its reason (as the creation of a group)
        EdgeField.invalid(title, problem == R.string.event_problem_title);
        EdgeField.invalid(description, problem == R.string.event_problem_description);
        EdgeField.invalid(privateText, problem == R.string.event_problem_private_text
                || problem == R.string.event_problem_private_url);
        if (problem != 0) {
            snack(getString(problem));
            return;
        }
        final modelGroupEvent event = new modelGroupEvent();
        event.setTitle(typedTitle);
        event.setDescription(typedDescription);
        event.setLatitude(latitude);
        event.setLongitude(longitude);
        event.setStartsAt(begin);
        event.setEndsAt(begin + hours * 3_600_000L);
        event.setPlaceVisible(placeVisible.isChecked());

        final enumEventPrivate chosenKind = kind;
        send.setEnabled(false);
        server().callAs((client, me) -> client.events().create(me, idGroup, event, chosenKind, value), new t8Call.onResult<>() {
            @Override
            public void onSuccess(String idEvent) {
                if (isFinishing() || isDestroyed()) return;
                finish();
            }

            @Override
            public void onFailure(@Nullable String reason) {
                if (isFinishing() || isDestroyed()) return;
                send.setEnabled(true);
                final int refusal = EventRules.refusalOf(reason);
                snack(refusal != 0 ? getString(refusal) : CallFailureText.of(getResources(), reason, null));
            }
        });
    }

    private void snack(@NonNull String message) {
        fonctionSnackBarService.make(this, message, Snackbar.LENGTH_LONG).show();
    }
}
