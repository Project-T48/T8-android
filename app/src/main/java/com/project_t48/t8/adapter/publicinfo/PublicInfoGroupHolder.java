package com.project_t48.t8.adapter.publicinfo;

import android.content.Context;
import android.text.format.DateUtils;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.snackbar.Snackbar;
import com.project_t48.t8.R;
import com.project_t48.t8.adapter.adapterGroupTag;
import com.project_t48.t8.databinding.ItemPublicGroupBinding;
import com.project_t48.t8.design.ActionButton;
import com.project_t48.t8.design.Look;
import com.project_t48.t8.design.WaveWindow;
import com.project_t48.t8.fonction.Views;
import com.project_t48.t8.fonction.fonctionActionGroupSuivi;
import com.project_t48.t8.fonction.fonctionCompilCircleRule;
import com.project_t48.t8.fonction.fonctionDisposeProgressButton;
import com.project_t48.t8.fonction.fonctionSnackBarService;
import com.project_t48.t8.fonction.fonctionT8Dialog;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.model.modelPublicInfo;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.enums.enumTypeGroup;
import com.projectt48.T6.model.modelExtraGroupMessage;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;

import java.util.ArrayList;

/**
 * The « group » page of the sheet: its title, its member count or its status, its labels, the actions the visitor may
 * take there (follow, ask for access, invite) and the report. What is offered is decided in {@link PublicInfoAccess},
 * once per binding.
 */
final class PublicInfoGroupHolder extends PublicInfoHolder {

    @NonNull
    private final ItemPublicGroupBinding views;
    /**
     * The labels: the layout manager and the adapter do not change from one binding to the next.
     */
    @NonNull
    private final adapterGroupTag tags = new adapterGroupTag();
    /**
     * The progress buttons of the request and the invitation.
     */
    @NonNull
    private final fonctionDisposeProgressButton requestProgress;
    @NonNull
    private final fonctionDisposeProgressButton inviteProgress;
    /**
     * The chat session: lawn levels, stream state and messages already received from the group.
     */
    @NonNull
    private final ChatSession session;

    PublicInfoGroupHolder(@NonNull ItemPublicGroupBinding views, @NonNull ChatSession session) {
        super(views.getRoot());
        this.views = views;
        this.session = session;
        final Context context = itemView.getContext();
        // v2 (part 4): the card in glass, the identifier in a micro-card, the actions as micro-cards (to follow or to ask
        // main, the others neutral, removing the city and reporting in the error colour); the waiting circle takes the
        // opaque text colour, as in part 2
        final Look look = Look.of(context);
        views.cardGroupPublic.setBackground(look.card(false));
        views.idInfoGroup.setBackground(look.micro(true));
        views.isReportedInfoGroup.setBackground(look.action(WaveWindow.Kind.DESTRUCTIVE));
        views.imageGroupCity.setBackground(look.micro(false));
        views.imageGroupCity.setClipToOutline(true);
        ActionButton.dress(views.favgroup, WaveWindow.Kind.MAIN);
        ActionButton.dress(views.buttonRequestGroup, WaveWindow.Kind.MAIN);
        ActionButton.dress(views.buttonInvitGroup, WaveWindow.Kind.NEUTRAL);
        ActionButton.dress(views.buttonSurveysGroup, WaveWindow.Kind.NEUTRAL);
        ActionButton.dress(views.buttonEventsGroup, WaveWindow.Kind.NEUTRAL);
        ActionButton.dress(views.buttonRemoveGroupCity, WaveWindow.Kind.DESTRUCTIVE);
        ActionButton.dress(views.buttonSignalGroup, WaveWindow.Kind.DESTRUCTIVE);
        final int waiting = ContextCompat.getColor(context, R.color.v2_text);
        requestProgress = new fonctionDisposeProgressButton(context, views.buttonRequestGroup, waiting, 10, 8, true);
        inviteProgress = new fonctionDisposeProgressButton(context, views.buttonInvitGroup, waiting, 10, 8, true);

        views.listTagGroup.setLayoutManager(new LinearLayoutManager(context, LinearLayoutManager.HORIZONTAL, false));
        views.listTagGroup.setAdapter(tags);
    }

