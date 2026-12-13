package com.project_t48.t8.groupsearch;

import com.project_t48.t8.client.AppAccount;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputFilter;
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
import com.project_t48.t8.design.ActionButton;
import com.project_t48.t8.design.Backdrop;
import com.project_t48.t8.design.EdgeField;
import com.project_t48.t8.design.GlassViews;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.StateBanner;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.CallFailureText;
import com.project_t48.t8.fonction.fonctionActionGroupSuivi;
import com.project_t48.t8.fonction.fonctionDisposeProgressButton;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.fragment.fragmentGroup;
import com.project_t48.t8.service.serviceGroup;
import com.project_t48.t8.session.ChatSession;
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
    private StateBanner status;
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

        // v2 (HiF INTERFACE-V2-PARTIES.md, part 4): a layout of its own on the page of the web, its bubbles still
        Backdrop.install(this,this.getWindow().getDecorView(), true);
        setContentView(R.layout.activity_group_search);
        final Look look = Look.of(this);
        findViewById(R.id.group_search_title).setBackground(look.micro(true));
        findViewById(R.id.group_search_card).setBackground(look.card(false));

        query = findViewById(R.id.group_search_query);
        EdgeField.dress(query);
        query.setFilters(new InputFilter[]{new InputFilter.LengthFilter(GroupSearchRules.MAX_QUERY)});
        query.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId != EditorInfo.IME_ACTION_SEARCH) return false;
            search();
            return true;
        });

        final Button go = findViewById(R.id.group_search_go);
        ActionButton.dress(go, WaveWindow.Kind.MAIN);
        go.setOnClickListener(view -> search());
        // the city criterion (HiF CARTE.md §3.2): the right « contenus complexes », the map offered by the HiF
        if (com.projectt48.T7.map.CityRules.allowed(AppAccount.state().rights())
                && com.project_t48.t8.fonction.InstanceContents.mapOffered(this)) {
            final Button byCity = findViewById(R.id.group_search_city);
            ActionButton.dress(byCity, WaveWindow.Kind.NEUTRAL);
            byCity.setVisibility(View.VISIBLE);
            byCity.setOnClickListener(view -> chooseCity());
            cityChosen = findViewById(R.id.group_search_city_chosen);
            cityChosen.setBackground(look.chip());
        }

        // the people of the main server have their own search (HiF SUIVIS-ESPACES.md)
        final Button people = GlassViews.action(this, R.string.people_search_open, WaveWindow.Kind.NEUTRAL);
        people.setOnClickListener(view -> startActivity(com.project_t48.t8.people.activityPeople.intent(this)));
        ((LinearLayout) findViewById(R.id.group_search_card)).addView(people, GlassViews.wide(this, R.dimen.v2_space_s));

        progress = findViewById(R.id.group_search_progress);
        progress.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(look.ambiance().accent()));
        status = findViewById(R.id.group_search_status);
        results = findViewById(R.id.group_search_results);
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
        final WaveWindow sheet = WaveWindow.sheet(this)
                .title(R.string.search_city);
        sheet.action(R.string.search_city_mine, WaveWindow.Kind.NEUTRAL, shown -> {
            shown.dismiss();
            setCity(com.projectt48.T7.api.groups.CITY_MINE, null, getString(R.string.search_city_mine));
            search();
        });
        for (com.projectt48.T6.model.modelCity known : cities) {
            sheet.action(getString(R.string.search_city_groups, com.projectt48.T7.map.CityRules.label(known), known.getGroups()),
                    WaveWindow.Kind.NEUTRAL, shown -> {
                        shown.dismiss();
                        setCity(known.getCity(), known.getCountry(), com.projectt48.T7.map.CityRules.label(known));
                        search();
                    });
        }
        sheet.action(R.string.search_city_clear, WaveWindow.Kind.NEUTRAL, shown -> {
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
        status.hide();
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
            final LinearLayout section = new LinearLayout(this);
            section.setOrientation(LinearLayout.VERTICAL);
            results.addView(section, GlassViews.wide(this, R.dimen.v2_space_s));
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
                            // the search by city of a server whose map switched off since the start
                            if (com.project_t48.t8.fonction.InstanceContents.REASON_DISABLED.equals(reason)) {
                                com.project_t48.t8.fonction.InstanceContents.mapRefused(activityGroupSearch.this,
                                        server.address(), "searchGroups (ville)");
                            }
                            if (isFinishing() || isDestroyed()) return;
                            final String why = failureText(reason);
                            if (several) {
                                final TextView failed = GlassViews.text(activityGroupSearch.this,
                                        R.style.TextAppearance_T8_V2_Small,
                                        getString(R.string.group_search_server_failed, titleOf(server), why));
                                failed.setTextColor(Look.of(activityGroupSearch.this).color(R.color.v2_error));
                                section.addView(failed);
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
                            // the state banner of part 1: a failure, or nothing found
                            if (alone[0] != null) status.show(StateBanner.Kind.ERROR, alone[0]);
                            else status.show(StateBanner.Kind.EMPTY, getString(R.string.group_search_empty));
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
                : com.project_t48.t8.fonction.InstanceContents.REASON_DISABLED.equals(reason) ? getString(R.string.map_disabled)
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
        if (several) section.addView(GlassViews.heading(this, titleOf(server)), GlassViews.fitted(this, R.dimen.v2_space_m));
        for (modelGroup group : answer.groups()) {
            section.addView(card(group, server, answer), GlassViews.wide(this, R.dimen.v2_space_s));
        }
    }

    /**
     * One group found, in a glass card (part 4): its name, its type and numbers, its description, its tags as chips,
     * then what the account may do with it; a touch on a group that is not private opens its sheet.
     */
    @NonNull
    private View card(@NonNull modelGroup group, @NonNull ChatServer server, @NonNull GroupSearchRules.Found answer) {
        final boolean sheet = group.getTypeGroup() != enumTypeGroup.Private;
        final LinearLayout card = GlassViews.card(this, sheet);

        card.addView(GlassViews.text(this, R.style.TextAppearance_T8_V2_Action,
                group.getName() == null ? "" : group.getName()));
        card.addView(GlassViews.text(this, R.style.TextAppearance_T8_V2_Small, describe(group)),
                GlassViews.wide(this, R.dimen.v2_space_xs));
        if (!TextUtils.isEmpty(group.getDescriptif())) {
            final TextView description = GlassViews.text(this, R.style.TextAppearance_T8_V2_Body, group.getDescriptif());
            description.setMaxLines(3);
            description.setEllipsize(TextUtils.TruncateAt.END);
            card.addView(description, GlassViews.wide(this, R.dimen.v2_space_xs));
        }
        final View tags = GlassViews.chips(this, GroupSearchRules.tagWords(group.getTags()));
        if (tags != null) card.addView(tags, GlassViews.wide(this, R.dimen.v2_space_s));

        final String idGroup = group.getIdGroup();
        // the main server also knows the ties its stream told since the start
        final boolean main = server.address().isEmpty();
        final boolean followed = answer.followed().contains(idGroup) || (main && idGroup != null
                && fonctionUserPreferences.getModelGroupByRequest(idGroup, enumRefActionGroupSuivi.suivi) != null);
        final boolean known = followed || answer.known().contains(idGroup) || (main && idGroup != null
                && fonctionUserPreferences.getModelGroupByRequest(idGroup, null) != null);
        switch (GroupSearchRules.actionOf(group.getTypeGroup(), followed, known)) {
            case OPEN -> {
                card.addView(GlassViews.text(this, R.style.TextAppearance_T8_V2_Small,
                        getString(R.string.group_search_followed)), GlassViews.wide(this, R.dimen.v2_space_s));
                final Button open = GlassViews.action(this, R.string.group_search_open, WaveWindow.Kind.MAIN);
                open.setOnClickListener(view -> actions.open(group, server.address()));
                card.addView(open, GlassViews.wide(this, R.dimen.v2_space_s));
            }
            case REQUEST -> {
                final Button request = GlassViews.action(this, R.string.group_search_request, WaveWindow.Kind.MAIN);
                final fonctionDisposeProgressButton waiting = new fonctionDisposeProgressButton(this, request,
                        ContextCompat.getColor(this, R.color.v2_text), 10, 8, true);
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
                card.addView(request, GlassViews.wide(this, R.dimen.v2_space_s));
            }
            case PENDING -> card.addView(GlassViews.text(this, R.style.TextAppearance_T8_V2_Small,
                    getString(R.string.group_search_pending)), GlassViews.wide(this, R.dimen.v2_space_s));
            case SHEET -> {
                // the sheet of the group is the tap on its card, below
            }
        }
        // a private group comes without its description: its sheet would be empty
        if (sheet) card.setOnClickListener(view -> openSheet(view, group, server));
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
        final String created = com.projectt48.T7.map.CityRules.label(group.getCity());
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
