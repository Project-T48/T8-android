package com.project_t48.t8.session;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Les groupes connectés — ceux auxquels le flux est inscrit — et, par eux, les messages de chacun.
 *
 * <h2>Accès concurrents</h2>
 * Les groupes sont lus et modifiés depuis le flux, les services et l'affichage. La table est
 * synchronisée (elle garde les clés nulles que les appelants lui ont toujours passées) et garde
 * l'ordre d'arrivée des groupes ; c'est toujours la même instance, de sorte qu'une référence obtenue
 * plus tôt ne devient jamais périmée. Un parcours se fait sur une copie ({@link #snapshot()}) : un
 * parcours direct d'une table modifiée lève {@code ConcurrentModificationException}.
 *
 * <p>La liste des messages d'un groupe est parcourue ailleurs sous son propre verrou (les services) :
 * l'ajout s'y fait de même, sous le verrou de la liste.
 */
public final class GroupRegistry {

    @NonNull
    private final Map<String, modelGroup> groups =
            Collections.synchronizedMap(new LinkedHashMap<String, modelGroup>());

    /**
     * Une copie des groupes connectés, dans l'ordre où ils sont arrivés. Elle se fait sous le verrou
     * de la table.
     */
    @NonNull
    public ArrayList<modelGroup> snapshot() {
        return new ArrayList<>(groups.values());
    }

    /**
     * Une copie de la table, groupes et identifiants, dans l'ordre d'arrivée. Elle se fait sous le
     * verrou de la table.
     */
    @NonNull
    public Map<String, modelGroup> snapshotMap() {
        synchronized (groups) {
            return new LinkedHashMap<>(groups);
        }
    }

    /**
     * Le groupe est-il connecté ?
     */
    public boolean isConnected(@Nullable String idGroup) {
        return groups.containsKey(idGroup);
    }

    /**
     * Le groupe connecté de cet identifiant, ou {@code null}.
     */
    @Nullable
    public modelGroup get(@Nullable String idGroup) {
        return groups.get(idGroup);
    }

    /**
     * Ajoute le groupe, ou remplace celui de même identifiant.
     */
    public void put(@NonNull modelGroup group) {
        groups.put(group.getIdGroup(), group);
    }

    public void remove(@Nullable String idGroup) {
        groups.remove(idGroup);
    }

    /**
     * Remplace le contenu de la table par celui de {@code replacement}, sans changer d'instance.
     */
    public void replaceAll(@Nullable Map<String, modelGroup> replacement) {
        if (replacement == groups) return;
        // la copie se fait avant de vider : si replacement dérive de la table, il n'est plus vide
        final Map<String, modelGroup> copy = replacement != null
                ? new LinkedHashMap<>(replacement) : new LinkedHashMap<String, modelGroup>();
        synchronized (groups) {
            groups.clear();
            groups.putAll(copy);
        }
    }

    /**
     * La table elle-même, pour ceux qui la tenaient avant ce registre. Un parcours doit se faire sous
     * son verrou ; préférer {@link #snapshot()}, {@link #get} et {@link #isConnected}.
     *
     * @deprecated retiré avec {@code modelCommonWs}
     */
    @Deprecated
    @NonNull
    public Map<String, modelGroup> live() {
        return groups;
    }

    /**
     * Les messages du groupe connecté, ou {@code null} s'il ne l'est pas ou n'a pas de liste. La liste
     * est la vraie : le flux, les services et l'affichage la modifient ensemble.
     */
    @Nullable
    public ArrayList<modelMessageGroup> messages(@Nullable String idGroup) {
        final modelGroup group = groups.get(idGroup);
        if (group != null && group.getInfoMessage() != null
                && group.getInfoMessage().getMessageGroups() != null) {

            return group.getInfoMessage().getMessageGroups();
        } else {
            return null;
        }
    }

    /**
     * Ajoute un message à la liste du groupe, en tête ou en queue. Sans effet si le groupe n'a pas de
     * liste.
     */
    public void addMessage(@Nullable String idGroup, boolean first, @NonNull modelMessageGroup message) {
        final ArrayList<modelMessageGroup> messages = messages(idGroup);
        if (messages == null) return;

        // la liste est parcourue ailleurs sous son propre verrou (serviceGroup)
        synchronized (messages) {
            if (first) messages.add(0, message);
            else messages.add(message);
        }
    }

    /**
     * Ajoute des messages à la liste du groupe, en tête ou en queue. Sans effet si le groupe n'a pas
     * de liste.
     */
    public void addMessages(@Nullable String idGroup, boolean first, @NonNull ArrayList<modelMessageGroup> added) {
        final ArrayList<modelMessageGroup> messages = messages(idGroup);
        if (messages == null) return;

        synchronized (messages) {
            if (first) messages.addAll(0, added);
            else messages.addAll(added);
        }
    }

    /**
     * Oublie tous les groupes, avec leurs messages : la session change de compte.
     */
    public void clear() {
        groups.clear();
    }
}
