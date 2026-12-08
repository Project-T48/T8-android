package com.project_t48.t8.adapter;

import android.app.Activity;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.R;
import com.project_t48.t8.design.StateBanner;
import com.project_t48.t8.fonction.fonctionLoadUsers;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.project_t48.t8.enumClass.enumRefKeyCommon;
import com.project_t48.t8.fonction.fonctionUserPreferences;
import com.project_t48.t8.session.ChatSession;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelRequestGroup;
import com.projectt48.T6.model.modelUserWs;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.projectt48.T7.chat.TempleKey;
import com.projectt48.T7.chat.GroupRows;

/**
 * La liste des groupes d'un onglet : les groupes publics, protégés ou privés, les groupes suivis, ou
 * les demandes d'adhésion, selon la clé de l'onglet.
 *
 * <p>Le contenu vit dans {@link GroupRows}, que l'on ne lit et ne modifie que sur le fil
 * d'affichage : les méthodes d'ajout préparent leur travail sur un fil secondaire (les profils des
 * auteurs sont peut-être à demander), puis déposent le résultat d'un bloc. Après chaque changement
 * d'une liste, l'adaptateur en publie une copie ({@link ListAdapter#submitList}) et c'est
 * {@link GroupListDiff} qui dit à RecyclerView ce qui a bougé : plus aucune annonce à la main, ni pour
 * une insertion ou un retrait, ni pour une ligne à redessiner.
 *
 * <p>Une ligne dont l'objet reste le même mais dont le contenu a changé — le flux marque un groupe
 * signalé sur l'objet même de la liste — porte un numéro de révision que le modèle augmente
 * ({@link #notifyGroupChanged}) : la comparaison voit le numéro changer et redessine la ligne, à la
 * place qu'elle a dans la liste que RecyclerView montre.
 */
