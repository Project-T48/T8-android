package com.project_t48.t8.alerts;

import android.content.res.ColorStateList;
import android.graphics.drawable.RippleDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.SwitchCompat;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.tabs.TabLayout;
import com.google.gson.Gson;
import com.project_t48.t8.R;
import com.project_t48.t8.T8Context;
import com.project_t48.t8.client.t8Call;
import com.project_t48.t8.client.t8Client;
import com.project_t48.t8.design.ActionButton;
import com.project_t48.t8.design.Ambiance;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.PillTabs;
import com.project_t48.t8.design.StateBanner;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.enumClass.enumSetting;
import com.project_t48.t8.event.EventRules;
import com.project_t48.t8.event.activityEvent;
import com.project_t48.t8.fonction.CallFailureText;
import com.project_t48.t8.fonction.StringSource;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.webSocket.webSocketHiF;
import com.projectt48.T6.enums.enumAlertType;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelGroupEvent;
import com.projectt48.T6.model.modelUserWs;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import com.projectt48.T7.herald.HeraldInbox;
import com.projectt48.T7.herald.HeraldAlert;
import com.projectt48.T7.herald.HeraldCatalogue;

/**
 * The Alerts section (owner, 2026-11-16): one page per kind of alert received, which appears with the first alert of
 * its kind; each page lists its alerts, newest first, says whether the kind still comes (a switch for a weak kind;
 * the global setting « Recevoir les alertes faibles » stays above it; switched back on, the page takes back what HiF
 * kept meanwhile) and can be emptied. Opening a page marks its alerts read; those that were new keep their « Nouveau »
 * while the page stays open. Touching an event alert opens the event.
 *
 * <p>v2 (HiF INTERFACE-V2-PARTIES.md, part 3): the errors of T8 come first, on a page « Erreurs » of their own
 * ({@link AppErrors}; owner, 2026-11-30: « réunir avec alert »); the tabs are pills, each alert a glass card, and the
 * state banner says when there is nothing.
 */
public class AlertsFragment extends Fragment implements HeraldInbox.Listener {

    private static final Gson GSON = new Gson();
    private final HeraldInbox inbox = AppAlertInbox.get();
    /** The pages the tabs show, in their order. */
    private final List<enumAlertType> pages = new ArrayList<>();
    /** The alerts that were not read when their page opened. */
    private final Set<String> newOnOpen = new HashSet<>();
    @Nullable
    private enumAlertType selected;
    private boolean buildingTabs;
    /** The errors of T8, and whether their page is the one shown. */
    private final AppErrors errors = AppErrors.get();
    private final Runnable errorsChanged = () -> {
        if (isAdded()) render();
    };
    private boolean errorsSelected;
    /** Whether the tabs built hold the page of the errors (first). */
    private boolean errorsTab;
    /** The errors that were not seen when their page opened. */
    private final Set<Long> newErrorsOnOpen = new HashSet<>();
    /** The tag of the tab of the errors. */
    private static final String ERRORS = "errors";

