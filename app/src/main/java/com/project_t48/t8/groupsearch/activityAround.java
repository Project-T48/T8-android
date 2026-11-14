package com.project_t48.t8.groupsearch;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.event.PreciseLocation;
import com.project_t48.t8.fonction.CallFailureText;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.InstanceContents;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.map.MapPoint;
import com.project_t48.t8.map.activityMap;
import com.project_t48.t8.session.ChatSession;
import com.project_t48.t8.survey.SurveyViews;
import com.projectt48.T6.model.modelAroundCentre;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelGroupAround;
import com.projectt48.T6.model.modelUserWs;
import com.projectt48.T7.api.maps;

import java.util.ArrayList;
import java.util.List;

/**
 * « Autour de moi » (HiF APRES-TESTS.md §1): the public and protected groups placed within 5, 20, 50 or 100 km,
 * nearest first. Without the precise position, which the user chooses each time, HiF looks around the city of their
 * IP and forgets the address. « Voir sur la carte » shows the same groups around the same centre.
 */
public class activityAround extends activityBase {

    private RadioGroup radii;
    private CheckBox precise;
    private ProgressBar progress;
    private TextView status;
    private LinearLayout results;
    private Button onMap;
    /** What the last search found, for the map. */
    private maps.around found;
    private boolean searching;

