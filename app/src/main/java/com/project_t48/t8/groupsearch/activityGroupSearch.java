package com.project_t48.t8.groupsearch;

import com.project_t48.t8.client.AppAccount;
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
import com.project_t48.t8.chat.ChatServer;
import com.project_t48.t8.chat.ChatServers;
import com.project_t48.t8.client.t8Call;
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
import com.projectt48.T7.api.clientT7;
import com.projectt48.T7.records.followedGroups;
import com.projectt48.T7.records.result;

import java.util.ArrayList;
import java.util.List;

/**
 * The search of groups (HiF APRES-TESTS.md §8): by name, identifier, tag or creator, on submit, the most relevant
 * first; and by the city where the groups were created (HiF CARTE.md §3.2: « dans ma ville » or a city of the list),
 * for whoever holds « contenus complexes » where the HiF offers the map. A tap on a public or protected group opens its sheet (follow, ask to enter, surveys, report); a private group,
 * found by its exact name only, offers « ask to enter ».
 *
 * <p>Every server the account uses is searched, the main one first, then each favourite that has its stream (owner,
 * 2026-11-17: « tous les serveurs utilisent le fonctionnement du master, parcours unique et unifié »): each answers
 * under its name, and what a card does (open, ask to enter, its sheet) happens on that server, with the account's id
 * there.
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
        final com.projectt48.T6.model.modelCircleRights rights = AppAccount.state().rights();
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

    /**
     * « Dans ma ville », the cities known on every server the account uses (one line per city), or « Toutes les
     * villes »; the search starts once one is chosen.
     */
    private void chooseCity() {
        ChatServers.all(servers -> {
            if (isFinishing() || isDestroyed()) return;
            final List<List<com.projectt48.T6.model.modelCity>> answers = new ArrayList<>();
            final int[] pending = {servers.size()};
            for (ChatServer server : servers) {
                server.callAs((client, idUser) -> client.groups().cities(idUser), new t8Call.onResult<>() {
                    @Override
                    public void onSuccess(List<com.projectt48.T6.model.modelCity> cities) {
                        answered(cities);
                    }

                    @Override
                    public void onFailure(@Nullable String reason) {
                        answered(null);
                    }

                    private void answered(@Nullable List<com.projectt48.T6.model.modelCity> cities) {
                        if (cities != null) answers.add(cities);
                        if (--pending[0] > 0 || isFinishing() || isDestroyed()) return;
                        showCities(GroupSearchRules.mergeCities(answers));
                    }
                });
            }
        });
    }

    private void showCities(@NonNull List<com.projectt48.T6.model.modelCity> cities) {
        // a bottom panel of choices (part 1 of HiF INTERFACE-V2-PARTIES.md): my city, each city known, no city
        final com.project_t48.t8.design.WaveWindow sheet = com.project_t48.t8.design.WaveWindow.sheet(this)
                .title(R.string.search_city);
        sheet.action(R.string.search_city_mine, com.project_t48.t8.design.WaveWindow.Kind.NEUTRAL, shown -> {
            shown.dismiss();
            setCity(com.projectt48.T7.api.groups.CITY_MINE, null, getString(R.string.search_city_mine));
            search();
        });
        for (com.projectt48.T6.model.modelCity known : cities) {
            sheet.action(getString(R.string.search_city_groups, com.project_t48.t8.map.CityRules.label(known), known.getGroups()),
                    com.project_t48.t8.design.WaveWindow.Kind.NEUTRAL, shown -> {
                        shown.dismiss();
                        setCity(known.getCity(), known.getCountry(), com.project_t48.t8.map.CityRules.label(known));
                        search();
                    });
        }
        sheet.action(R.string.search_city_clear, com.project_t48.t8.design.WaveWindow.Kind.NEUTRAL, shown -> {
            shown.dismiss();
            setCity(null, null, null);
        });
        sheet.show("recherche : ville");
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

        // every server the account uses, the main one first (owner, 2026-11-17: one path for every server)
        ChatServers.all(servers -> {
            if (isFinishing() || isDestroyed()) return;
            searchOn(servers, text, wantedCity, wantedCountry);
        });
    }

    /** The same search on each server: its answer under its name, each of its cards acting on it. */
    private void searchOn(@NonNull List<ChatServer> servers, @NonNull String text, @Nullable String wantedCity,
                          @Nullable String wantedCountry) {
        final boolean several = servers.size() > 1;
        final int[] pending = {servers.size()};
        final int[] found = {0};
        final String[] alone = {null};
        for (ChatServer server : servers) {
            // one section per server, in their order, whichever answers first
            final LinearLayout section = SurveyViews.column(this);
            results.addView(section, SurveyViews.wide(this, 8));
            server.callAs((client, idUser) -> read(client, idUser, text, wantedCity, wantedCountry),
                    new t8Call.onResult<>() {
                        @Override
                        public void onSuccess(GroupSearchRules.Found answer) {
                            // the creators' profiles open the group sheet: asked now, on that server (from the
                            // display thread the directory sends without waiting), so that a tap finds them
                            ChatServers.session(server).users().request(GroupSearchRules.creatorsOf(answer.groups()));
                            if (isFinishing() || isDestroyed()) return;
                            found[0] += answer.groups().size();
                            showFound(section, server, several, answer);
                            finished();
                        }

                        @Override
                        public void onFailure(@Nullable String reason) {
                            if (isFinishing() || isDestroyed()) return;
                            final String why = failureText(reason);
                            if (several) {
                                section.addView(SurveyViews.text(activityGroupSearch.this,
                                        getString(R.string.group_search_server_failed, titleOf(server), why)));
                            } else {
                                alone[0] = why;
                            }
                            finished();
                        }

                        private void finished() {
                            if (--pending[0] > 0) return;
                            searching = false;
                            progress.setVisibility(View.GONE);
                            if (found[0] > 0) return;
                            status.setText(alone[0] != null ? alone[0] : getString(R.string.group_search_empty));
                            status.setVisibility(View.VISIBLE);
                        }
                    });
        }
    }

    /** On that server's thread: the groups found, and the account's ties to groups there. */
    @NonNull
    private static result<GroupSearchRules.Found> read(@NonNull clientT7 client, @Nullable String idUser,
                                                       @NonNull String text, @Nullable String wantedCity,
                                                       @Nullable String wantedCountry) {
        final result<List<modelGroup>> groups = client.groups().search(idUser, text, wantedCity, wantedCountry);
        if (!groups.successful()) return result.failure(groups.reason());
        final result<followedGroups> ties = client.groups().followedBy(idUser);
        return result.success(GroupSearchRules.found(groups.value(), idUser,
                ties.successful() && ties.value() != null ? ties.value().requests() : null));
    }

    @NonNull
    private String failureText(@Nullable String reason) {
        return "var".equals(reason) ? getString(R.string.group_search_too_long)
                : "complex".equals(reason) ? getString(R.string.search_city_complex)
                : "located".equals(reason) ? getString(R.string.search_city_located)
                : CallFailureText.of(getResources(), reason, null);
    }

    /** The name a section shows: « Serveur principal », or the name the instance gave itself (its host otherwise). */
    @NonNull
    private String titleOf(@NonNull ChatServer server) {
        return server.address().isEmpty() ? getString(R.string.group_search_main_server)
                : com.project_t48.t8.instances.InstanceIdentityView.title(server.address());
    }

    private void showFound(@NonNull LinearLayout section, @NonNull ChatServer server, boolean several,
                           @NonNull GroupSearchRules.Found answer) {
        if (answer.groups().isEmpty()) return;
        if (several) section.addView(SurveyViews.heading(this, titleOf(server)));
        for (modelGroup group : answer.groups()) {
            section.addView(card(group, server, answer), SurveyViews.wide(this, 8));
        }
    }

    @NonNull
    private View card(@NonNull modelGroup group, @NonNull ChatServer server, @NonNull GroupSearchRules.Found answer) {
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
        // the main server also knows the ties its stream told since the start
        final boolean main = server.address().isEmpty();
        final boolean followed = answer.followed().contains(idGroup) || (main && idGroup != null
                && fonctionUserPreferences.getModelGroupByRequest(idGroup, enumRefActionGroupSuivi.suivi) != null);
        final boolean known = followed || answer.known().contains(idGroup) || (main && idGroup != null
                && fonctionUserPreferences.getModelGroupByRequest(idGroup, null) != null);
        switch (GroupSearchRules.actionOf(group.getTypeGroup(), followed, known)) {
            case OPEN -> {
                card.addView(SurveyViews.text(this, getString(R.string.group_search_followed)));
                final Button open = SurveyViews.quietButton(this, R.string.group_search_open);
                open.setOnClickListener(view -> actions.open(group, server.address()));
                card.addView(open);
            }
            case REQUEST -> {
                final Button request = SurveyViews.button(this, R.string.group_search_request);
                final fonctionDisposeProgressButton waiting = new fonctionDisposeProgressButton(this, request,
                        ContextCompat.getColor(this, R.color.color_Green), 10, 8, true);
                request.setOnClickListener(view -> {
                    final String me = server.idUser();
                    if (me == null) {
                        fonctionSnackBarService.make(this, getString(R.string.group_search_sheet_unavailable),
                                Snackbar.LENGTH_LONG).show();
                        return;
                    }
                    waiting.left();
                    // asked on that server, with the account's id there
                    new fonctionActionGroupSuivi(ChatServers.context(this, server), me, System.currentTimeMillis(),
                            group, enumRefActionGroupSuivi.request, null, waiting, -1, null).send();
                });
                card.addView(request, SurveyViews.wide(this, 8));
            }
            case PENDING -> card.addView(SurveyViews.text(this, getString(R.string.group_search_pending)));
            case SHEET -> {
                // the sheet of the group is the tap on its card, below
            }
        }
        // a private group comes without its description: its sheet would be empty
        if (group.getTypeGroup() != enumTypeGroup.Private) card.setOnClickListener(view -> openSheet(view, group, server));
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

    /**
     * The public sheet of the group, once the two profiles (the visitor's and the creator's, both of the group's
     * server) are known; what it does happens on that server.
     */
    private void openSheet(@NonNull View clicked, @NonNull modelGroup group, @NonNull ChatServer server) {
        final ChatSession session = ChatServers.session(server);
        final String idMe = server.idUser();
        final modelUserWs me = idMe == null ? null : session.users().peek(idMe);
        final modelUserWs creator = session.users().peek(group.getIdUser());
        if (me == null || creator == null) {
            // asked again without waiting (display thread): the next tap may find them
            final List<String> ask = new ArrayList<>();
            if (idMe != null) ask.add(idMe);
            if (group.getIdUser() != null) ask.add(group.getIdUser());
            session.users().request(ask);
            fonctionSnackBarService.make(this, getString(R.string.group_search_sheet_unavailable), Snackbar.LENGTH_LONG).show();
            return;
        }
        new fonctionT8Dialog(ChatServers.context(this, server)).dialogInfoPublic(clicked.getRootView(), me, creator,
                group, null, null);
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