public class GroupListAdapter extends ListAdapter<GroupRows.Row, RecyclerView.ViewHolder>
        implements fonctionLoadUsers.listener {

    /**
     * Ce que montre la liste, d'après la clé de l'onglet. Le rang du mode est le type de vue.
     */
    private enum Mode {
        /**
         * Les groupes publics, protégés ou privés d'un onglet.
         */
        GROUPS,
        /**
         * Les groupes suivis : la ligne ouvre le groupe et propose de le purger ou de le quitter.
         */
        FOLLOWED,
        /**
         * Les demandes d'adhésion à un groupe privé.
         */
        REQUESTS;

        @NonNull
        static Mode of(@NonNull enumRefKeyCommon refName) {
            if (refName.equals(enumRefKeyCommon.Suivi) || refName.equals(enumRefKeyCommon.Conversations)) {
                return FOLLOWED;
            }
            if (refName.equals(enumRefKeyCommon.RequestPrivateGroup)) return REQUESTS;
            return GROUPS;
        }
    }

    private final GroupRowActions actions;
    /** The groups a favourite's requests name, by {@code TempleKey.of(server, idGroup)}. */
    private final Map<String, modelGroup> instanceGroups = new HashMap<>();
    private final Activity activity;
    /**
     * La session de chat : les profils des auteurs, leurs avatars, l'état du flux.
     */
    private final ChatSession session;
    private final enumRefKeyCommon refName;
    private final Mode mode;
    /**
     * Les groupes ou les demandes de l'onglet. Lue et modifiée sur le fil d'affichage seulement.
     */
    @NonNull
    private final GroupRows model = GroupRows.create();
    /**
     * Le bandeau des groupes signalés masqués, décidé pour toute la liste.
     */
    @NonNull
    private final ReportBannerController reportBanner = new ReportBannerController(GroupListAdapter::readReportedAllowed);

    /**
     * @param activity l'activité qui porte la liste
     * @param host     l'écran qui ouvre un groupe et dit les échecs
     * @param refName  la clé de l'onglet : elle dit ce que la liste montre
     * @param session  la session de chat, d'où viennent les profils et les avatars
     */
    public GroupListAdapter(@NonNull Activity activity, @NonNull GroupRowActions.Host host,
                            @NonNull enumRefKeyCommon refName, @NonNull ChatSession session) {
        super(new GroupListDiff());
        this.refName = refName;
        this.mode = Mode.of(refName);
        this.activity = activity;
        this.session = session;
        this.actions = new GroupRowActions(activity, host, session);
    }

    /**
     * Always true: T8 hides no group itself any more. HiF does not give the groups of a banished account to an account
     * the thirteenth circle keeps apart from it (HiF APRES-TESTS.md §11), and a report alone no longer hides a group.
     * The banner of hidden groups has therefore nothing left to say.
     */
    private static boolean readReportedAllowed() {
        return true;
    }

    /**
     * Rattache la liste au bandeau de la page qui l'affiche. À appeler sur le fil d'affichage.
     *
     * <p>Le réglage « lire les contenus signalés » a pu changer depuis le dernier affichage : la liste
     * est alors redessinée.
     */
    public void attachReportBanner(@NonNull StateBanner banner) {
        reportBanner.attach(banner);
        if (reportBanner.refreshSetting()) {
            model.touchAll();
            publish();
        }
        refreshReportBanner();
    }

    /**
     * Libère le bandeau d'une page qui n'est plus affichée : il retient l'activité.
     */
    public void detachReportBanner() {
        reportBanner.detach();
    }

    /**
     * Redécide le bandeau « contenus signalés » pour toute la liste, après chaque changement d'elle.
     */
    private void refreshReportBanner() {
        reportBanner.update(mode != Mode.REQUESTS ? model.reportedCount() : 0);
    }

    /**
     * Publie l'état du modèle : RecyclerView en reçoit la différence avec ce qu'il montre.
     */
    private void publish() {
        submitList(mode == Mode.REQUESTS ? model.requestRows() : model.groupRows());
    }

    /**
     * Remplace la demande par sa nouvelle version. Les demandes se reconnaissent à leur groupe et à
     * l'utilisateur qui les a faites : l'objet relu des préférences n'est jamais celui de la liste.
     *
     * <p>L'objet a pu rester le même, avec une autre action : le modèle passe la ligne à la révision
     * suivante, elle est redessinée dans tous les cas.
     */
    private void replaceRequest(@NonNull modelRequestGroup request) {
        activity.runOnUiThread(() -> {
            if (model.replaceRequest(request) >= 0) publish();
        });
    }

    /** A request answered elsewhere (another device of the account, defect D3): its row takes the answer. */
    public void updateRequest(@NonNull modelRequestGroup answer) {
        replaceRequest(answer);
    }

    /**
     * Remplace le groupe de même identifiant, s'il figure dans la liste. La ligne est redessinée même si
     * l'objet est resté le même, avec un autre contenu.
     */
    public void updateItem(@NonNull modelGroup group) {
        activity.runOnUiThread(() -> {
            if (model.replaceGroup(group) < 0) return;
            publish();
            refreshReportBanner();
        });
    }

    /**
     * Redessine la ligne du groupe, si la liste en a une. Peut être appelée depuis n'importe quel fil.
     *
     * <p>Le flux marque un groupe signalé sur l'objet de la liste : le bandeau est redécidé avec elle.
     */
    public void notifyGroupChanged(@Nullable String idGroup) {
        activity.runOnUiThread(() -> {
            if (model.touchGroup(idGroup) >= 0) publish();
            refreshReportBanner();
        });
    }

    @Override
    public int getItemViewType(int position) {
        return mode.ordinal();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        final LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        final Mode type = Mode.values()[viewType];
        if (type == Mode.REQUESTS) return UserRequestRowHolder.inflate(inflater, parent, session.avatars());
        return GroupRowHolder.inflate(inflater, parent, type == Mode.FOLLOWED, actions, session,
                reportBanner::isReadAllowed, this::removeById);
    }

    @Override
    public void onBindViewHolder(@NonNull final RecyclerView.ViewHolder holder, int position) {
        final GroupRows.Row shown = getItem(position);
        final Object item = shown.item();
        if (holder instanceof GroupRowHolder row) {
            row.bind(item instanceof modelGroup group ? group : null, shown.server());
        } else {
            bindRequest((UserRequestRowHolder) holder, item instanceof modelRequestGroup request ? request : null,
                    shown.server());
        }
    }

    /**
     * Ajoute un groupe, rangé sous la clé donnée.
     *
     * @param group     the group
     * @param keyCommon the key common
     */
    public void addGroup(@Nullable modelGroup group, enumRefKeyCommon keyCommon) {
        if (group == null) return;
        final ArrayList<modelGroup> one = new ArrayList<>();
        one.add(group);
        addGroups(one, keyCommon);
    }

    /**
     * Ajoute des groupes, rangés sous la clé de la liste.
     *
     * @param temposModelGroups the tempos model groups
     */
    public void addGroup(@Nullable ArrayList<modelGroup> temposModelGroups) {
        addGroups(temposModelGroups, refName);
    }

    /**
     * Les groupes dont l'auteur est connu entrent aussitôt dans la liste ; les autres attendent le
     * profil de leur auteur, une seule demande pour tous.
     *
     * <p>Rien n'attend ici : {@code await} patientait jusqu'à 5 s par auteur inconnu, ce qui
     * obligeait à un fil par appel. Le tri se fait sur ce que la mémoire sait déjà
     * ({@code peek}), et les profils qui manquent sont demandés d'un coup à
     * {@link fonctionLoadUsers}, qui a son propre fil. Un groupe dont l'auteur est inconnu entre donc
     * en tête de liste à l'arrivée du profil, comme le faisait déjà celui dont l'auteur n'avait pas
     * répondu dans le délai.
     */
    private void addGroups(@Nullable List<modelGroup> incoming, enumRefKeyCommon keyCommon) {
        if (incoming == null || incoming.isEmpty()) return;

        final ArrayList<modelGroup> known = new ArrayList<>();
        final ArrayList<modelGroup> unknown = new ArrayList<>();
        final ArrayList<String> idUsers = new ArrayList<>();
        final String me = com.project_t48.t8.fonction.fonctionUserPreferences.getIdUserCurrent();
        for (modelGroup group : incoming) {
            if (group == null || group.getIdUser() == null) continue;
            // a conversation shows the other person (owner, 2026-12-08): their profile is the one awaited
            final String face = com.project_t48.t8.conversation.ConversationLook.face(group, me);
            if (face == null) continue;
            if (session.users().peek(face) == null) {
                unknown.add(group);
                if (!idUsers.contains(face)) idUsers.add(face);
            } else {
                known.add(group);
            }
        }
        if (!known.isEmpty()) activity.runOnUiThread(() -> insertGroups(known, false));
        if (!idUsers.isEmpty()) {
            new fonctionLoadUsers(activity, session, this, idUsers, keyCommon, unknown).send();
        }
    }

    /**
     * Insère d'un bloc, sur le fil d'affichage, les groupes que la liste ne contient pas déjà. Les
     * groupes se comparent par identifiant : le flux réémet des groupes déjà reçus.
     */
    private void insertGroups(@NonNull List<modelGroup> toAdd, boolean atStart) {
        if (model.insertGroups(toAdd, atStart) == null) return;
        publish();
        refreshReportBanner();
    }

    /**
     * Adds groups of a favourite (owner, 2026-11-17: its groups share the tabs), after the main server's; their
     * creators' profiles are already in that favourite's session ({@code instances.FavouriteGroups}).
     */
    public void addInstanceGroups(@NonNull String server, @Nullable List<modelGroup> groups) {
        if (groups == null || groups.isEmpty() || mode == Mode.REQUESTS || server.isEmpty()) return;
        final List<modelGroup> copy = new ArrayList<>(groups);
        activity.runOnUiThread(() -> {
            if (model.insertGroups(server, copy, false) == null) return;
            publish();
            refreshReportBanner();
        });
    }

    /**
     * Adds the requests of a favourite (owner, 2026-11-17: « tous les serveurs utilisent le fonctionnement du
     * master »): the requests to enter the account's private groups there, answered there. {@code groups} are the
     * groups they name; the requesters' profiles are already in that favourite's session
     * ({@code instances.FavouriteGroups}).
     */
    public void addInstanceRequests(@NonNull String server, @Nullable List<modelRequestGroup> requests,
                                    @Nullable List<modelGroup> groups) {
        if (requests == null || requests.isEmpty() || mode != Mode.REQUESTS || server.isEmpty()) return;
        final List<modelRequestGroup> copy = new ArrayList<>(requests);
        final List<modelGroup> named = groups == null ? List.of() : new ArrayList<>(groups);
        activity.runOnUiThread(() -> {
            for (modelGroup group : named) {
                if (group != null && group.getIdGroup() != null) {
                    instanceGroups.put(TempleKey.of(server, group.getIdGroup()), group);
                }
            }
            if (model.insertRequests(server, copy, false) != null) publish();
        });
    }

    /** The same as {@link #replaceRequest} for a request of a favourite. */
    private void replaceRequest(@NonNull String server, @NonNull modelRequestGroup request) {
        activity.runOnUiThread(() -> {
            if (model.replaceRequest(server, request) >= 0) publish();
        });
    }

    public void addRequest(@Nullable modelRequestGroup requestGroupUser) {
        if (requestGroupUser == null) return;
        final ArrayList<modelRequestGroup> one = new ArrayList<>();
        one.add(requestGroupUser);
        addRequest(one);
    }

    /**
     * Même tri que {@link #addGroups} pour les demandes : celles dont le demandeur est connu entrent
     * aussitôt, les autres à l'arrivée des profils.
     */
    public void addRequest(@Nullable ArrayList<modelRequestGroup> requestGroupUsers) {
        if (requestGroupUsers == null || requestGroupUsers.isEmpty()) return;

        final ArrayList<modelRequestGroup> known = new ArrayList<>();
        final ArrayList<modelRequestGroup> unknown = new ArrayList<>();
        final ArrayList<String> idUsers = new ArrayList<>();
        for (modelRequestGroup request : requestGroupUsers) {
            if (request == null || request.getIdUserRequest() == null) continue;
            if (session.users().peek(request.getIdUserRequest()) == null) {
                unknown.add(request);
                if (!idUsers.contains(request.getIdUserRequest())) idUsers.add(request.getIdUserRequest());
            } else {
                known.add(request);
            }
        }
        if (!known.isEmpty()) activity.runOnUiThread(() -> insertRequests(known, false));
        if (!idUsers.isEmpty()) new fonctionLoadUsers(activity, session, this, idUsers, unknown).send();
    }

    private void insertRequests(@NonNull List<modelRequestGroup> toAdd, boolean atStart) {
        if (model.insertRequests(toAdd, atStart) != null) publish();
    }

    /**
     * Retire de la liste le groupe de cet identifiant, s'il y figure. Peut être appelée depuis
     * n'importe quel fil.
     *
     * <p>La ligne se retrouve par son identifiant au moment du retrait : la position qu'elle avait
     * quand on a touché « quitter » a pu changer pendant que le serveur répondait.
     */
    public void removeById(@Nullable String idGroup) {
        removeById("", idGroup);
    }

    /** The same for the group of one server ({@code ""}: the main server). */
    public void removeById(@NonNull String server, @Nullable String idGroup) {
        activity.runOnUiThread(() -> {
            if (model.removeGroup(server, idGroup) < 0) return;
            publish();
            refreshReportBanner();
        });
    }

    /** The same for a group a favourite's creator deleted: its row and the requests to it, that server's only. */
    public void removeInstanceGroup(@NonNull String server, @Nullable String idGroup) {
        activity.runOnUiThread(() -> {
            final boolean group = model.removeGroup(server, idGroup) >= 0;
            final boolean requests = model.removeRequestsOfGroup(server, idGroup) > 0;
            if (!group && !requests) return;
            publish();
            refreshReportBanner();
        });
    }

    /**
     * Retire le groupe qu'un créateur a supprimé : sa ligne, et les demandes d'adhésion qui le visaient.
     * Peut être appelée depuis n'importe quel fil.
     */
    public void removeDeleted(@Nullable String idGroup) {
        activity.runOnUiThread(() -> {
            final boolean group = model.removeGroup(idGroup) >= 0;
            final boolean requests = model.removeRequestsOfGroup(idGroup) > 0;
            if (!group && !requests) return;
            publish();
            refreshReportBanner();
        });
    }

    /**
     * Finished user for group.
     *
     * @param idGroup   the id group
     * @param keyCommon the key common
     * @param groups    the groups
     */
    @Override
    public void FinishedUserForGroup(String idGroup, enumRefKeyCommon keyCommon, @Nullable ArrayList<modelGroup> groups) {
        if (groups == null) return;
        activity.runOnUiThread(() -> insertGroups(groups, true));
    }

    @Override
    public void FinishedUserForRequestGroup(@Nullable ArrayList<modelRequestGroup> requestGroupUsers) {
        if (requestGroupUsers == null) return;
        activity.runOnUiThread(() -> insertRequests(requestGroupUsers, true));
    }

    /**
     * Lie la ligne d'une demande d'adhésion à un groupe privé.
     */
    private void bindRequest(@NonNull UserRequestRowHolder row, @Nullable modelRequestGroup requestGroup,
                             @NonNull String server) {
        // a favourite's request: its requester, its group, its avatar and its answer are that server's
        final boolean instance = !server.isEmpty();
        final ChatSession rowSession = instance ? com.project_t48.t8.instances.InstanceSessions.session(server) : session;
        // le profil du demandeur ou le groupe peuvent manquer : la ligne est alors vide, et non plantée
        final modelUserWs userRequest = requestGroup == null ? null : instance
                ? rowSession.users().peek(requestGroup.getIdUserRequest())
                : session.users().await(requestGroup.getIdUserRequest());
        final modelGroup group = requestGroup == null || requestGroup.getIdGroup() == null ? null : instance
                ? instanceGroups.get(TempleKey.of(server, requestGroup.getIdGroup()))
                : fonctionUserPreferences.getModelGroupByRequest(requestGroup.getIdGroup(), null);
        if (requestGroup == null || userRequest == null || group == null) {
            row.clear(null);
            return;
        }

        // a banished account keeps its request, with a tag (HiF APRES-TESTS.md §11)
        final String name = rowSession.reports().isSuspended(userRequest.getIdUser())
                ? activity.getString(R.string.tag_13_circle_after, userRequest.getName()) : userRequest.getName();
        final android.content.Context rowContext = instance
                ? com.project_t48.t8.instances.InstanceSessions.context(activity, server) : activity;
        final String title = activity.getString(R.string.group_request_title, group.getName());
        row.bind(userRequest, instance ? title + " · " + com.project_t48.t8.instances.InstanceIdentityView.title(server)
                        : title, name,
                v -> UserRequestRowHolder.openProfile(rowContext, rowSession.users(), v.getRootView(), userRequest),
                instance ? rowContext : null, rowSession.avatars());

        // les boutons sont remontrés quand la ligne recyclée redevient celle d'un propriétaire
        final String me = instance ? com.project_t48.t8.instances.InstanceSessions.chatServer(server).idUser()
                : fonctionUserPreferences.getIdUserCurrent();
        final boolean owner = me != null && me.equals(group.getIdUser())
                && requestGroup.getRefActionGroupSuivi() == enumRefActionGroupSuivi.request;
        final java.util.function.Consumer<modelRequestGroup> answered = instance
                ? request -> replaceRequest(server, request) : this::replaceRequest;
        row.setActions(owner, owner,
                (progress, position) -> actions.answer(group, userRequest, enumRefActionGroupSuivi.banned,
                        progress, position, answered, server),
                (progress, position) -> actions.answer(group, userRequest, enumRefActionGroupSuivi.suivi,
                        progress, position, answered, server));
    }

}