    private final ActivityResultLauncher<String> locationPermission = registerForActivityResult(
            new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    searchPrecisely();
                } else {
                    precise.setChecked(false);
                    snack(getString(R.string.event_location_denied));
                }
            });

    @NonNull
    public static Intent intent(@NonNull Context context) {
        return new Intent(context, activityAround.class);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final LinearLayout page = SurveyViews.page(this);
        page.addView(SurveyViews.title(this, getString(R.string.around_title)));
        page.addView(SurveyViews.text(this, getString(R.string.around_help)), SurveyViews.wide(this, 4));

        page.addView(SurveyViews.heading(this, getString(R.string.around_radius)));
        radii = new RadioGroup(this);
        radii.setOrientation(RadioGroup.HORIZONTAL);
        for (int radius : maps.RADII) {
            final RadioButton button = new RadioButton(this);
            button.setId(View.generateViewId());
            button.setText(getString(R.string.around_km, radius));
            button.setTag(radius);
            radii.addView(button);
            if (radius == maps.DEFAULT_RADIUS) radii.check(button.getId());
        }
        page.addView(radii);

        precise = new CheckBox(this);
        precise.setText(R.string.around_precise);
        page.addView(precise, SurveyViews.wide(this, 8));

        final Button go = SurveyViews.button(this, R.string.around_search);
        go.setOnClickListener(view -> search());
        page.addView(go, SurveyViews.wide(this, 8));

        progress = new ProgressBar(this);
        progress.setVisibility(View.GONE);
        page.addView(progress, SurveyViews.wide(this, 16));
        status = SurveyViews.text(this, "");
        status.setVisibility(View.GONE);
        page.addView(status, SurveyViews.wide(this, 16));
        onMap = SurveyViews.quietButton(this, R.string.map_show);
        onMap.setVisibility(View.GONE);
        onMap.setOnClickListener(view -> showMap());
        page.addView(onMap, SurveyViews.wide(this, 8));
        results = SurveyViews.column(this);
        page.addView(results, SurveyViews.wide(this, 8));
    }

    private int radius() {
        final View checked = radii.findViewById(radii.getCheckedRadioButtonId());
        return checked != null && checked.getTag() instanceof Integer radius ? radius : maps.DEFAULT_RADIUS;
    }

    private void search() {
        if (searching) return;
        if (!precise.isChecked()) {
            run(null, null);
        } else if (PreciseLocation.granted(this)) {
            searchPrecisely();
        } else {
            locationPermission.launch(Manifest.permission.ACCESS_FINE_LOCATION);
        }
    }

    private void searchPrecisely() {
        searching = true;
        progress.setVisibility(View.VISIBLE);
        PreciseLocation.current(this, location -> {
            if (isFinishing() || isDestroyed()) return;
            searching = false;
            if (location == null) {
                progress.setVisibility(View.GONE);
                snack(getString(R.string.event_place_failed));
                return;
            }
            run(location.getLatitude(), location.getLongitude());
        });
    }

    private void run(@Nullable Double latitude, @Nullable Double longitude) {
        searching = true;
        progress.setVisibility(View.VISIBLE);
        status.setVisibility(View.GONE);
        onMap.setVisibility(View.GONE);
        found = null;
        results.removeAllViews();
        final int radius = radius();
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        final ChatSession session = T8Context.session();
        final Context context = getApplicationContext();
        t8Call.run(() -> t8Client.get(context).maps().groupsAround(idUser, radius, latitude, longitude),
                new t8Call.onResult<>() {
                    @Override
                    public void onSuccess(maps.around found) {
                        session.users().request(found.groups().stream().map(modelGroupAround::getIdUser).distinct().toList());
                        if (isFinishing() || isDestroyed()) return;
                        searching = false;
                        show(found);
                    }

                    @Override
                    public void onFailure(@Nullable String reason) {
                        if (isFinishing() || isDestroyed()) return;
                        searching = false;
                        progress.setVisibility(View.GONE);
                        status.setVisibility(View.VISIBLE);
                        status.setText(maps.REASON_LOCATED.equals(reason) ? getString(R.string.around_located)
                                : InstanceContents.REASON_DISABLED.equals(reason) ? getString(R.string.map_disabled)
                                : CallFailureText.of(getResources(), reason, null));
                    }
                });
    }

    /** The groups found last on the map, around the centre of the search. */
    private void showMap() {
        if (found == null) return;
        final List<MapPoint> points = new ArrayList<>();
        for (modelGroupAround group : found.groups()) {
            points.add(new MapPoint(group.getLatitude(), group.getLongitude(), group.getName(),
                    getString(R.string.around_distance, AroundRules.distance(group.getDistance()))));
        }
        final modelAroundCentre centre = found.centre();
        startActivity(activityMap.intent(this, getString(R.string.around_title), points, centre.latitude(),
                centre.longitude(), centre.radius()));
    }

    private void show(@NonNull maps.around found) {
        this.found = found;
        onMap.setVisibility(InstanceContents.mapOffered(this) ? View.VISIBLE : View.GONE);
        progress.setVisibility(View.GONE);
        status.setVisibility(View.VISIBLE);
        final String centre = getString(found.centre().precise() ? R.string.around_centre_precise
                : R.string.around_centre_city, found.centre().radius());
        status.setText(found.groups().isEmpty() ? centre + "\n" + getString(R.string.around_empty) : centre);
        for (modelGroupAround group : found.groups()) results.addView(card(group), SurveyViews.wide(this, 8));
    }

    @NonNull
    private View card(@NonNull modelGroupAround group) {
        final LinearLayout card = SurveyViews.column(this);
        final int padding = SurveyViews.dp(this, 12);
        card.setPadding(padding, padding, padding, padding);
        card.setBackgroundResource(R.drawable.bg_survey_card);
        card.addView(SurveyViews.heading(this, group.getName()));
        card.addView(SurveyViews.text(this, getString(GroupSearchRules.typeLabel(group.getTypeGroup())) + " · "
                + getString(R.string.around_distance, AroundRules.distance(group.getDistance()))));
        if (group.isReported()) card.addView(SurveyViews.text(this, getString(R.string.group_13_circle)));
        if (!TextUtils.isEmpty(group.getDescriptif())) {
            final TextView description = SurveyViews.text(this, group.getDescriptif());
            description.setMaxLines(3);
            description.setEllipsize(TextUtils.TruncateAt.END);
            card.addView(description);
        }
        card.setOnClickListener(view -> openSheet(view, AroundRules.asGroup(group)));
        return card;
    }

    /** The public sheet of the group, once the two profiles (the visitor's and the creator's) are known. */
    private void openSheet(@NonNull View clicked, @NonNull modelGroup group) {
        final ChatSession session = T8Context.session();
        final modelUserWs me = session.users().peek(fonctionUserPreferences.getIdUserCurrent());
        final modelUserWs creator = session.users().peek(group.getIdUser());
        if (me == null || creator == null) {
            session.users().request(List.of(fonctionUserPreferences.getIdUserCurrent(), group.getIdUser()));
            snack(getString(R.string.group_search_sheet_unavailable));
            return;
        }
        new fonctionT8Dialog(this).dialogInfoPublic(clicked.getRootView(), me, creator, group, null, null);
    }

    private void snack(@NonNull String message) {
        fonctionSnackBarService.make(this, message, Snackbar.LENGTH_LONG).show();
    }
}
