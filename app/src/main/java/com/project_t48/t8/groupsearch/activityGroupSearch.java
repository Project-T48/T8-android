package com.project_t48.t8.groupsearch;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputFilter;
import android.text.InputType;
import android.text.TextUtils;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.adapter.GroupRowActions;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.fonction.CallFailureText;
import com.project_t48.t8.fonction.fonctionActionGroupSuivi;
import com.project_t48.t8.fonction.fonctionDisposeProgressButton;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.fragment.fragmentGroup;
import com.project_t48.t8.service.serviceGroup;
import com.project_t48.t8.session.ChatSession;
import com.project_t48.t8.survey.SurveyViews;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.enums.enumTypeGroup;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelUserWs;

import java.util.List;

/**
 * The search of groups (HiF APRES-TESTS.md §8): by name, identifier, tag or creator, on submit, the most relevant
 * first; and by the city where the groups were created (HiF CARTE.md §3.2: « dans ma ville » or a city of the list),
 * for whoever holds « contenus complexes » where the HiF offers the map. A tap on a public or protected group opens its sheet (follow, ask to enter, surveys, report); a private group,
 * found by its exact name only, offers « ask to enter ».
 *
 * <p>Only the current server is searched: the merge of every server where the user has an account waits for the
 * multi-account T8.
 */
public class activityGroupSearch extends activityBase implements GroupRowActions.Host {

    private EditText query;
    private ProgressBar progress;
    private TextView status;
    private LinearLayout results;
    private GroupRowActions actions;
    private boolean searching;
    /** The city chosen: {@code null} for none, {@code groups.CITY_MINE} for the city of the caller's address. */
    @Nullable
    private String city;
    @Nullable
    private String country;
    private TextView cityChosen;