    private TabLayout tabs;
    private SwitchCompat receive;
    private TextView receiveNote;
    private StateBanner empty;
    private TextView kept;
    private Button clear;
    private RecyclerView list;
    private adapter adapter;
    private errorsAdapter errorsAdapter;
    private Look look;
    private StringSource texts;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        final View view = inflater.inflate(R.layout.fragment_alerts, container, false);
        texts = StringSource.of(requireContext());
        look = Look.of(requireContext());
        tabs = view.findViewById(R.id.alerts_tabs);
        receive = view.findViewById(R.id.alerts_receive);
        // the switch of T9, as everywhere (part 6)
        com.project_t48.t8.design.T9Switch.dress(receive);
        receiveNote = view.findViewById(R.id.alerts_receive_note);
        empty = view.findViewById(R.id.alerts_empty);
        kept = view.findViewById(R.id.alerts_kept);
        clear = view.findViewById(R.id.alerts_clear);
        list = view.findViewById(R.id.alerts_list);
        list.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new adapter();
        errorsAdapter = new errorsAdapter();
        list.setAdapter(adapter);
        PillTabs.dress(tabs);
        ActionButton.dress(clear, WaveWindow.Kind.DESTRUCTIVE);
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                if (buildingTabs) return;
                if (tab.getTag() instanceof enumAlertType type) {
                    selected = type;
                    errorsSelected = false;
                } else {
                    errorsSelected = true;
                }
                newOnOpen.clear();
                newErrorsOnOpen.clear();
                render();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });
        clear.setOnClickListener(v -> askClear());
        return view;
    }

    @Override
    public void onStart() {
        super.onStart();
        inbox.addListener(this);
        errors.addListener(errorsChanged);
        // the file may hold what the stream filed while the screen was away
        inbox.refresh();
        render();
    }

    @Override
    public void onStop() {
        inbox.removeListener(this);
        errors.removeListener(errorsChanged);
        super.onStop();
    }

    @Override
    public void onHeraldChanged() {
        if (isAdded()) render();
    }

    private void render() {
        final List<enumAlertType> present = inbox.pages();
        final List<AppErrors.Entry> errorList = errors.all();
        final boolean hasErrors = !errorList.isEmpty();
        kept.setText(getResources().getQuantityString(R.plurals.alerts_kept, inbox.keepDays(), inbox.keepDays()));
        final boolean none = present.isEmpty() && !hasErrors;
        if (none) empty.show(StateBanner.Kind.EMPTY, getString(R.string.alerts_empty));
        else empty.hide();
        tabs.setVisibility(none ? View.GONE : View.VISIBLE);
        list.setVisibility(none ? View.GONE : View.VISIBLE);
        clear.setVisibility(none ? View.GONE : View.VISIBLE);
        if (none) {
            buildTabs(List.of(), false);
            selected = null;
            errorsSelected = false;
            receive.setVisibility(View.GONE);
            receiveNote.setVisibility(View.GONE);
            adapter.submitList(List.of());
            return;
        }
        if (errorsSelected && !hasErrors) errorsSelected = false;
        if (!errorsSelected && (selected == null || !present.contains(selected))) {
            // the first page: the errors when there are some
            if (hasErrors || present.isEmpty()) {
                errorsSelected = true;
                selected = present.isEmpty() ? null : present.get(0);
            } else {
                selected = present.get(0);
            }
            newOnOpen.clear();
            newErrorsOnOpen.clear();
        }
        // a new kind of alert (or the first error) gets its page: the tabs are built again, the page shown stays
        if (!present.equals(pages) || hasErrors != errorsTab) buildTabs(present, hasErrors);
        final int offset = errorsTab ? 1 : 0;
        for (int i = 0; i < tabs.getTabCount(); i++) {
            final TabLayout.Tab tab = tabs.getTabAt(i);
            if (tab == null) continue;
            if (errorsTab && i == 0) tab.setText(errorsTabText(errors.unread()));
            else tab.setText(AlertText.tab(texts, pages.get(i - offset), inbox.unread(pages.get(i - offset))));
        }
        if (errorsSelected) {
            renderErrors(errorList);
            return;
        }
        if (list.getAdapter() != adapter) list.setAdapter(adapter);
        clear.setVisibility(View.VISIBLE);
        final enumAlertType type = selected;
        if (type == null) return;
        final List<HeraldAlert> alerts = inbox.alerts(type);
        boolean unread = false;
        for (HeraldAlert alert : alerts) {
            if (!alert.read()) {
                newOnOpen.add(alert.id());
                unread = true;
            }
        }
        adapter.submitList(alerts);
        renderReceive(type);
        // seen now: the inbox calls back with the counts lowered, and nothing is left unread to mark again
        if (unread) inbox.markRead(type.name());
    }

    private void buildTabs(@NonNull List<enumAlertType> present, boolean withErrors) {
        buildingTabs = true;
        try {
            tabs.removeAllTabs();
            pages.clear();
            pages.addAll(present);
            errorsTab = withErrors;
            if (withErrors) {
                tabs.addTab(tabs.newTab().setTag(ERRORS).setText(R.string.alerts_errors_page), errorsSelected);
            }
            for (enumAlertType type : present) {
                final TabLayout.Tab tab = tabs.newTab().setTag(type).setText(AlertText.page(texts, type));
                tabs.addTab(tab, !errorsSelected && type == selected);
            }
        } finally {
            buildingTabs = false;
        }
    }

    /** The name of the page of the errors, with what was not seen. */
    @NonNull
    private String errorsTabText(int unread) {
        final String name = getString(R.string.alerts_errors_page);
        return unread > 0 ? getString(R.string.alerts_page_unread, name, unread) : name;
    }

    /** The page of the errors: newest first, kept until T8 closes, read once shown. */
    private void renderErrors(@NonNull List<AppErrors.Entry> errorList) {
        if (list.getAdapter() != errorsAdapter) list.setAdapter(errorsAdapter);
        boolean unread = false;
        for (AppErrors.Entry entry : errorList) {
            if (!entry.read()) {
                newErrorsOnOpen.add(entry.id());
                unread = true;
            }
        }
        errorsAdapter.submitList(errorList);
        receive.setOnCheckedChangeListener(null);
        receive.setVisibility(View.GONE);
        receiveNote.setVisibility(View.GONE);
        kept.setText(R.string.alerts_errors_kept);
        clear.setVisibility(View.VISIBLE);
        // seen now: the list calls back with nothing left unread
        if (unread) errors.markRead();
    }

    /** The switch of a weak kind; a strong kind always comes and says so. */
    private void renderReceive(@NonNull enumAlertType type) {
        receive.setOnCheckedChangeListener(null);
        if (!HeraldCatalogue.declinable(type)) {
            receive.setVisibility(View.GONE);
            receiveNote.setVisibility(View.VISIBLE);
            receiveNote.setText(R.string.alerts_always);
            return;
        }
        final boolean weak = fonctionUserPreferences.isWeakAlerts();
        receive.setVisibility(View.VISIBLE);
        receive.setEnabled(weak);
        receive.setChecked(HeraldCatalogue.receives(type, weak, fonctionUserPreferences.getDeclinedAlerts()));
        receiveNote.setVisibility(weak ? View.GONE : View.VISIBLE);
        if (!weak) receiveNote.setText(R.string.alerts_receive_weak_off);
        receive.setOnCheckedChangeListener((button, checked) -> {
            fonctionUserPreferences.enregistrement(requireContext(), enumSetting.declinedAlert,
                    new AlertChoice(type.name(), !checked));
            // HiF learns at once which weak kinds this session wants
            webSocketHiF.sendAlertSubscriptions(fonctionUserPreferences.isWeakAlerts());
            // back on: what HiF kept while the page was off comes back (owner, 2026-11-16)
            if (checked) {
                AppAlertInbox.recover(requireContext(), type);
                com.project_t48.t8.instances.InstanceStreams.recover(type);
            }
        });
    }

    private void askClear() {
        if (errorsSelected) {
            final WaveWindow window = WaveWindow.create(requireContext()).title(R.string.alerts_errors_page)
                    .message(R.string.alerts_errors_clear_confirm);
            window.action(R.string.alerts_clear_yes, WaveWindow.Kind.DESTRUCTIVE, dialog -> {
                dialog.dismiss();
                errors.clear();
            });
            window.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
            window.show("alertes : vider les erreurs");
            return;
        }
        final enumAlertType type = selected;
        if (type == null) return;
        final WaveWindow window = WaveWindow.create(requireContext()).title(AlertText.page(texts, type))
                .message(R.string.alerts_clear_confirm);
        window.action(R.string.alerts_clear_yes, WaveWindow.Kind.DESTRUCTIVE, dialog -> {
            dialog.dismiss();
            inbox.clear(type.name());
        });
        window.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
        window.show("alertes : tout effacer");
    }

    /**
     * Opens the event an alert speaks of (owner, 2026-11-16): HiF gives the events of its group (coming ones and those
     * of the last 30 days); one no longer there is said so.
     */
    private void open(@NonNull HeraldAlert alert) {
        final AlertText.EventRef ref = AlertText.event(alert);
        if (ref == null) return;
        // read on the server of the alert, the event screen opened for it (owner, 2026-11-17: one path for every
        // server), with the account's id there
        final com.project_t48.t8.chat.ChatServer server = com.project_t48.t8.chat.ChatServers.of(alert.server());
        server.callAs((client, me) -> client.events().ofGroup(me, ref.idGroup()), new t8Call.onResult<>() {
            @Override
            public void onSuccess(List<modelGroupEvent> events) {
                if (!isAdded()) return;
                for (modelGroupEvent event : events) {
                    if (ref.idEvent().equals(event.getIdEvent())) {
                        startActivity(activityEvent.intent(
                                com.project_t48.t8.chat.ChatServers.context(requireContext(), server),
                                GSON.toJson(event), creatorOf(alert.server(), ref.idGroup())));
                        return;
                    }
                }
                fonctionSnackBarService.make(requireContext(), R.string.alerts_event_gone, Snackbar.LENGTH_LONG).show();
            }

            @Override
            public void onFailure(@Nullable String reason) {
                if (!isAdded()) return;
                final int refusal = EventRules.refusalOf(reason);
                fonctionSnackBarService.make(requireContext(), refusal != 0 ? getString(refusal)
                        : CallFailureText.of(getResources(), reason, null), Snackbar.LENGTH_LONG).show();
            }
        });
    }

    /**
     * The creator of a group this phone knows (who may delete its events too): the main server's kept groups, a
     * favourite's connected ones; {@code null} otherwise.
     */
    @Nullable
    private static String creatorOf(@Nullable String server, @NonNull String idGroup) {
        final List<modelGroup> known = server == null ? fonctionUserPreferences.getGroupByType(enumRefKeyCommon.All)
                : com.project_t48.t8.instances.InstanceStreams.groups(server);
        if (known == null) return null;
        for (modelGroup group : known) {
            if (idGroup.equals(group.getIdGroup())) return group.getIdUser();
        }
        return null;
    }

    /** The name of a member of another instance, as it gave it; asked for so the next reading has it. */
    @NonNull
    private String instanceName(@NonNull String server, @NonNull String idUser) {
        final String known = com.project_t48.t8.instances.AppInstances.name(server, idUser);
        if (known.isEmpty()) {
            com.project_t48.t8.instances.AppInstances.names(server, List.of(idUser), () -> {
                if (isAdded() && list != null && list.getAdapter() != null) list.getAdapter().notifyDataSetChanged();
            });
        }
        return known;
    }

    /** A member's name when the application knows it already; asked for so the next reading has it. */
    @NonNull
    private static String name(@NonNull String idUser) {
        try {
            final modelUserWs user = T8Context.session().users().peek(idUser);
            if (user != null && user.getName() != null && !user.getName().isEmpty()) return user.getName();
            T8Context.session().users().request(List.of(idUser));
        } catch (RuntimeException noSession) {
            // no session open: the generic sentence
        }
        return "";
    }

    // ------------------------------------------------------------------ list

    private static final DiffUtil.ItemCallback<HeraldAlert> SAME = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull HeraldAlert a, @NonNull HeraldAlert b) {
            return a.id().equals(b.id());
        }

        @Override
        public boolean areContentsTheSame(@NonNull HeraldAlert a, @NonNull HeraldAlert b) {
            return a.read() == b.read() && a.at() == b.at() && Objects.equals(a.body(), b.body());
        }
    };

    private final class adapter extends ListAdapter<HeraldAlert, holder> {

        adapter() {
            super(SAME);
        }

        @NonNull
        @Override
        public holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_alert, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull holder holder, int position) {
            final HeraldAlert alert = getItem(position);
            final String server = alert.server();
            // the members of another instance are not in this phone's directory (another id space): no name looked up
            final AlertText.Line line = AlertText.line(texts, alert, System.currentTimeMillis(),
                    server == null ? AlertsFragment::name : idUser -> instanceName(server, idUser));
            // the instance by the name it gave itself (its host otherwise), as everywhere else
            holder.title.setText(server == null ? line.title()
                    : com.project_t48.t8.instances.InstanceIdentityView.title(server) + " · " + line.title());
            holder.detail.setText(line.detail());
            holder.detail.setVisibility(line.detail().isEmpty() ? View.GONE : View.VISIBLE);
            holder.received.setText(AlertText.received(texts, alert));
            holder.fresh.setVisibility(newOnOpen.contains(alert.id()) ? View.VISIBLE : View.GONE);
            dress(holder);
            // an event alert opens its event, on its server; another alert of an instance opens that instance
            final boolean event = AlertText.event(alert) != null;
            final boolean opens = server != null || event;
            holder.itemView.setClickable(opens);
            holder.itemView.setOnClickListener(!opens ? null : event ? v -> open(alert)
                    : v -> startActivity(com.project_t48.t8.instances.activityInstanceContent.intent(requireContext(), server)));
        }
    }

    /** A glass card, « Nouveau » in a micro-card of the ambiance (part 3 of the v2 interface). */
    private void dress(@NonNull holder holder) {
        holder.itemView.setBackground(new RippleDrawable(
                ColorStateList.valueOf(Ambiance.withAlpha(look.ambiance().accent(), 0x40)), look.card(false), null));
        holder.fresh.setBackground(look.action(WaveWindow.Kind.MAIN));
    }

    private static final DiffUtil.ItemCallback<AppErrors.Entry> SAME_ERROR = new DiffUtil.ItemCallback<>() {
        @Override
        public boolean areItemsTheSame(@NonNull AppErrors.Entry a, @NonNull AppErrors.Entry b) {
            return a.id() == b.id();
        }

        @Override
        public boolean areContentsTheSame(@NonNull AppErrors.Entry a, @NonNull AppErrors.Entry b) {
            return a.equals(b);
        }
    };

    /** The errors of T8: what, its text, when it was last told (and how many times). */
    private final class errorsAdapter extends ListAdapter<AppErrors.Entry, holder> {

        errorsAdapter() {
            super(SAME_ERROR);
        }

        @NonNull
        @Override
        public holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_alert, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull holder holder, int position) {
            final AppErrors.Entry entry = getItem(position);
            holder.title.setText(entry.times() > 1
                    ? getString(R.string.alerts_errors_times, entry.title(), entry.times()) : entry.title());
            holder.detail.setText(entry.message());
            holder.detail.setVisibility(entry.message().isEmpty() ? View.GONE : View.VISIBLE);
            holder.received.setText(getString(R.string.alerts_received_at, AlertText.date(entry.at())));
            holder.fresh.setVisibility(newErrorsOnOpen.contains(entry.id()) ? View.VISIBLE : View.GONE);
            holder.itemView.setClickable(false);
            holder.itemView.setOnClickListener(null);
            dress(holder);
        }
    }

    private static final class holder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView detail;
        final TextView received;
        final TextView fresh;

        holder(@NonNull View view) {
            super(view);
            title = view.findViewById(R.id.alert_title);
            detail = view.findViewById(R.id.alert_detail);
            received = view.findViewById(R.id.alert_received);
            fresh = view.findViewById(R.id.alert_new);
        }
    }
}