    @NonNull
    static PublicInfoGroupHolder create(@NonNull ViewGroup parent, @NonNull ChatSession session) {
        return new PublicInfoGroupHolder(
                ItemPublicGroupBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false), session);
    }

    @Override
    public void bind(@NonNull modelPublicInfo info) {
        final modelGroup group = info.getGroup();
        if (group == null) return;

        // the access decision is taken once: the status and the buttons read it
        final PublicInfoAccess access = accessOf(info, group);
        bindHeader(group, access);
        bindTags(group);
        bindActions(info, group, access);
        bindReport(info, access);
    }

    /**
     * The visitor's access decision for this group, from their groups and the lawn levels.
     */
    @NonNull
    private PublicInfoAccess accessOf(@NonNull modelPublicInfo info, @NonNull modelGroup group) {
        final enumTypeGroup type = group.getTypeGroup();
        final boolean own = info.getUserInfo().getIdUser().equals(info.getUserWs().getIdUser());
        // a group of an instance's pane (HiF DISCUSSION.md phase 3) is one the account follows there: the groups kept on
        // this phone are the main server's
        final boolean pane = inPane();
        // a favourite's group: connected by its stream, or the account's tie there (asked, refused, banned) as its
        // groups told it, as the main server keeps its own
        final com.project_t48.t8.chat.ChatServer server = com.project_t48.t8.chat.ServerContext.serverOf(itemView.getContext());
        final enumRefActionGroupSuivi tie = server == null ? null
                : com.project_t48.t8.instances.InstanceSessions.tieOf(server.address(), group.getIdGroup());
        final boolean known = pane ? paneFollows(group.getIdGroup()) || tie != null
                : fonctionUserPreferences.getModelGroupByRequest(group.getIdGroup(), null) != null;
        final boolean followed = pane ? paneFollows(group.getIdGroup()) || tie == enumRefActionGroupSuivi.suivi
                : fonctionUserPreferences.getModelGroupByRequest(group.getIdGroup(), enumRefActionGroupSuivi.suivi) != null;
        // the lawn level only counts for a protected group: both profiles are read only there
        final boolean sameLevel = type == enumTypeGroup.Protected
                && new fonctionCompilCircleRule(session, info.getUserWs().getIdUser()).getLawnLevel()
                == new fonctionCompilCircleRule(session, info.getUserInfo().getIdUser()).getLawnLevel();
        // « reported » says that the group is in the thirteenth circle, not that this visitor reported it: HiF answers
        // « reportExist » to a second report of the same visitor
        return PublicInfoAccess.ofGroup(type, own, known, followed, sameLevel, group.getIdUser() != null, false);
    }

    /**
     * The title, the description, the identifier, the date, then the status of a group not joined yet or the member
     * count of a joined group.
     */
    private void bindHeader(@NonNull modelGroup group, @NonNull PublicInfoAccess access) {
        final Context context = itemView.getContext();
        views.TitleInfoGroup.setText(context.getString(R.string.info_group_name,
                com.project_t48.t8.conversation.Conversations.titleOf(context, group)));
        views.DescriptifInfoGroupUser.setText(context.getString(R.string.info_group_description, group.getDescriptif()));
        views.idInfoGroup.setText(context.getString(R.string.info_group_id, group.getIdGroup()));
        // the date and time according to the phone's language and 12 h / 24 h setting: Date.toString() always wrote
        // them in English, with the time zone
        views.dateInfoGroup.setText(context.getString(R.string.info_group_date, DateUtils.formatDateTime(context, group.getDate(),
                DateUtils.FORMAT_SHOW_DATE | DateUtils.FORMAT_SHOW_YEAR | DateUtils.FORMAT_SHOW_TIME)));

        Views.setVisible(views.statusInfoGroup, !access.isKnown());
        Views.setVisible(views.nbUserInfoGroup, access.isKnown());
        Views.setVisible(views.nbMessageInfoGroup, access.isKnown());
        if (!access.isKnown()) {
            views.statusInfoGroup.setText(context.getString(R.string.info_group_status, conditionText(access.condition())));
        } else {
            final int users = group.getInfoUser() != null ? group.getInfoUser().getNbUser() : 0;
            views.nbUserInfoGroup.setText(context.getString(R.string.info_group_users, users));

            // the counter is always displayed: the total announced by the server or, if it is larger, the messages
            // already received
            final int messages = countMessages(group);
            views.nbMessageInfoGroup.setText(context.getResources().getQuantityString(R.plurals.info_group_messages, messages, messages));
        }

        // a group set aside: frozen by its creator's stay in the 13th circle, or reported (HiF UNDERGROUND.md §6.4, §6.6)
        Views.setVisible(views.isReportedInfoGroup, group.isReported() || group.isFrozen());
        views.isReportedInfoGroup.setText(group.isFrozen() ? R.string.group_frozen : R.string.group_13_circle);
    }

    /**
     * The labels, or nothing: the list is removed when the group has none.
     */
    private void bindTags(@NonNull modelGroup group) {
        final boolean hasTags = group.getTags() != null && !group.getTags().isEmpty();
        tags.setAll(hasTags ? group.getTags() : null);
        Views.setVisible(views.listTagGroup, hasTags);
    }

    /**
     * The follow, ask for access and invite buttons, according to what {@link PublicInfoAccess} offers. A reused view
     * starts again from the default state: the buttons lose their listeners, then take this group's — otherwise the
     * group followed from the sheet came back with the star lit and the old listener.
     */
    private void bindActions(@NonNull modelPublicInfo info, @NonNull modelGroup group, @NonNull PublicInfoAccess access) {
        final Context context = itemView.getContext();
        views.favgroup.setOnClickListener(null);
        views.buttonInvitGroup.setOnClickListener(null);
        views.buttonRequestGroup.setOnClickListener(null);
        views.buttonSurveysGroup.setOnClickListener(null);
        views.buttonEventsGroup.setOnClickListener(null);
        views.buttonRemoveGroupCity.setOnClickListener(null);

        // the same card on every server (owner, 2026-11-17: « tous les serveurs utilisent le fonctionnement du
        // master »): a favourite's group (its pane, its row in the tabs, a search result) is followed, asked for,
        // surveyed, given events, located and announced on that server, with the account's id there
        // the surveys (HiF APRES-TESTS.md §2): of a group of the visitor's, or of a public group, which anyone reads
        final boolean surveys = access.isKnown() || group.getTypeGroup() == enumTypeGroup.Public;
        Views.setVisible(views.buttonSurveysGroup, surveys);
        if (surveys) {
            // the card opens in the bubble too: the bubble folds first, or the screen opens underneath (G9)
            views.buttonSurveysGroup.setOnClickListener(view -> com.project_t48.t8.bubble.BubbleLaunch.open(context,
                    com.project_t48.t8.survey.activitySurveys.intent(context, group), "sondages du groupe"));
        }
        // the events (HiF APRES-TESTS.md §1): read by the members of the group
        Views.setVisible(views.buttonEventsGroup, access.isKnown());
        if (access.isKnown()) {
            views.buttonEventsGroup.setOnClickListener(view -> com.project_t48.t8.bubble.BubbleLaunch.open(context,
                    com.project_t48.t8.event.activityEvents.intent(context, group), "événements du groupe"));
        }
        bindCity(context, group);

        Views.setVisible(views.buttonRequestGroup, access.canRequest());
        Views.setVisible(views.buttonInvitGroup, access.canInvite());
        Views.setVisible(views.favgroup, access.showsFavorite());
        // v2 (part 4): the heart became « Suivre ce groupe »; once followed (or a private group joined) it says « Groupe
        // suivi », and it stays pale where following is not offered (a protected group of another level)
        views.favgroup.setActivated(access.isMarked());
        views.favgroup.setText(access.isMarked() ? R.string.group_followed : R.string.group_follow);
        views.favgroup.setEnabled(access.canFollow());

        if (access.canRequest()) {
            views.buttonRequestGroup.setText(R.string.request_private_group);
            views.buttonRequestGroup.setOnClickListener(view -> {
                requestProgress.left();
                actionOf(context, group, enumRefActionGroupSuivi.request, requestProgress).send();
            });
        }
        if (access.canFollow()) {
            // only the public group animates the progress button during the follow
            final boolean animated = group.getTypeGroup() == enumTypeGroup.Public;
            views.favgroup.setOnClickListener(view -> {
                if (animated) requestProgress.center();
                actionOf(context, group, enumRefActionGroupSuivi.suivi, animated ? requestProgress : null)
                        .onAccepted(() -> bindAgain(info, group)).send();
            });
        }
        if (access.canInvite()) {
            views.buttonInvitGroup.setText(R.string.invite_group);
            views.buttonInvitGroup.setOnClickListener(view -> invite(context, group));
        }
        // nobody joins a frozen group nor is invited into it (HiF UNDERGROUND.md §6.4); leaving it stays possible
        if (group.isFrozen()) {
            Views.setVisible(views.buttonInvitGroup, false);
            Views.setVisible(views.buttonRequestGroup, false);
            if (!access.isKnown()) Views.setVisible(views.favgroup, false);
        }
    }

    /**
     * The action was accepted: the card reads the account's groups again and draws « Groupe suivi », the counts, and no
     * « Suivre » nor « Inviter » any more (bug of 2026-12-07). A view given meanwhile to another group is left alone.
     */
    private void bindAgain(@NonNull modelPublicInfo info, @NonNull modelGroup group) {
        final String idGroup = group.getIdGroup();
        if (idGroup == null || !idGroup.equals(views.textGroupCity.getTag())) return;
        android.util.Log.i(com.project_t48.t8.bubble.GroupRefusals.TAG, "fiche du groupe " + idGroup
                + " redessinée après l'action acceptée");
        bind(info);
    }

    /** Is this card about a favourite's group (opened from its pane or its row, not from the main server's)? */
    private boolean inPane() {
        return com.project_t48.t8.chat.ServerContext.serverOf(itemView.getContext()) != null;
    }

    /** Does the account follow this group on the favourite of the card (connected by its stream, or in its pane)? */
    private boolean paneFollows(@Nullable String idGroup) {
        final com.project_t48.t8.chat.ChatServer server = com.project_t48.t8.chat.ServerContext.serverOf(itemView.getContext());
        return server != null && (com.project_t48.t8.instances.InstanceStreams.follows(server.address(), idGroup)
                || session.groups().isConnected(idGroup));
    }

    /**
     * The city where the group was created and its mini-map (HiF CARTE.md §3.2), where the HiF offers the map: HiF
     * says whether this account may see it (the type of the group decides). Its creator may remove it, for good.
     */
    private void bindCity(@NonNull Context context, @NonNull modelGroup group) {
        final String idGroup = group.getIdGroup();
        views.textGroupCity.setTag(idGroup);
        com.project_t48.t8.map.MiniMap.show(views.imageGroupCity, views.textGroupCity, null, null);
        Views.setVisible(views.buttonRemoveGroupCity, false);
        final com.project_t48.t8.chat.ChatServer server = com.project_t48.t8.chat.ChatServers.of(context);
        // what the main server offers is known here; a favourite says it by its answer (no city where it has no map)
        if (idGroup == null || (server.address().isEmpty()
                && !com.project_t48.t8.fonction.InstanceContents.mapOffered(context))) return;
        com.project_t48.t8.map.CityLoader.group(context, idGroup, city -> {
            if (!idGroup.equals(views.textGroupCity.getTag())) return;
            com.project_t48.t8.map.MiniMap.show(views.imageGroupCity, views.textGroupCity, city,
                    context.getString(R.string.group_city_created_in));
            final boolean creator = com.projectt48.T7.map.CityRules.shows(city) && group.getIdUser() != null
                    && group.getIdUser().equals(server.idUser());
            Views.setVisible(views.buttonRemoveGroupCity, creator);
            if (creator) views.buttonRemoveGroupCity.setOnClickListener(view -> removeCity(context, group));
        });
    }

    /** The creator removes the city of the group, after a confirmation: it never comes back. */
    private void removeCity(@NonNull Context context, @NonNull modelGroup group) {
        // the public card opens in the bubble too: there a dialog must be an overlay window (defect D20)
        final WaveWindow window = WaveWindow.create(context).message(R.string.group_city_remove_confirm);
        window.action(R.string.group_city_remove, WaveWindow.Kind.DESTRUCTIVE, dialog -> {
                    dialog.dismiss();
                    final String idGroup = group.getIdGroup();
                    // removed on the server of the group, by the account's id there
                    final com.project_t48.t8.chat.ChatServer server = com.project_t48.t8.chat.ChatServers.of(context);
                    server.callAs((client, idUser) -> client.maps().removeGroupCity(idUser, idGroup),
                            new com.project_t48.t8.client.t8Call.onResult<>() {
                                @Override
                                public void onSuccess(Boolean done) {
                                    com.project_t48.t8.map.CityLoader.forgetGroup(server.address(), idGroup);
                                    if (idGroup.equals(views.textGroupCity.getTag())) {
                                        com.project_t48.t8.map.MiniMap.show(views.imageGroupCity, views.textGroupCity,
                                                null, null);
                                        Views.setVisible(views.buttonRemoveGroupCity, false);
                                    }
                                }

                                @Override
                                public void onFailure(@Nullable String reason) {
                                    fonctionSnackBarService.make(context, R.string.group_city_remove_failed,
                                            Snackbar.LENGTH_SHORT).show();
                                }
                            });
                });
        window.action(com.project_t48.t8.R.string.action_cancel, WaveWindow.Kind.NEUTRAL, null);
        window.show("retirer la ville du groupe");
    }

    /**
     * The follow, request or invitation action, in the visitor's name and at the moment of the touch.
     */
    @NonNull
    private fonctionActionGroupSuivi actionOf(@NonNull Context context, @NonNull modelGroup group,
                                              @NonNull enumRefActionGroupSuivi action,
                                              @Nullable fonctionDisposeProgressButton progress) {
        // the visitor's id on the server of the group (a favourite has its own id for the account)
        return new fonctionActionGroupSuivi(context, com.project_t48.t8.chat.ChatServers.of(context).idUser(),
                System.currentTimeMillis(), group, action, null, progress, getBindingAdapterPosition(), null);
    }

    /**
     * Invites: the group is announced through the real-time stream. A closed stream sends nothing, and the button
     * does not disappear as if it were done.
     */
    private void invite(@NonNull Context context, @NonNull modelGroup group) {
        inviteProgress.right();
        // on the stream of the group's server (a favourite's own stream for its groups)
        final ArrayList<modelGroup> groups = new ArrayList<>();
        groups.add(group);
        if (com.project_t48.t8.chat.ChatServers.of(context).announceGroups(groups)) {
            fonctionSnackBarService.make(context, context.getString(R.string.group_connect_invit), Snackbar.LENGTH_SHORT).show();
            inviteProgress.GoneAndDisable();
        } else {
            fonctionSnackBarService.make(context, context.getString(R.string.error_text_url_server), Snackbar.LENGTH_SHORT).show();
            inviteProgress.Dispose();
        }
    }

    /**
     * The « signaler le groupe » button: removed, inert (its author, already reported) or active.
     */
    private void bindReport(@NonNull modelPublicInfo info, @NonNull PublicInfoAccess access) {
        // nobody reports in the 13th circle (HiF UNDERGROUND.md §6.3)
        if (!session.reports().rights(com.project_t48.t8.chat.ChatServers.of(itemView.getContext()).idUser()).reports()) {
            Views.setVisible(views.buttonSignalGroup, false);
            return;
        }
        switch (access.report()) {
            case NONE:
                views.buttonSignalGroup.setEnabled(false);
                Views.setVisible(views.buttonSignalGroup, false);
                break;
            case OWN:
                Views.setVisible(views.buttonSignalGroup, true);
                disable(views.buttonSignalGroup, R.string.report_group_disabled_autor);
                break;
            case ALREADY:
                Views.setVisible(views.buttonSignalGroup, true);
                disable(views.buttonSignalGroup, R.string.report_group_disabled_friend_request);
                break;
            case AVAILABLE:
                Views.setVisible(views.buttonSignalGroup, true);
                enable(views.buttonSignalGroup, R.string.report_group_enable);
                views.buttonSignalGroup.setOnClickListener(v -> {
                    new fonctionT8Dialog(itemView.getContext(), null).actionReport(info);
                    disable(views.buttonSignalGroup, R.string.report_group_disabled_friend_request);
                });
                break;
        }
    }

    /**
     * The status label; without a recognised condition the status only carries its title.
     */
    @NonNull
    private String conditionText(@Nullable PublicInfoAccess.Condition condition) {
        final Context context = itemView.getContext();
        if (condition == null) return "";
        switch (condition) {
            case OPEN:
                return context.getString(R.string.group_public);
            case PROTECTED:
                return context.getString(R.string.group_protected);
            default:
                return context.getString(R.string.group_private);
        }
    }

    /**
     * The group's number of messages: the total announced by the server, or the messages already received when there
     * are more of them.
     */
    private int countMessages(@NonNull modelGroup group) {
        final modelExtraGroupMessage infoMessage = group.getInfoMessage();
        int count = infoMessage != null ? infoMessage.getNbMessage() : 0;
        final ArrayList<modelMessageGroup> received = session.groups().messages(group.getIdGroup());
        if (received != null) {
            int local = 0;
            synchronized (received) {
                // the waiting row of a reload is a null in the list; a line of the feed (a member left) is
                // not a message either
                for (modelMessageGroup message : received) {
                    if (message != null && !com.project_t48.t8.chat.FeedLines.isLine(message)) local++;
                }
            }
            count = Math.max(count, local);
        }
        return count;
    }
}