    @NonNull
    public static Intent intent(@NonNull Context context) {
        return new Intent(context, activityGroupSearch.class);
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        actions = new GroupRowActions(this, this, T8Context.session());

        final LinearLayout page = SurveyViews.page(this);
        page.addView(SurveyViews.title(this, getString(R.string.group_search_title)));
        page.addView(SurveyViews.text(this, getString(R.string.group_search_help)), SurveyViews.wide(this, 4));

        query = new EditText(this);
        query.setHint(R.string.group_search_hint);
        query.setSingleLine(true);
        query.setInputType(InputType.TYPE_CLASS_TEXT);
        query.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        query.setFilters(new InputFilter[]{new InputFilter.LengthFilter(GroupSearchRules.MAX_QUERY)});
        query.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_SEARCH) return false;
            search();
            return true;
        });
        page.addView(query, SurveyViews.wide(this, 12));

        final Button go = SurveyViews.button(this, R.string.group_search_button);
        go.setOnClickListener(view -> search());
        page.addView(go, SurveyViews.wide(this, 8));
        // the city criterion (HiF CARTE.md §3.2): the right « contenus complexes », the map offered by the HiF
        final com.projectt48.T6.model.modelCircleRights rights = fonctionUserPreferences.getCircleRights();
        if (rights != null && rights.complexContent() && com.project_t48.t8.fonction.InstanceContents.mapOffered(this)) {
            final Button byCity = SurveyViews.quietButton(this, R.string.search_city);
            byCity.setOnClickListener(view -> chooseCity());
            page.addView(byCity, SurveyViews.wide(this, 4));
            cityChosen = SurveyViews.text(this, "");
            cityChosen.setVisibility(View.GONE);
            page.addView(cityChosen, SurveyViews.wide(this, 4));
        }

        progress = new ProgressBar(this);
        progress.setVisibility(View.GONE);
        page.addView(progress, SurveyViews.wide(this, 16));
        status = SurveyViews.text(this, "");
        status.setVisibility(View.GONE);
        page.addView(status, SurveyViews.wide(this, 16));
        results = SurveyViews.column(this);
        page.addView(results, SurveyViews.wide(this, 8));
    }

    /** « Dans ma ville », the cities HiF knows, or « Toutes les villes »; the search starts once one is chosen. */
    private void chooseCity() {
        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        final Context context = getApplicationContext();
        t8Call.run(() -> t8Client.get(context).groups().cities(idUser), new t8Call.onResult<>() {
            @Override
            public void onSuccess(List<com.projectt48.T6.model.modelCity> cities) {
                if (isFinishing() || isDestroyed()) return;
                showCities(cities == null ? List.of() : cities);
            }

            @Override
            public void onFailure(@Nullable String reason) {
                if (isFinishing() || isDestroyed()) return;
                showCities(List.of());
            }
        });
    }

    private void showCities(@NonNull List<com.projectt48.T6.model.modelCity> cities) {
        final List<String> labels = new java.util.ArrayList<>();
        labels.add(getString(R.string.search_city_mine));
        for (com.projectt48.T6.model.modelCity known : cities) {
            labels.add(getString(R.string.search_city_groups, com.project_t48.t8.map.CityRules.label(known), known.getGroups()));
        }
        labels.add(getString(R.string.search_city_clear));
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle(R.string.search_city)
                .setItems(labels.toArray(new String[0]), (shown, which) -> {
                    if (which == 0) {
                        setCity(com.projectt48.T7.api.groups.CITY_MINE, null, getString(R.string.search_city_mine));
                    } else if (which == labels.size() - 1) {
                        setCity(null, null, null);
                        return;
                    } else {
                        final com.projectt48.T6.model.modelCity chosen = cities.get(which - 1);
                        setCity(chosen.getCity(), chosen.getCountry(), com.project_t48.t8.map.CityRules.label(chosen));
                    }
                    search();
                })
                .show();
    }

    private void setCity(@Nullable String chosenCity, @Nullable String chosenCountry, @Nullable String label) {
        city = chosenCity;
        country = chosenCountry;
        if (cityChosen == null) return;
        cityChosen.setText(label == null ? "" : getString(R.string.search_city_chosen, label));
        cityChosen.setVisibility(label == null ? View.GONE : View.VISIBLE);
    }

    private void search() {
        final int problem = GroupSearchRules.problemOf(query.getText(), city != null);
        if (problem != 0) {
            query.setError(getString(problem));
            return;
        }
        if (searching) return;
        final String text = GroupSearchRules.queryOf(query.getText());
        final String wantedCity = city;
        final String wantedCountry = country;
        hideKeyboard();
        searching = true;
        progress.setVisibility(View.VISIBLE);
        status.setVisibility(View.GONE);
        results.removeAllViews();

        final String idUser = fonctionUserPreferences.getIdUserCurrent();
        final ChatSession session = T8Context.session();
        final Context context = getApplicationContext();
        t8Call.run(() -> t8Client.get(context).groups().search(idUser, text, wantedCity, wantedCountry), new t8Call.onResult<>() {
            @Override
            public void onSuccess(List<modelGroup> groups) {
                // the creators' profiles open the group sheet: asked now (from the display thread the directory
                // sends without waiting), so that a tap finds them
                session.users().request(GroupSearchRules.creatorsOf(groups));
                if (isFinishing() || isDestroyed()) return;
                searching = false;
                show(groups);
            }

            @Override
            public void onFailure(@Nullable String reason) {
                if (isFinishing() || isDestroyed()) return;
                searching = false;
                progress.setVisibility(View.GONE);
                status.setText("var".equals(reason) ? getString(R.string.group_search_too_long)
                        : "complex".equals(reason) ? getString(R.string.search_city_complex)
                        : "located".equals(reason) ? getString(R.string.search_city_located)
                        : CallFailureText.of(getResources(), reason, null));
                status.setVisibility(View.VISIBLE);
            }
        });
    }

    private void show(@NonNull List<modelGroup> groups) {
        progress.setVisibility(View.GONE);
        results.removeAllViews();
        if (groups.isEmpty()) {
            status.setText(R.string.group_search_empty);
            status.setVisibility(View.VISIBLE);
            return;
        }
        for (modelGroup group : groups) results.addView(card(group), SurveyViews.wide(this, 8));
    }

    @NonNull
    private View card(@NonNull modelGroup group) {
        final LinearLayout card = SurveyViews.column(this);
        final int padding = SurveyViews.dp(this, 12);
        card.setPadding(padding, padding, padding, padding);
        card.setBackgroundResource(R.drawable.bg_survey_card);

        final TextView name = SurveyViews.heading(this, group.getName());
        name.setPadding(0, 0, 0, SurveyViews.dp(this, 4));
        card.addView(name);
        card.addView(SurveyViews.text(this, describe(group)));
        if (!TextUtils.isEmpty(group.getDescriptif())) {
            final TextView description = SurveyViews.text(this, group.getDescriptif());
            description.setMaxLines(3);
            description.setEllipsize(TextUtils.TruncateAt.END);
            card.addView(description);
        }
        final String tags = GroupSearchRules.tagsLine(group.getTags());
        if (!tags.isEmpty()) card.addView(SurveyViews.text(this, tags));

        final String idGroup = group.getIdGroup();
        final boolean followed = fonctionUserPreferences.getModelGroupByRequest(idGroup, enumRefActionGroupSuivi.suivi) != null;
        final boolean known = fonctionUserPreferences.getModelGroupByRequest(idGroup, null) != null;
        switch (GroupSearchRules.actionOf(group.getTypeGroup(), followed, known)) {
            case OPEN -> {
                card.addView(SurveyViews.text(this, getString(R.string.group_search_followed)));
                final Button open = SurveyViews.quietButton(this, R.string.group_search_open);
                open.setOnClickListener(view -> actions.open(group));
                card.addView(open);
            }
            case REQUEST -> {
                final Button request = SurveyViews.button(this, R.string.group_search_request);
                final fonctionDisposeProgressButton waiting = new fonctionDisposeProgressButton(this, request,
                        ContextCompat.getColor(this, R.color.color_Green), 10, 8, true);
                request.setOnClickListener(view -> {
                    waiting.left();
                    new fonctionActionGroupSuivi(this, fonctionUserPreferences.getIdUserCurrent(),
                            System.currentTimeMillis(), group, enumRefActionGroupSuivi.request, null, waiting, -1,
                            null).send();
                });
                card.addView(request, SurveyViews.wide(this, 8));
            }
            case PENDING -> card.addView(SurveyViews.text(this, getString(R.string.group_search_pending)));
            case SHEET -> {
                // the sheet of the group is the tap on its card, below
            }
        }
        // a private group comes without its description: its sheet would be empty
        if (group.getTypeGroup() != enumTypeGroup.Private) card.setOnClickListener(view -> openSheet(view, group));
        return card;
    }

    /** « Public · 12 members », « Private ». */
    @NonNull
    private String describe(@NonNull modelGroup group) {
        final String type = getString(GroupSearchRules.typeLabel(group.getTypeGroup()));
        if (group.getTypeGroup() == enumTypeGroup.Private) return type;
        final int members = group.getInfoUser() != null ? group.getInfoUser().getNbUser() : 0;
        final String line = type + " · " + getResources().getQuantityString(R.plurals.group_search_members, members, members);
        // the city where it was created, when its creator gave it and HiF lets this account see it (CARTE.md §3.2)
        final String created = com.project_t48.t8.map.CityRules.label(group.getCity());
        return created.isEmpty() ? line : line + " · " + created;
    }

    /** The public sheet of the group, once the two profiles (the visitor's and the creator's) are known. */
    private void openSheet(@NonNull View clicked, @NonNull modelGroup group) {
        final ChatSession session = T8Context.session();
        final modelUserWs me = session.users().peek(fonctionUserPreferences.getIdUserCurrent());
        final modelUserWs creator = session.users().peek(group.getIdUser());
        if (me == null || creator == null) {
            // asked again without waiting (display thread): the next tap may find them
            session.users().request(List.of(fonctionUserPreferences.getIdUserCurrent(), group.getIdUser()));
            fonctionSnackBarService.make(this, getString(R.string.group_search_sheet_unavailable), Snackbar.LENGTH_LONG).show();
            return;
        }
        new fonctionT8Dialog(this).dialogInfoPublic(clicked.getRootView(), me, creator, group, null, null);
    }

    private void hideKeyboard() {
        final InputMethodManager keyboard = getSystemService(InputMethodManager.class);
        if (keyboard != null) keyboard.hideSoftInputFromWindow(query.getWindowToken(), 0);
    }

    @Override
    public void openGroup(@NonNull String idGroup) {
        startService(new Intent(this, serviceGroup.class).putExtra(fragmentGroup.EXTRA_ID_GROUP, idGroup));
    }

    @Override
    public void showError(@NonNull String message) {
        runOnUiThread(() -> fonctionSnackBarService.make(this, message, Snackbar.LENGTH_LONG).show());
    }
}
