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
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.R;
import com.project_t48.t8.activity.activityBase;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.StringSource;
import com.project_t48.t8.fonction.fonctionIdUtil;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.identity.AppMigration;
import com.projectt48.T7.identity.NarthexVisit;
import com.project_t48.t8.survey.SurveyViews;
import com.projectt48.T6.enums.enumLength;
import com.projectt48.T6.enums.enumTypeGroup;
import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T7.records.followedGroups;
import com.projectt48.T7.records.result;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import com.projectt48.T7.chat.TempleKey;
import com.project_t48.t8.chat.ChatState;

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
    private static final String EXTRA_GROUP = "group";
    /** How often the instance chosen is read again while on screen (HTTP only). */
    static final long POLL_MS = 20_000;
    /** The same for a favourite whose stream is open: the stream says when to read sooner. */
    static final long POLL_LIVE_MS = 120_000;
    private static final int PUBLIC_GROUPS = 20;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable poll = this::pollNow;
    /** The texts started, by (address, group): never mixed between two instances. */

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
    /** The messages shown, to draw them again once names arrive. */
    private final List<modelMessageGroup> lastMessages = new ArrayList<>();
    /** The group a notification asked to open, once the groups are read. */
    private @Nullable String pendingGroup;
    /** Where the images of the instance shown are read, by path (asked once, again after a failure). */
    private final Map<String, InstanceMedia.Located> located = new HashMap<>();
    /** The images waiting for their address, by path. */
    private final Map<String, List<ImageView>> waitingImages = new HashMap<>();
    /** An address is being asked. */
    private boolean locating = false;
    /** « N messages en attente d'envoi » above the field: the texts the instance's send queue still holds. */
    private @Nullable TextView pendingStrip;
    /** The send queue followed: the one of the instance shown (HiF DISCUSSION.md phase 2). */
    private @Nullable com.projectt48.T7.chat.Limbo outbox;
    private final com.projectt48.T7.chat.Limbo.Listener outboxListener = new com.projectt48.T7.chat.Limbo.Listener() {
        @Override
        public void onLimboChanged() {
            showPending();
            // a text recorded since: read again, it shows among the others
            if (group != null && !locatingMessages) loadMessages();
        }

        @Override
        public void onRefused(@NonNull String idGroup, @Nullable String reason) {
            if (gone()) return;
            show(InstanceText.problem(StringSource.of(getResources()), reason));
        }
    };
    /** The messages are being read: a change of the queue does not ask again. */
    private boolean locatingMessages = false;
    /** The photo or video chosen for the group open (DISCUSSION.md phase 4). */
    private androidx.activity.result.ActivityResultLauncher<androidx.activity.result.PickVisualMediaRequest> picker;
    /** A file is being sent: one at a time. */
    private boolean uploading = false;

    /** The view, on {@code server} ({@code null}: the first instance of the list). */
    @NonNull
    public static Intent intent(@NonNull Context context, @Nullable String server) {
        return intent(context, server, null);
    }

    /** The view, on {@code server}, the group {@code idGroup} open (a message notification). */
    @NonNull
    public static Intent intent(@NonNull Context context, @Nullable String server, @Nullable String idGroup) {
        final Intent intent = new Intent(context, activityInstanceContent.class);
        if (server != null) intent.putExtra(EXTRA_SERVER, server);
        if (idGroup != null) intent.putExtra(EXTRA_GROUP, idGroup);
        return intent;
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        picker = registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia(),
                this::upload);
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
        pendingGroup = getIntent().getStringExtra(EXTRA_GROUP);
        AppMigration.instances(known -> showChoices(known, asked));
    }

    /** Fills the select, then shows the instance asked (or the first one). */
    private void showChoices(@NonNull List<NarthexVisit> known, @Nullable String asked) {
        if (gone()) return;
        AppInstances.worker().execute(() -> {
            final List<String> live = AppInstances.live();
            handler.post(() -> {
                if (gone()) return;
                final List<InstanceChoices.Choice> all = InstanceChoices.of(com.project_t48.t8.client.MainOrigin.address(),
                        known, live);
                // a favourite with its stream lives in its pane of the bubble (owner, 2026-11-17: « Oui, HTTP seul »):
                // asked here (a notification of its messages), the bubble opens on it instead
                if (InstanceChoices.isFavourite(all, asked) && openInBubble(asked)) return;
                choices = InstanceChoices.httpOnly(all);
                final List<String> labels = new ArrayList<>();
                for (InstanceChoices.Choice choice : choices) {
                    // the name an instance gave itself (HiF beta-61), its host otherwise
                    final String title = InstanceIdentityView.title(choice.main()
                            ? com.project_t48.t8.client.MainOrigin.address() : choice.server());
                    labels.add(choice.main() ? getString(R.string.instance_view_main, title)
                            : choice.favourite() ? getString(R.string.instance_view_favourite, title) : title);
                }
                final ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, labels);
                adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
                select.setAdapter(adapter);
                if (choices.size() <= 1) {
                    show(getString(all.size() > choices.size() ? R.string.instance_view_only_favourites
                            : R.string.instance_view_none));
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

    /**
     * Opens the bubble on the pane of the favourite {@code server}, the group asked shown there; this view closes.
     * {@code false} when the bubble cannot be asked (the view then shows what it can).
     */
    private boolean openInBubble(@NonNull String server) {
        try {
            startService(new Intent(this, com.project_t48.t8.service.serviceGroup.class)
                    .putExtra(com.project_t48.t8.service.serviceGroup.EXTRA_SERVER, server)
                    .putExtra(com.project_t48.t8.fragment.fragmentGroup.EXTRA_ID_GROUP, pendingGroup));
        } catch (RuntimeException e) {
            android.util.Log.w("activityInstanceContent", "bubble not opened: " + e);
            return false;
        }
        finish();
        return true;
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
        // the addresses of the images are those of the instance left
        located.clear();
        waitingImages.clear();
        pendingStrip = null;
        followOutbox();
        InstanceStreams.showing(null, null);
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
            openPendingGroup(answer.value());
        });
    }

    /** The group a notification asked for, if the groups of the instance hold it. */
    private void openPendingGroup(@NonNull Groups groups) {
        final String wanted = pendingGroup;
        pendingGroup = null;
        if (wanted == null) return;
        for (modelGroup candidate : groups.followed()) {
            if (candidate != null && wanted.equals(candidate.getIdGroup())) {
                openGroup(candidate);
                return;
            }
        }
        for (modelGroup candidate : groups.popular()) {
            if (candidate != null && wanted.equals(candidate.getIdGroup())) {
                openGroup(candidate);
                return;
            }
        }
    }

    /** What an instance shows of its groups. */
    private record Groups(@NonNull List<modelGroup> followed, @NonNull List<modelGroup> popular) {
    }

    private void showGroups(@NonNull Groups groups) {
        body.removeAllViews();
        // who this instance is: its logo, its name, its description (HiF beta-61)
        if (server != null) body.addView(InstanceIdentityView.of(this, server, InstanceIdentityView.title(server)));
        body.addView(SurveyViews.heading(this, getString(R.string.instance_view_followed)), SurveyViews.wide(this, 12));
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
        InstanceStreams.showing(server, chosen.getIdGroup());
        body.removeAllViews();
        final Button back = SurveyViews.quietButton(this, R.string.instance_view_back);
        back.setOnClickListener(view -> {
            keepDraft();
            group = null;
            composer = null;
            messageList = null;
            InstanceStreams.showing(null, null);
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
        field.setText(ChatState.drafts().draftOf(key(chosen)));
        composer = field;
        final TextView pending = SurveyViews.text(this, "");
        pending.setVisibility(View.GONE);
        pending.setOnClickListener(view -> askAboutPending());
        pendingStrip = pending;
        body.addView(pending, SurveyViews.wide(this, 12));
        body.addView(field, SurveyViews.wide(this, 4));
        final Button send = SurveyViews.button(this, R.string.instance_view_send);
        send.setOnClickListener(view -> send(chosen, field, send));
        body.addView(send, SurveyViews.wide(this, 8));
        // a photo or a video, sent to that instance with the account's session there
        final Button attach = SurveyViews.button(this, R.string.instance_view_attach);
        attach.setOnClickListener(view -> picker.launch(new androidx.activity.result.PickVisualMediaRequest.Builder()
                .setMediaType(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageAndVideo.INSTANCE)
                .build()));
        body.addView(attach, SurveyViews.wide(this, 4));
        show(getString(R.string.instance_view_loading));
        followOutbox();
        showPending();
        loadMessages();
    }

    private void loadMessages() {
        final String shown = server;
        final modelGroup open = group;
        if (shown == null || open == null) return;
        locatingMessages = true;
        AppInstances.call(shown, (client, idUser) -> {
            final result<List<modelMessageGroup>> read = client.messages().ofGroup(open.getIdGroup());
            if (!read.successful()) return result.<Messages>failure(read.reason());
            final List<modelMessageGroup> messages = read.value() == null ? List.of() : read.value();
            // the names of the authors, as that instance gives them
            final List<String> authors = new ArrayList<>();
            for (modelMessageGroup message : messages) if (message != null) authors.add(message.getIdUser());
            AppInstances.learnNames(shown, client, authors);
            return result.success(new Messages(idUser, messages));
        }, answer -> {
            locatingMessages = false;
            if (gone() || !same(shown) || group != open) return;
            if (!answer.successful() || answer.value() == null) {
                show(InstanceText.problem(StringSource.of(getResources()), answer.reason()));
                schedulePoll();
                return;
            }
            hideStatus();
            showMessages(answer.value());
            showPending();
            // the session there is open: the texts kept since a cut or a restart leave now
            InstanceOutboxes.of(shown).flushAll();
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
        lastMessages.clear();
        lastMessages.addAll(messages.list());
        final List<modelMessageGroup> sorted = new ArrayList<>(messages.list());
        sorted.sort((a, b) -> Long.compare(a.getDate(), b.getDate()));
        if (sorted.isEmpty()) list.addView(SurveyViews.text(this, getString(R.string.instance_view_no_message)));
        for (modelMessageGroup message : sorted) {
            if (message == null || message.isObsolete()) continue;
            addMessage(list, message);
        }
    }

    /** One message under the others: its author's name there, or « vous » for the account's own. */
    private void addMessage(@NonNull LinearLayout list, @NonNull modelMessageGroup message) {
        if (message.getIdMessage() != null) shownMessages.add(message.getIdMessage());
        final boolean mine = myIdThere != null && myIdThere.equals(message.getIdUser());
        final InstanceMedia.Split media = InstanceMedia.of(message);
        final boolean noText = message.getMessage() == null || message.getMessage().isEmpty();
        final String text = !noText ? message.getMessage()
                : media.isEmpty() ? getString(R.string.instance_view_media_only) : "";
        final String date = SurveyViews.date(message.getDate());
        final String author = server == null ? "" : AppInstances.name(server, message.getIdUser());
        final String line = mine ? getString(R.string.instance_view_message_mine, date, text)
                : author.isEmpty() ? getString(R.string.instance_view_message, date, text)
                : getString(R.string.instance_view_message_named, date, author, text);
        final String points = message.getPoints() > 0
                ? "  ▲ " + com.project_t48.t8.fonction.PointsText.number(getResources(), message.getPoints()) : "";
        final TextView row = SurveyViews.text(this, line.trim() + points);
        // vote or report a message of another member, on that instance and by its own rules (DISCUSSION.md phase 4)
        if (!mine && message.getIdMessage() != null) row.setOnClickListener(view -> askAction(message));
        list.addView(row, SurveyViews.wide(this, 6));
        // its images, read on that instance with the account's session there (HiF APRES-TESTS.md §22)
        for (String path : media.images()) {
            final ImageView image = new ImageView(this);
            image.setScaleType(ImageView.ScaleType.FIT_START);
            image.setAdjustViewBounds(true);
            image.setMaxHeight(SurveyViews.dp(this, IMAGE_MAX_DP));
            image.setContentDescription(getString(R.string.instance_view_image));
            final LinearLayout.LayoutParams params = SurveyViews.wide(this, 4);
            params.height = LinearLayout.LayoutParams.WRAP_CONTENT;
            list.addView(image, params);
            showImage(image, path);
        }
        // what the view does not play yet: named
        for (com.project_t48.t8.model.modelMediaContentRead other : media.others()) {
            final TextView named = SurveyViews.text(this, otherMedia(other));
            if (other.getType() != com.project_t48.t8.model.modelMediaContentRead.TYPE_LOCATION) {
                named.setOnClickListener(view -> play(other));
            }
            list.addView(named, SurveyViews.wide(this, 2));
        }
    }

    /** The tallest an image of a message is shown, in dp. */
    private static final int IMAGE_MAX_DP = 240;

    private void showImage(@NonNull ImageView image, @NonNull String path) {
        final InstanceMedia.Located where = located.get(path);
        if (where != null) {
            InstanceMedia.show(image, where, () -> located.remove(path));
            return;
        }
        waitingImages.computeIfAbsent(path, key -> new ArrayList<>()).add(image);
        handler.post(this::locateWaiting);
    }

    /** Asks the instance shown where the waiting images are, all at once. */
    private void locateWaiting() {
        final String shown = server;
        if (locating || gone() || shown == null || waitingImages.isEmpty()) return;
        locating = true;
        final Map<String, List<ImageView>> asked = new HashMap<>(waitingImages);
        waitingImages.clear();
        AppInstances.locate(shown, asked.keySet(), answer -> {
            locating = false;
            if (gone() || !same(shown)) return;
            if (answer.successful() && answer.value() != null) located.putAll(answer.value());
            for (Map.Entry<String, List<ImageView>> waiting : asked.entrySet()) {
                final InstanceMedia.Located where = located.get(waiting.getKey());
                for (ImageView image : waiting.getValue()) {
                    if (where == null) image.setImageResource(R.drawable.media_image_404);
                    else InstanceMedia.show(image, where, () -> located.remove(waiting.getKey()));
                }
            }
            // images added while this was asked
            if (!waitingImages.isEmpty()) locateWaiting();
        });
    }

    /** Plays a video or a sound of the instance shown, with the account's session there. */
    private void play(@NonNull com.project_t48.t8.model.modelMediaContentRead media) {
        final String shown = server;
        if (shown == null) return;
        AppInstances.locate(shown, List.of(media.getUrl()), answer -> {
            if (gone() || !same(shown)) return;
            final InstanceMedia.Located where = answer.successful() && answer.value() != null
                    ? answer.value().get(media.getUrl()) : null;
            if (where == null) {
                show(InstanceText.problem(StringSource.of(getResources()), answer.reason()));
                return;
            }
            InstancePlayer.show(this, where, media.getName());
        });
    }

    /** Vote for or report a message of another member: the instance decides (its points, its circles). */
    private void askAction(@NonNull modelMessageGroup message) {
        final String shown = server;
        if (shown == null || gone()) return;
        // a bottom panel of choices (part 1 of HiF INTERFACE-V2-PARTIES.md); reporting is the destructive one
        final com.project_t48.t8.design.WaveWindow sheet = com.project_t48.t8.design.WaveWindow.sheet(this)
                .title(InstanceChoices.label(shown));
        sheet.action(R.string.instance_view_vote, com.project_t48.t8.design.WaveWindow.Kind.NEUTRAL, dialog -> {
            dialog.dismiss();
            vote(shown, message);
        });
        sheet.action(R.string.report_message_enable, com.project_t48.t8.design.WaveWindow.Kind.DESTRUCTIVE, dialog -> {
            dialog.dismiss();
            confirmReport(shown, message);
        });
        sheet.action(R.string.outbox_close, com.project_t48.t8.design.WaveWindow.Kind.NEUTRAL, null);
        sheet.show("instance : action sur un message");
    }

    private void vote(@NonNull String shown, @NonNull modelMessageGroup message) {
        AppInstances.call(shown, (client, idUser) -> client.messages().togglePoint(message.getIdGroup(),
                message.getIdMessage(), message.getIdUser(), idUser), answer -> {
            if (gone() || !same(shown)) return;
            show(InstanceActions.vote(StringSource.of(getResources()), InstanceChoices.label(shown),
                    answer.successful(), answer.value(), answer.reason()));
            if (answer.successful()) loadMessages();
        });
    }

    private void confirmReport(@NonNull String shown, @NonNull modelMessageGroup message) {
        final WaveWindow window = WaveWindow.create(this).title(R.string.report_message_enable)
                .message(getString(R.string.instance_view_report_confirm, InstanceChoices.label(shown)));
        window.action(R.string.instance_view_report_send, WaveWindow.Kind.DESTRUCTIVE, dialog -> {
            dialog.dismiss();
            report(shown, message);
        });
        window.action(R.string.outbox_close, WaveWindow.Kind.NEUTRAL, null);
        window.show("instance : signaler un message");
    }

    private void report(@NonNull String shown, @NonNull modelMessageGroup message) {
        AppInstances.call(shown, (client, idUser) -> client.reports().report(message.getIdMessage(),
                message.getIdUser(), idUser, com.projectt48.T6.enums.enumRefReport.media, System.currentTimeMillis()),
                answer -> {
                    if (gone() || !same(shown)) return;
                    final String sentence = InstanceActions.report(StringSource.of(getResources()),
                            InstanceChoices.label(shown), answer.successful(), answer.value(), answer.reason());
                    show(sentence == null ? InstanceText.problem(StringSource.of(getResources()), answer.reason())
                            : sentence);
                });
    }

    /** A video, a sound or a location of a message: named, not played in this view yet. */
    @NonNull
    private String otherMedia(@NonNull com.project_t48.t8.model.modelMediaContentRead other) {
        return switch (other.getType()) {
            case com.project_t48.t8.model.modelMediaContentRead.TYPE_VIDEO ->
                    getString(R.string.instance_view_video, other.getName());
            case com.project_t48.t8.model.modelMediaContentRead.TYPE_SOUND ->
                    getString(R.string.instance_view_sound, other.getName());
            default -> getString(R.string.instance_view_location);
        };
    }

    /** The messages shown, drawn again (names arrived). */
    private void redraw() {
        if (gone() || messageList == null || myIdThere == null) return;
        showMessages(new Messages(myIdThere, new ArrayList<>(lastMessages)));
    }

    /** Sends the text to that instance only; kept as a draft until it took it. */
    private void send(@NonNull modelGroup open, @NonNull EditText field, @NonNull Button button) {
        final String shown = server;
        final String text = field.getText().toString().trim();
        final String idUser = myIdThere;
        if (shown == null || text.isEmpty()) return;
        if (idUser == null) {
            // the messages are not read yet: the account's id there is not known, the text waits in the field
            ChatState.drafts().keep(key(open), text, System.currentTimeMillis());
            show(getString(R.string.instance_view_loading));
            return;
        }
        final String idMessage = fonctionIdUtil.generate(enumLength.idMedium);
        final long date = System.currentTimeMillis();
        ChatState.drafts().discard(key(open));
        field.setText("");
        // the instance's send queue records it, now or as soon as it can (DISCUSSION.md phase 2): a cut no longer
        // leaves it in the field; once recorded it is relayed to the members connected (HiF also relays it itself)
        InstanceOutboxes.of(shown).send(new com.projectt48.T7.chat.LimboText(open.getIdGroup(), idUser,
                idMessage, text, date, false));
        button.setEnabled(true);
    }

    /** A photo or a video was chosen: copied, then sent to the group open on the instance shown. */
    private void upload(@Nullable android.net.Uri chosen) {
        final String shown = server;
        final modelGroup open = group;
        if (chosen == null || shown == null || open == null || uploading) return;
        uploading = true;
        show(getString(R.string.instance_view_uploading));
        final android.content.Context app = getApplicationContext();
        com.project_t48.t8.fonction.UiExecutors.io().execute(() -> {
            java.io.File copy = null;
            result<String> sent;
            try {
                final String name = InstanceFiles.nameOf(app, chosen);
                copy = InstanceFiles.copy(app, chosen, name);
                sent = copy == null ? result.failure(InstanceUpload.REFUSED)
                        : InstanceUpload.send(shown, open.getIdGroup(), copy, name);
            } catch (RuntimeException e) {
                sent = result.failure(InstanceUpload.REFUSED);
            } finally {
                if (copy != null && !copy.delete()) copy.deleteOnExit();
            }
            final result<String> outcome = sent;
            com.project_t48.t8.T8Context.getHandler().post(() -> {
                uploading = false;
                if (gone()) return;
                if (outcome.successful()) {
                    hideStatus();
                    if (same(shown) && group == open) loadMessages();
                    return;
                }
                show(InstanceUpload.TOO_LARGE.equals(outcome.reason()) ? getString(R.string.instance_view_upload_too_large)
                        : InstanceUpload.REFUSED.equals(outcome.reason()) ? getString(R.string.instance_view_upload_refused)
                        : InstanceText.problem(StringSource.of(getResources()), outcome.reason()));
            });
        });
    }

    /** Follows the send queue of the instance shown. */
    private void followOutbox() {
        final String shown = server;
        final com.projectt48.T7.chat.Limbo wanted = shown == null || !resumed ? null : InstanceOutboxes.of(shown);
        if (wanted == outbox) return;
        if (outbox != null) outbox.removeListener(outboxListener);
        outbox = wanted;
        if (outbox != null) {
            outbox.addListener(outboxListener);
            outbox.refresh();
        }
    }

    /** How many texts of the group open still wait to be recorded; hidden when none. */
    private void showPending() {
        final TextView strip = pendingStrip;
        final modelGroup open = group;
        if (strip == null) return;
        final int count = outbox != null && open != null ? outbox.pending(open.getIdGroup()) : 0;
        if (count == 0) {
            strip.setVisibility(View.GONE);
            return;
        }
        strip.setText(getResources().getQuantityString(R.plurals.outbox_pending, count, count));
        strip.setVisibility(View.VISIBLE);
    }

    /** The texts waiting in the group open, to send again now or to give up. */
    private void askAboutPending() {
        final com.projectt48.T7.chat.Limbo queue = outbox;
        final modelGroup open = group;
        if (queue == null || open == null || open.getIdGroup() == null) return;
        final String idGroup = open.getIdGroup();
        final List<String> words = queue.pendingWords(idGroup);
        if (words.isEmpty()) return;
        final StringBuilder list = new StringBuilder();
        for (String text : words) {
            if (list.length() > 0) list.append("\n\n");
            list.append("« ").append(text.length() > 120 ? text.substring(0, 120) + "…" : text).append(" »");
        }
        final WaveWindow window = WaveWindow.create(this)
                .title(getResources().getQuantityString(R.plurals.outbox_pending, words.size(), words.size()))
                .message(getString(R.string.outbox_dialog_help) + "\n\n" + list);
        window.action(R.string.outbox_retry, WaveWindow.Kind.MAIN, dialog -> {
            dialog.dismiss();
            queue.retry(idGroup);
        });
        window.action(R.string.outbox_discard, WaveWindow.Kind.DESTRUCTIVE, dialog -> {
            dialog.dismiss();
            queue.discard(idGroup);
        });
        window.action(R.string.outbox_close, WaveWindow.Kind.NEUTRAL, null);
        window.show("instance : textes en attente");
    }

    // ------------------------------------------------------------------ reading again

    @Override
    protected void onResume() {
        super.onResume();
        resumed = true;
        InstanceStreams.listen(this);
        followOutbox();
        // the group on screen gets no notification of its own messages
        if (group != null) InstanceStreams.showing(server, group.getIdGroup());
        if (ready) pollNow();
    }

    @Override
    protected void onPause() {
        super.onPause();
        resumed = false;
        followOutbox();
        InstanceStreams.showing(null, null);
        InstanceStreams.unlisten(this);
        handler.removeCallbacks(poll);
        keepDraft();
    }

    @Override
    public void changed(@NonNull String changed) {
        if (server != null && TempleKey.server(server).equals(TempleKey.server(changed))) pollNow();
    }

    /** A message pushed by a favourite's stream: a new one in the group open shows at once, anything else is read again. */
    @Override
    public void message(@NonNull String from, @NonNull enumWs flag, @NonNull modelMessageGroup message) {
        if (server == null || !TempleKey.server(server).equals(TempleKey.server(from))) return;
        final modelGroup open = group;
        final LinearLayout list = messageList;
        if (open == null || list == null || !java.util.Objects.equals(open.getIdGroup(), message.getIdGroup())) {
            // a group not open: the list of groups is not changed by a message
            return;
        }
        if (flag == enumWs.notificationMessageWs && message.getIdMessage() != null) {
            if (shownMessages.contains(message.getIdMessage())) return;
            if (shownMessages.isEmpty()) list.removeAllViews();
            lastMessages.add(message);
            addMessage(list, message);
            // a member whose name is not known yet: asked, then the messages drawn again
            if (server != null && message.getIdUser() != null) {
                AppInstances.names(server, List.of(message.getIdUser()), this::redraw);
            }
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
        if (field != null && open != null) ChatState.drafts().keep(key(open), field.getText(), System.currentTimeMillis());
    }

    @NonNull
    private String key(@NonNull modelGroup open) {
        return TempleKey.of(server, open.getIdGroup());
    }

    @NonNull
    private String name(@NonNull modelGroup row) {
        return row.getName() == null || row.getName().isEmpty() ? row.getIdGroup() : row.getName();
    }

    private boolean same(@NonNull String shown) {
        return server != null && TempleKey.server(server).equals(TempleKey.server(shown));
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
