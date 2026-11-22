package com.project_t48.t8.adapter;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.project_t48.t8.instances.InstanceKey;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelRequestGroup;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Ce que contient la liste d'un onglet : des groupes, ou les demandes d'adhésion à un groupe privé.
 *
 * <p>La classe ne connaît rien d'Android : elle garde les deux listes, écarte les doublons et sait où
 * se trouve chaque élément. Elle ne prévient personne — l'adaptateur en publie un instantané ({@link
 * #groupRows}, {@link #requestRows}) après chaque mutation, et RecyclerView apprend la différence. Elle
 * n'est pas sûre pour plusieurs fils : la liste que RecyclerView lit ne change que sur le fil
 * d'affichage, et c'est l'adaptateur qui l'y ramène.
 *
 * <h2>Les positions</h2>
 * Les groupes se reconnaissent à leur identifiant, les demandes à leur groupe et à l'utilisateur qui les
 * a faites (l'objet relu des préférences n'est jamais celui de la liste). La table identifiant → position
 * est recalculée après chaque mutation : une table remplie à la liaison, comme le faisait l'adaptateur,
 * devenait fausse dès qu'un groupe entrait en tête ou en sortait (AD-10).
 *
 * <h2>Les révisions</h2>
 * Le flux marque parfois un groupe signalé sur l'objet même de la liste : la comparaison de deux
 * instantanés, qui ne regarde pas les champs, ne verrait rien. Chaque ligne porte donc un numéro de
 * révision, que {@link #touchGroup}, {@link #replaceGroup} et {@link #replaceRequest} augmentent : la ligne
 * dont le numéro a changé est redessinée.
 */
final class GroupListModel {

    /**
     * Une ligne de la liste telle que RecyclerView la compare : un groupe ou une demande, et le numéro de
     * sa révision. Deux lignes sont égales quand elles montrent le même objet à la même révision. Une
     * ligne ne change jamais : un changement donne une nouvelle ligne.
     */
    static final class Row {
        /**
         * Un {@code modelGroup} ou un {@code modelRequestGroup}.
         */
        final Object item;
        final int revision;
        /**
         * The server of a group: {@code ""} for the main server's, a favourite's canonical address otherwise (its
         * groups share the tabs, owner, 2026-11-17; two servers may give one id to two groups).
         */
        @NonNull
        final String server;

        Row(@NonNull Object item, int revision) {
            this(item, revision, "");
        }

        Row(@NonNull Object item, int revision, @NonNull String server) {
            this.item = item;
            this.revision = revision;
            this.server = server;
        }

        Row revised(@NonNull Object newItem) {
            return new Row(newItem, revision + 1, server);
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Row that && item == that.item && revision == that.revision;
        }

        @Override
        public int hashCode() {
            return 31 * System.identityHashCode(item) + revision;
        }
    }

    /**
     * Une plage d'éléments insérée.
     */
    static final class Range {
        final int start;
        final int count;

        Range(int start, int count) {
            this.start = start;
            this.count = count;
        }
    }

    private final ArrayList<Row> groups = new ArrayList<>();
    private final ArrayList<Row> requests = new ArrayList<>();
    private final Map<String, Integer> groupPositions = new HashMap<>();
    private final Map<String, Integer> requestPositions = new HashMap<>();

    // ---- groupes ----

    int groupCount() {
        return groups.size();
    }

    /**
     * Le groupe à cette position, ou {@code null} hors de la liste.
     */
    @Nullable
    modelGroup groupAt(int position) {
        return position >= 0 && position < groups.size() ? (modelGroup) groups.get(position).item : null;
    }

    /**
     * Un instantané de la liste, que l'on peut garder : la liste elle-même change.
     */
    @NonNull
    List<Row> groupRows() {
        return Collections.unmodifiableList(new ArrayList<>(groups));
    }

    /**
     * La position du groupe, ou -1 quand il n'est pas dans la liste.
     */
    int indexOfGroup(@Nullable String idGroup) {
        return indexOfGroup("", idGroup);
    }

    /** The position of the group of that server ({@code ""}: the main server), or -1. */
    int indexOfGroup(@NonNull String server, @Nullable String idGroup) {
        if (idGroup == null) return -1;
        final Integer position = groupPositions.get(keyOf(server, idGroup));
        return position != null ? position : -1;
    }

    /** A group's key in the list: its id for the main server, its server and its id for a favourite. */
    @NonNull
    private static String keyOf(@NonNull String server, @NonNull String idGroup) {
        return InstanceKey.of(server, idGroup);
    }

    /**
     * Insère d'un bloc les groupes que la liste n'a pas. Les groupes se comparent par identifiant : le
     * flux réémet des groupes déjà reçus, et un lot peut se répéter lui-même. Un groupe absent ou sans
     * identifiant n'entre pas.
     *
     * @param atStart insérer avant les groupes présents plutôt qu'après
     * @return la plage insérée, ou {@code null} quand rien n'est nouveau
     */
    @Nullable
    Range insertGroups(@NonNull List<modelGroup> toAdd, boolean atStart) {
        return insertGroups("", toAdd, atStart);
    }

    /** The same for the groups of one server ({@code ""}: the main server). */
    @Nullable
    Range insertGroups(@NonNull String server, @NonNull List<modelGroup> toAdd, boolean atStart) {
        final Set<String> present = new HashSet<>(groupPositions.keySet());
        final ArrayList<Row> fresh = new ArrayList<>();
        for (modelGroup group : toAdd) {
            if (group != null && group.getIdGroup() != null && present.add(keyOf(server, group.getIdGroup()))) {
                fresh.add(new Row(group, 0, server));
            }
        }
        if (fresh.isEmpty()) return null;

        final int start = atStart ? 0 : groups.size();
        groups.addAll(start, fresh);
        reindexGroups();
        return new Range(start, fresh.size());
    }

    /**
     * Remplace le groupe de même identifiant, et passe sa ligne à la révision suivante : elle est
     * redessinée même si l'objet est resté le même.
     *
     * @return sa position, ou -1 quand la liste ne le contient pas
     */
    int replaceGroup(@NonNull modelGroup group) {
        final int index = indexOfGroup(group.getIdGroup());
        if (index >= 0) groups.set(index, groups.get(index).revised(group));
        return index;
    }

    /**
     * Passe la ligne du groupe à la révision suivante : le groupe a changé sur place, elle est
     * redessinée.
     *
     * @return sa position, ou -1 quand la liste ne le contient pas
     */
    int touchGroup(@Nullable String idGroup) {
        final int index = indexOfGroup(idGroup);
        if (index >= 0) groups.set(index, groups.get(index).revised(groups.get(index).item));
        return index;
    }

    /**
     * Passe toutes les lignes à la révision suivante : ce dont elles dépendent a changé pour chacune (le
     * réglage des contenus signalés).
     */
    void touchAll() {
        for (int i = 0; i < groups.size(); i++) groups.set(i, groups.get(i).revised(groups.get(i).item));
        for (int i = 0; i < requests.size(); i++) requests.set(i, requests.get(i).revised(requests.get(i).item));
    }

    /**
     * Retire le groupe de cet identifiant.
     *
     * @return la position qu'il occupait, ou -1 quand la liste ne le contenait pas
     */
    int removeGroup(@Nullable String idGroup) {
        return removeGroup("", idGroup);
    }

    /** Removes the group of that server; its former position, or -1. */
    int removeGroup(@NonNull String server, @Nullable String idGroup) {
        final int index = indexOfGroup(server, idGroup);
        if (index < 0) return -1;
        groups.remove(index);
        reindexGroups();
        return index;
    }

    /**
     * Combien de groupes de la liste sont signalés.
     */
    int reportedCount() {
        int reported = 0;
        for (Row row : groups) {
            if (((modelGroup) row.item).isReported()) reported++;
        }
        return reported;
    }

    private void reindexGroups() {
        groupPositions.clear();
        for (int i = 0; i < groups.size(); i++) {
            final Row row = groups.get(i);
            groupPositions.put(keyOf(row.server, ((modelGroup) row.item).getIdGroup()), i);
        }
    }

    // ---- demandes ----

    int requestCount() {
        return requests.size();
    }

    /**
     * La demande à cette position, ou {@code null} hors de la liste.
     */
    @Nullable
    modelRequestGroup requestAt(int position) {
        return position >= 0 && position < requests.size() ? (modelRequestGroup) requests.get(position).item : null;
    }

    /**
     * Un instantané de la liste, que l'on peut garder : la liste elle-même change.
     */
    @NonNull
    List<Row> requestRows() {
        return Collections.unmodifiableList(new ArrayList<>(requests));
    }

    /**
     * La position de la demande, ou -1 quand elle n'est pas dans la liste. Une demande est la même
     * qu'une autre quand elles visent le même groupe et viennent du même utilisateur.
     */
    int indexOfRequest(@NonNull modelRequestGroup request) {
        return indexOfRequest("", request);
    }

    /** The position of the request of that server ({@code ""}: the main server), or -1. */
    int indexOfRequest(@NonNull String server, @NonNull modelRequestGroup request) {
        final Integer position = requestPositions.get(keyOf(server, request));
        return position != null ? position : -1;
    }

    /**
     * Insère d'un bloc les demandes que la liste n'a pas, une seule fois chacune.
     *
     * @param atStart insérer avant les demandes présentes plutôt qu'après
     * @return la plage insérée, ou {@code null} quand rien n'est nouveau
     */
    @Nullable
    Range insertRequests(@NonNull List<modelRequestGroup> toAdd, boolean atStart) {
        return insertRequests("", toAdd, atStart);
    }

    /**
     * The same for the requests of one server ({@code ""}: the main server): a favourite's requests share the tab
     * (owner, 2026-11-17: one path for every server).
     */
    @Nullable
    Range insertRequests(@NonNull String server, @NonNull List<modelRequestGroup> toAdd, boolean atStart) {
        final Set<String> present = new HashSet<>(requestPositions.keySet());
        final ArrayList<Row> fresh = new ArrayList<>();
        for (modelRequestGroup request : toAdd) {
            if (request != null && present.add(keyOf(server, request))) fresh.add(new Row(request, 0, server));
        }
        if (fresh.isEmpty()) return null;

        final int start = atStart ? 0 : requests.size();
        requests.addAll(start, fresh);
        reindexRequests();
        return new Range(start, fresh.size());
    }

    /**
     * Remplace la demande du même groupe et du même utilisateur, et passe sa ligne à la révision
     * suivante : elle est redessinée même si l'objet est resté le même.
     *
     * @return sa position, ou -1 quand la liste ne la contient pas
     */
    int replaceRequest(@NonNull modelRequestGroup request) {
        return replaceRequest("", request);
    }

    /** The same for a request of that server. */
    int replaceRequest(@NonNull String server, @NonNull modelRequestGroup request) {
        final int index = indexOfRequest(server, request);
        if (index >= 0) requests.set(index, requests.get(index).revised(request));
        return index;
    }

    /**
     * Retire les demandes qui visaient ce groupe, de n'importe quel utilisateur : le groupe n'existe plus.
     *
     * @return le nombre de demandes retirées
     */
    int removeRequestsOfGroup(@Nullable String idGroup) {
        return removeRequestsOfGroup("", idGroup);
    }

    /** The same for the requests to a group of one server ({@code ""}: the main server; its events touch its rows). */
    int removeRequestsOfGroup(@NonNull String server, @Nullable String idGroup) {
        if (idGroup == null) return 0;
        final int before = requests.size();
        requests.removeIf(row -> row.server.equals(server) && idGroup.equals(((modelRequestGroup) row.item).getIdGroup()));
        final int removed = before - requests.size();
        if (removed > 0) reindexRequests();
        return removed;
    }

    private void reindexRequests() {
        requestPositions.clear();
        for (int i = 0; i < requests.size(); i++) {
            requestPositions.put(keyOf(requests.get(i).server, (modelRequestGroup) requests.get(i).item), i);
        }
    }

    /**
     * Vrai quand les deux demandes visent le même groupe et viennent du même utilisateur.
     */
    static boolean sameRequest(@NonNull modelRequestGroup a, @NonNull modelRequestGroup b) {
        return a == b || keyOf("", a).equals(keyOf("", b));
    }

    /**
     * Le couple (groupe, demandeur) d'une demande. Un identifiant absent vaut un identifiant vide, comme
     * pour un modèle neuf.
     */
    @NonNull
    private static String keyOf(@NonNull String server, @NonNull modelRequestGroup request) {
        final String idGroup = request.getIdGroup() != null ? request.getIdGroup() : "";
        final String idUser = request.getIdUserRequest() != null ? request.getIdUserRequest() : "";
        return InstanceKey.of(server, idGroup + '\n' + idUser);
    }
}
