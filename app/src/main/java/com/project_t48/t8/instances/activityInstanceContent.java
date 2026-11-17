package com.project_t48.t8.instances;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.chat.DraftStore;
import com.project_t48.t8.fonction.StringSource;
import com.project_t48.t8.fonction.fonctionIdUtil;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.identity.AppMigration;
import com.project_t48.t8.identity.KnownInstance;
import com.project_t48.t8.survey.SurveyViews;
import com.projectt48.T6.enums.enumLength;
import com.projectt48.T6.enums.enumTypeGroup;
import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T7.records.followedGroups;
import com.projectt48.T7.records.result;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * « Autres instances » (HiF APRES-TESTS.md §20, owner, 2026-11-17): one view, a select in its header per instance. The
 * main server comes first (choosing it goes back to the main screen), then the favourites, then the other instances
 * visited. For the instance chosen: the groups the account follows there and the most followed public ones, then the
 * messages of a group, and a text to send. Read by HTTP every {@link #POLL_MS} while on screen; a favourite with its
 * stream is read again as soon as it says something changed. Built in code, as the other screens between servers: the
 * screens change with the new design, the calls do not.
 */
public class activityInstanceContent extends activityBase implements InstanceStreams.Listener {

    private static final String EXTRA_SERVER = "server";
    /** How often the instance chosen is read again while on screen (HTTP only). */
    static final long POLL_MS = 20_000;
    /** The same for a favourite whose stream is open: the stream says when to read sooner. */
    static final long POLL_LIVE_MS = 120_000;
    private static final int PUBLIC_GROUPS = 20;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable poll = this::pollNow;
    /** The texts started, by (address, group): never mixed between two instances. */
    private final DraftStore drafts = new DraftStore();

    private Spinner select;
    private TextView status;
    private LinearLayout body;
    private List<InstanceChoices.Choice> choices = new ArrayList<>();
    private boolean ready = false;
    private boolean resumed = false;
    /** The instance shown; {@code null} before one is chosen. */
    private @Nullable String server;
    /** The group open, or {@code null} for the list of groups. */
    private @Nullable modelGroup group;
    private @Nullable EditText composer;
    /** The messages of the group open, refreshed alone: the text being written stays as it is. */
    private @Nullable LinearLayout messageList;
    /** The ids of the messages shown, so that one pushed live is not shown twice. */
    private final Set<String> shownMessages = new HashSet<>();
    /** The account's id on the instance shown, to tell its own messages. */
    private @Nullable String myIdThere;

    /** The view, on {@code server} ({@code null}: the first instance of the list). */
    @NonNull
    public static Intent intent(@NonNull Context context, @Nullable String server) {
        final Intent intent = new Intent(context, activityInstanceContent.class);
        if (server != null) intent.putExtra(EXTRA_SERVER, server);
        return intent;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        final LinearLayout page = SurveyViews.page(this);
        page.addView(SurveyViews.title(this, getString(R.string.instance_view_title)));
        select = new Spinner(this);
        page.addView(select, SurveyViews.wide(this, 8));
        status = SurveyViews.text(this, "");
        status.setVisibility(View.GONE);
        page.addView(status, SurveyViews.wide(this, 8));
        body = SurveyViews.column(this);
        page.addView(body, SurveyViews.wide(this, 8));

        final String asked = getIntent().getStringExtra(EXTRA_SERVER);
        AppMigration.instances(known -> showChoices(known, asked));
    }

    /** Fills the select, then shows the instance asked (or the first one). */
    private void showChoices(@NonNull List<KnownInstance> known, @Nullable String asked) {
        if (gone()) return;
        AppInstances.worker().execute(() -> {
            final List<String> live = AppInstances.live();
            handler.post(() -> {
                if (gone()) return;
                choices = InstanceChoices.of(fonctionUserPreferences.getBaseUrl(), known, live);
                final List<String> labels = new ArrayList<>();
                for (InstanceChoices.Choice choice : choices) {
                    labels.add(choice.main() ? getString(R.string.instance_view_main, choice.label())
                            : choice.favourite() ? getString(R.string.instance_view_favourite, choice.label()) : choice.label());
                }
                final ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, labels);
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                select.setAdapter(adapter);
                if (choices.size() <= 1) {
                    show(getString(R.string.instance_view_none));
                    return;
                }
                int index = InstanceChoices.indexOf(choices, asked);
                if (index == 0) index = 1;
                select.setSelection(index, false);
                select.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                        if (ready) choose(position);
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                });
                ready = true;
                choose(index);
            });
        });
    }

    /** The line {@code position} of the select was chosen. */
    private void choose(int position) {
        if (position < 0 || position >= choices.size()) return;
        final InstanceChoices.Choice choice = choices.get(position);
        if (choice.main()) {
            // the main server is the main screen
            finish();
            return;
        }
        keepDraft();
        server = choice.server();
        group = null;
        composer = null;
        messageList = null;
        loadGroups();
    }

    // ------------------------------------------------------------------ the groups

    private void loadGroups() {
        final String shown = server;
        if (shown == null) return;
        show(getString(R.string.instance_view_loading));
        AppInstances.call(shown, (client, idUser) -> {
            final result<followedGroups> followed = client.groups().followedBy(idUser);
            if (!followed.successful()) return result.failure(followed.reason());
            final result<List<modelGroup>> popular = client.groups().mostFollowed(PUBLIC_GROUPS);
            // the public groups are a bonus: the followed ones still show when they cannot be read
            final List<modelGroup> publicGroups = popular.successful() && popular.value() != null ? popular.value() : List.of();
            return result.success(new Groups(followed.value() == null ? List.of() : followed.value().groups(), publicGroups));
        }, answer -> {
            if (gone() || !same(shown) || group != null) return;
            if (!answer.successful() || answer.value() == null) {
                show(InstanceText.problem(StringSource.of(getResources()), answer.reason()));
                schedulePoll();
                return;
            }
            hideStatus();
            showGroups(answer.value());
            schedulePoll();
        });
    }

    /** What an instance shows of its groups. */
    private record Groups(@NonNull List<modelGroup> followed, @NonNull List<modelGroup> popular) {
    }

    private void showGroups(@NonNull Groups groups) {
        body.removeAllViews();
        body.addView(SurveyViews.heading(this, getString(R.string.instance_view_followed)));
        final Set<String> followed = new HashSet<>();
        if (groups.followed().isEmpty()) body.addView(SurveyViews.text(this, getString(R.string.instance_view_followed_none)));
        for (modelGroup followedGroup : groups.followed()) {
            if (followedGroup == null || followedGroup.getIdGroup() == null) continue;
            followed.add(followedGroup.getIdGroup());
            body.addView(groupRow(followedGroup, false));
        }
        body.addView(SurveyViews.heading(this, getString(R.string.instance_view_public)), SurveyViews.wide(this, 12));
        int shownPublic = 0;
        for (modelGroup publicGroup : groups.popular()) {
            if (publicGroup == null || publicGroup.getIdGroup() == null || followed.contains(publicGroup.getIdGroup())) continue;
            body.addView(groupRow(publicGroup, true));
            shownPublic++;
        }
        if (shownPublic == 0) body.addView(SurveyViews.text(this, getString(R.string.instance_view_public_none)));
    }

    @NonNull
    private View groupRow(@NonNull modelGroup row, boolean offerJoin) {
        final LinearLayout line = new LinearLayout(this);
        line.setOrientation(LinearLayout.HORIZONTAL);
        final Button open = SurveyViews.quietButton(this, R.string.instance_view_open_group);
        open.setText(name(row));
        open.setOnClickListener(view -> openGroup(row));
        line.addView(open, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        if (offerJoin) {
            final Button join = SurveyViews.quietButton(this, row.getTypeGroup() == enumTypeGroup.Public
                    ? R.string.instance_view_join : R.string.instance_view_ask);
            join.setOnClickListener(view -> join(row, join));
            line.addView(join);
        }
        return line;
    }

    private void join(@NonNull modelGroup row, @NonNull Button button) {
        final String shown = server;
        if (shown == null) return;
        button.setEnabled(false);
        AppInstances.call(shown, (client, idUser) -> client.groups().join(row.getIdGroup(), idUser, idUser,
                System.currentTimeMillis()), answer -> {
            if (gone() || !same(shown)) return;
            if (!answer.successful()) {
                button.setEnabled(true);
                show(InstanceText.problem(StringSource.of(getResources()), answer.reason()));
                return;
            }
            show(getString(row.getTypeGroup() == enumTypeGroup.Public ? R.string.instance_view_joined : R.string.instance_view_asked));
            // a favourite's stream connects the new group: its messages arrive live
            InstanceStreams.registerGroups(shown);
            loadGroups();
        });
    }

    // ------------------------------------------------------------------ the messages of a group

    private void openGroup(@NonNull modelGroup chosen) {
        keepDraft();
        group = chosen;
        body.removeAllViews();
        final Button back = SurveyViews.quietButton(this, R.string.instance_view_back);
        back.setOnClickListener(view -> {
            keepDraft();
            group = null;
            composer = null;
            messageList = null;
            loadGroups();
        });
        body.addView(back);
        body.addView(SurveyViews.heading(this, name(chosen)));
        final LinearLayout list = SurveyViews.column(this);
        messageList = list;
        body.addView(list);
        final EditText field = new EditText(this);
        field.setHint(R.string.instance_view_write);
        field.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        field.setText(drafts.draftOf(key(chosen)));
        composer = field;
        body.addView(field, SurveyViews.wide(this, 16));
        final Button send = SurveyViews.button(this, R.string.instance_view_send);
        send.setOnClickListener(view -> send(chosen, field, send));
        body.addView(send, SurveyViews.wide(this, 8));
        show(getString(R.string.instance_view_loading));
        loadMessages();
    }

    private void loadMessages() {
        final String shown = server;
        final modelGroup open = group;
        if (shown == null || open == null) return;
        AppInstances.call(shown, (client, idUser) -> {
            final result<List<modelMessageGroup>> read = client.messages().ofGroup(open.getIdGroup());
            return read.successful() ? result.success(new Messages(idUser, read.value() == null ? List.of() : read.value()))
                    : result.<Messages>failure(read.reason());
        }, answer -> {
            if (gone() || !same(shown) || group != open) return;
            if (!answer.successful() || answer.value() == null) {
                show(InstanceText.problem(StringSource.of(getResources()), answer.reason()));
                schedulePoll();
                return;
            }
            hideStatus();
            showMessages(answer.value());
            schedulePoll();
        });
    }

    /** The messages of a group, and the account's id there (to tell its own). */
    private record Messages(@NonNull String idUser, @NonNull List<modelMessageGroup> list) {
    }

    private void showMessages(@NonNull Messages messages) {
        final LinearLayout list = messageList;
        if (list == null) return;
        list.removeAllViews();
        shownMessages.clear();
        myIdThere = messages.idUser();
        final List<modelMessageGroup> sorted = new ArrayList<>(messages.list());
        sorted.sort((a, b) -> Long.compare(a.getDate(), b.getDate()));
        if (sorted.isEmpty()) list.addView(SurveyViews.text(this, getString(R.string.instance_view_no_message)));
        for (modelMessageGroup message : sorted) {
            if (message == null || message.isObsolete()) continue;
            addMessage(list, message);
        }
    }

    /** One message under the others; the account's own are said so. */
    private void addMessage(@NonNull LinearLayout list, @NonNull modelMessageGroup message) {
        if (message.getIdMessage() != null) shownMessages.add(message.getIdMessage());
        final boolean mine = myIdThere != null && myIdThere.equals(message.getIdUser());
        final String text = message.getMessage() == null || message.getMessage().isEmpty()
                ? getString(R.string.instance_view_media_only) : message.getMessage();
        list.addView(SurveyViews.text(this, getString(mine ? R.string.instance_view_message_mine
                : R.string.instance_view_message, SurveyViews.date(message.getDate()), text)), SurveyViews.wide(this, 6));
    }

    /** Sends the text to that instance only; kept as a draft until it took it. */
    private void send(@NonNull modelGroup open, @NonNull EditText field, @NonNull Button button) {
        final String shown = server;
        final String text = field.getText().toString().trim();
        if (shown == null || text.isEmpty()) return;
        drafts.keep(key(open), text);
        button.setEnabled(false);
        final String idMessage = fonctionIdUtil.generate(enumLength.idMedium);
        final long date = System.currentTimeMillis();
        AppInstances.call(shown, (client, idUser) -> {
            // recorded by that server first, then relayed at once to its members connected, as on the main server
            final result<String> recorded = client.messages().send(open.getIdGroup(), idUser, idMessage, text, false, date);
            if (recorded.successful()) InstanceStreams.relay(shown, open.getIdGroup(), idUser, idMessage, text, date);
            return recorded;
        }, answer -> {
            if (gone()) return;
            button.setEnabled(true);
            if (!answer.successful()) {
                show(InstanceText.problem(StringSource.of(getResources()), answer.reason()));
                return;
            }
            drafts.discard(key(open));
            if (same(shown) && group == open) {
                field.setText("");
                loadMessages();
            }
        });
    }

    // ------------------------------------------------------------------ reading again

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        InstanceStreams.listen(this);
        if (ready) pollNow();
    }

    @Override
    protected void onPause() {
        super.onPause();
        resumed = false;
        InstanceStreams.unlisten(this);
        handler.removeCallbacks(poll);
        keepDraft();
    }

    @Override
    public void changed(@NonNull String changed) {
        if (server != null && InstanceKey.server(server).equals(InstanceKey.server(changed))) pollNow();
    }

    /** A message pushed by a favourite's stream: a new one in the group open shows at once, anything else is read again. */
    @Override
    public void message(@NonNull String from, @NonNull enumWs flag, @NonNull modelMessageGroup message) {
        if (server == null || !InstanceKey.server(server).equals(InstanceKey.server(from))) return;
        final modelGroup open = group;
        final LinearLayout list = messageList;
        if (open == null || list == null || !java.util.Objects.equals(open.getIdGroup(), message.getIdGroup())) {
            // a group not open: the list of groups is not changed by a message
            return;
        }
        if (flag == enumWs.notificationMessageWs && message.getIdMessage() != null) {
            if (shownMessages.contains(message.getIdMessage())) return;
            if (shownMessages.isEmpty()) list.removeAllViews();
            addMessage(list, message);
            return;
        }
        // an edit, a vote, a deletion: the messages are read again
        pollNow();
    }

    private void schedulePoll() {
        handler.removeCallbacks(poll);
        if (!resumed || server == null) return;
        handler.postDelayed(poll, InstanceStreams.live(server) ? POLL_LIVE_MS : POLL_MS);
    }

    private void pollNow() {
        handler.removeCallbacks(poll);
        if (gone() || server == null) return;
        if (group == null) loadGroups();
        else loadMessages();
    }

    // ------------------------------------------------------------------ helpers

    private void keepDraft() {
        final EditText field = composer;
        final modelGroup open = group;
        if (field != null && open != null) drafts.keep(key(open), field.getText());
    }

    @NonNull
    private String key(@NonNull modelGroup open) {
        return InstanceKey.of(server, open.getIdGroup());
    }

    @NonNull
    private String name(@NonNull modelGroup row) {
        return row.getName() == null || row.getName().isEmpty() ? row.getIdGroup() : row.getName();
    }

    private boolean same(@NonNull String shown) {
        return server != null && InstanceKey.server(server).equals(InstanceKey.server(shown));
    }

    private boolean gone() {
        return isFinishing() || isDestroyed();
    }

    private void show(@NonNull String text) {
        status.setText(text);
        status.setVisibility(View.VISIBLE);
    }

    private void hideStatus() {
        status.setVisibility(View.GONE);
    }
}
