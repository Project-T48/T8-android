package com.project_t48.t8.chat;

import static com.projectt48.T6.enums.enumWs.notificationMessageWs;
import static com.projectt48.T6.enums.enumWs.presCallMessageWs;
import static com.projectt48.T6.enums.enumWs.removePresCallMessageWs;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.projectt48.T6.enums.enumWs;
import com.projectt48.T6.model.modelMessageGroup;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Les règles de la liste des messages d'un groupe, sans rien d'Android : ce qui entre, ce qui remplace
 * quoi, ce qui sort. L'adaptateur de la liste n'a plus qu'à annoncer à RecyclerView ce que la liste
 * dit avoir changé.
 *
 * <h2>La liste</h2>
 * Elle appartient au groupe (le flux, le service et l'écran la lisent et y écrivent), pas à cette classe :
 * chaque fonction reçoit la liste, la prend sous son verrou comme les autres écrivains, et rend la liste
 * des {@link Change} que RecyclerView doit apprendre, dans l'ordre. Un message est une ligne ; une ligne
 * {@code null} est la ligne d'attente d'un rechargement, en tête.
 *
 * <h2>La présence d'appel</h2>
 * Un membre qui tape annonce « il écrit » : une ligne {@code presCallMessageWs} sans texte, qui porte
 * l'identifiant du message à venir. A line belongs to its message, not to its author (defect D9 of the tests of
 * 2026-11-24: one account on two devices had one line for both, each device stepped on the other). Then, for the
 * same author and the same id:
 * <ul>
 *   <li>son message définitif ({@code notificationMessageWs}) prend la place de la ligne — même nombre de
 *       lignes, c'est une mise à jour et non une insertion (AD-51) ;</li>
 *   <li>sa fin de saisie ({@code removePresCallMessageWs}) la retire ; sans ligne affichée, elle ne
 *       s'affiche pas ;</li>
 *   <li>a repeated announcement adds nothing: it only keeps the line alive (the author repeats it while typing);</li>
 *   <li>tout autre message s'ajoute, la ligne reste (AD-50) : l'ancien code le jetait ;</li>
 *   <li>a line not announced again for {@link #TYPING_MAX_AGE_MS} goes away by itself ({@link #expireTyping}): the
 *       end of typing may never come (application killed, stream cut).</li>
 * </ul>
 */
public final class MessageListModel {

    private MessageListModel() {
    }

    /**
     * Ce que RecyclerView doit apprendre d'une modification de la liste.
     */
    public static final class Change {

        public enum Kind {
            /**
             * {@code count} lignes sont apparues à partir de {@code position}.
             */
            INSERTED,
            /**
             * Le message qui était à {@code position} n'y est plus. Les lignes qui le suivaient sont à
             * redessiner : leur avatar dépend du message précédent.
             */
            REMOVED,
            /**
             * La ligne d'attente d'un rechargement, à {@code position}, n'y est plus. Les messages qui la
             * suivaient n'avaient pas de message précédent et n'en ont pas davantage.
             */
            WAIT_ROW_REMOVED,
            /**
             * La ligne à {@code position} montre un autre contenu, ou dépend d'un voisin qui a changé.
             */
            CHANGED,
            /**
             * Le message à {@code position} est le même, avec des points ou un texte plus récents (reprise du flux) :
             * seuls son compteur et son texte se réécrivent. Redessinée en entier, une ligne à média refaisait ses
             * lecteurs, et la vidéo qu'on regardait s'arrêtait à chaque reconnexion.
             */
            REFRESHED
        }

        public final Kind kind;
        public final int position;
        public final int count;

        private Change(@NonNull Kind kind, int position, int count) {
            this.kind = kind;
            this.position = position;
            this.count = count;
        }

        static Change inserted(int position, int count) {
            return new Change(Kind.INSERTED, position, count);
        }

        static Change removed(int position) {
            return new Change(Kind.REMOVED, position, 1);
        }

        static Change waitRowRemoved(int position) {
            return new Change(Kind.WAIT_ROW_REMOVED, position, 1);
        }

        static Change changed(int position) {
            return new Change(Kind.CHANGED, position, 1);
        }

        static Change refreshed(int position) {
            return new Change(Kind.REFRESHED, position, 1);
        }

        @Override
        public boolean equals(Object other) {
            if (!(other instanceof Change that)) return false;
            return kind == that.kind && position == that.position && count == that.count;
        }

        @Override
        public int hashCode() {
            return Objects.hash(kind, position, count);
        }

        @NonNull
        @Override
        public String toString() {
            return kind + "(" + position + (count != 1 ? ", " + count : "") + ")";
        }
    }

    // ---- lectures ----

    /**
     * Le message à cette position. {@code null} pour la ligne d'attente et pour une position hors de la
     * liste : celle-ci raccourcit sous le verrou d'un autre fil, et la position peut lui avoir survécu
     * (AD-55).
     */
    @Nullable
    public static modelMessageGroup itemAt(@NonNull List<modelMessageGroup> list, int position) {
        synchronized (list) {
            return position >= 0 && position < list.size() ? list.get(position) : null;
        }
    }

    /**
     * La position du message, ou -1 quand la liste ne le contient pas (AD-54).
     */
    public static int indexOf(@NonNull List<modelMessageGroup> list, @Nullable String idMessage) {
        if (idMessage == null) return -1;
        synchronized (list) {
            for (int i = 0; i < list.size(); i++) {
                // la ligne d'attente d'un rechargement est un null dans la liste
                final modelMessageGroup message = list.get(i);
                if (message != null && idMessage.equals(message.getIdMessage())) return i;
            }
        }
        return -1;
    }

    /** True while the list shows at least one "is typing" line. */
    public static boolean hasTyping(@NonNull List<modelMessageGroup> list) {
        synchronized (list) {
            for (modelMessageGroup row : list) {
                if (row != null && row.getTagMessage() == presCallMessageWs) return true;
            }
            return false;
        }
    }

    // ---- écritures ----

    /**
     * Ajoute des messages chargés : les anciens en tête ({@code reverseOrder}), ou à la suite. La ligne
     * d'attente du rechargement disparaît avec l'arrivée de ce qu'elle attendait, et un message déjà dans
     * la liste n'y entre pas une seconde fois — le flux réémet après une reconnexion, et le serveur rend
     * tous les messages du groupe. Un message sans identifiant entre toujours.
     */
    @NonNull
    public static List<Change> addAll(@NonNull List<modelMessageGroup> list,
                                      @NonNull List<modelMessageGroup> incoming, boolean reverseOrder) {
        final List<Change> changes = new ArrayList<>();
        synchronized (list) {
            dropWaitRows(list, changes);

            final Set<String> known = new HashSet<>();
            for (modelMessageGroup message : list) {
                if (message != null && message.getIdMessage() != null) known.add(message.getIdMessage());
            }
            final List<modelMessageGroup> fresh = new ArrayList<>();
            for (modelMessageGroup message : incoming) {
                if (message == null) continue;
                if (message.getIdMessage() == null || known.add(message.getIdMessage())) fresh.add(message);
            }
            if (fresh.isEmpty()) return changes;
            // dans l'ordre de leur date : le serveur rendait ses lignes sans ordre, et un message récent
            // pouvait s'afficher au milieu des anciens. Le tri est stable : à date égale, l'ordre reçu reste
            fresh.sort(java.util.Comparator.comparingLong(modelMessageGroup::getDate));

            // toute la plage est annoncée : une seule insertion annoncée pour N éléments ajoutés
            // laissait RecyclerView avec N - 1 éléments de retard
            final int start = reverseOrder ? 0 : list.size();
            list.addAll(start, fresh);
            changes.add(Change.inserted(start, fresh.size()));
        }
        return changes;
    }

    /**
     * Remet à jour la liste du groupe affiché avec ce que le serveur en dit après une reprise du flux :
     * les messages arrivés pendant la coupure s'ajoutent à la suite, dans l'ordre de leur date, et les
     * messages déjà affichés prennent ce que le serveur sait de plus récent.
     *
     * <p>Pendant la coupure, le client n'a reçu aucune trame — un message, un vote, une modification —
     * et le serveur ne rejoue rien. Le groupe affiché est donc relu en entier, comme le serveur le
     * rend ({@code selectMessageOneGroup}), puis fusionné :
     * <ul>
     *   <li>un message inconnu entre à la suite, sans doublon ; le serveur ne range pas ses lignes, elles
     *       sont triées par date ici ;</li>
     *   <li>pour un message connu, les points ne baissent jamais (un vote est définitif), les
     *       modifications ne reculent pas (la liste du serveur n'est reprise que si elle est plus longue),
     *       et un vote de l'appelant, une fois donné, le reste ;</li>
     *   <li>la ligne d'attente d'un rechargement disparaît, comme pour {@link #addAll} ; une ligne « il
     *       écrit » dont le message définitif est dans la réponse est retirée — l'auteur a fini pendant la
     *       coupure —, les autres restent et un message de même identifiant qu'elles n'est pas pris pour
     *       un message affiché.</li>
     * </ul>
     * Un message supprimé pendant la coupure n'est pas retiré : la suppression est annoncée par le flux, et
     * la liste du serveur ne dit pas à elle seule si une ligne locale est un envoi en cours.
     *
     * @return d'abord les lignes redessinées, puis l'insertion à la suite : les positions des premières ne
     * bougent pas
     */
    @NonNull
    public static List<Change> resume(@NonNull List<modelMessageGroup> list,
                                      @NonNull List<modelMessageGroup> received) {
        final List<Change> changes = new ArrayList<>();
        synchronized (list) {
            dropWaitRows(list, changes);

            final Set<String> receivedIds = new HashSet<>();
            for (modelMessageGroup message : received) {
                if (message != null && message.getIdMessage() != null) receivedIds.add(message.getIdMessage());
            }
            // du dernier au premier : retirer une ligne ne décale que celles qui la suivent
            for (int i = list.size() - 1; i >= 0; i--) {
                final modelMessageGroup row = list.get(i);
                if (row != null && row.getTagMessage() == presCallMessageWs && receivedIds.contains(row.getIdMessage())) {
                    list.remove(i);
                    changes.add(Change.removed(i));
                }
            }

            final Map<String, Integer> positions = new HashMap<>();
            for (int i = 0; i < list.size(); i++) {
                final modelMessageGroup row = list.get(i);
                if (row != null && row.getIdMessage() != null && row.getTagMessage() != presCallMessageWs) {
                    positions.putIfAbsent(row.getIdMessage(), i);
                }
            }

            final List<modelMessageGroup> fresh = new ArrayList<>();
            final Set<String> seen = new HashSet<>();
            for (modelMessageGroup message : received) {
                if (message == null) continue;
                final String id = message.getIdMessage();
                if (id == null) {
                    fresh.add(message);
                    continue;
                }
                final Integer position = positions.get(id);
                if (position == null) {
                    if (seen.add(id)) fresh.add(message);
                } else if (refreshKnown(list.get(position), message)) {
                    changes.add(Change.refreshed(position));
                }
            }

            if (!fresh.isEmpty()) {
                fresh.sort(java.util.Comparator.comparingLong(modelMessageGroup::getDate));
                final int start = list.size();
                list.addAll(fresh);
                changes.add(Change.inserted(start, fresh.size()));
            }
        }
        return changes;
    }

    /**
     * Reprend du message du serveur ce qui ne peut que progresser. Vrai si le message affiché a changé.
     */
    private static boolean refreshKnown(@NonNull modelMessageGroup shown, @NonNull modelMessageGroup server) {
        boolean changed = false;
        if (server.getPoints() > shown.getPoints()) {
            shown.setPoints(server.getPoints());
            changed = true;
        }
        if (server.isUserVoted() && !shown.isUserVoted()) {
            shown.setUserVoted(true);
            changed = true;
        }
        final int known = shown.getUpdates() == null ? 0 : shown.getUpdates().size();
        final int latest = server.getUpdates() == null ? 0 : server.getUpdates().size();
        if (latest > known) {
            shown.setUpdates(new ArrayList<>(server.getUpdates()));
            changed = true;
        }
        return changed;
    }

    /**
     * Range un message arrivé du flux, en tête ({@code reverseOrder}) ou à la suite. Voir la présence
     * d'appel dans la description de la classe.
     */
    @NonNull
    public static List<Change> insert(@NonNull List<modelMessageGroup> list, @NonNull modelMessageGroup message,
                                      boolean reverseOrder) {
        return insert(list, message, reverseOrder, System.currentTimeMillis());
    }

    /** {@link #insert(List, modelMessageGroup, boolean)} at a given time, for the age of the "is typing" lines. */
    @NonNull
    static List<Change> insert(@NonNull List<modelMessageGroup> list, @NonNull modelMessageGroup message,
                               boolean reverseOrder, long now) {
        final enumWs tag = message.getTagMessage();
        final List<Change> changes = new ArrayList<>();
        synchronized (list) {
            // un message déjà affiché ne revient pas une seconde fois (écho du serveur, reconnexion du flux)
            if (isShown(list, message.getIdMessage())) return changes;

            // sans étiquette, un message n'est ni un indicateur ni sa fin : il ne cherche aucune ligne
            final int presCall = tag != null ? typingRow(list, message.getIdUser(), message.getIdMessage()) : -1;

            if (presCall >= 0) {
                switch (tag) {
                    case notificationMessageWs -> {
                        // la ligne de saisie devient le message : même nombre de lignes, c'est une mise à jour
                        list.set(presCall, message);
                        changes.add(Change.changed(presCall));
                        typingHeard.remove(typingKey(message));
                    }
                    case removePresCallMessageWs -> {
                        list.remove(presCall);
                        changes.add(Change.removed(presCall));
                        typingHeard.remove(typingKey(message));
                    }
                    // the line is there: the repeat only keeps it alive
                    case presCallMessageWs -> heard(typingKey(message), now);
                    default -> append(list, message, reverseOrder, changes);
                }
            } else if (tag != removePresCallMessageWs) {
                // une fin de saisie sans indicateur affiché n'a rien à retirer et ne s'affiche pas
                append(list, message, reverseOrder, changes);
                if (tag == presCallMessageWs) heard(typingKey(message), now);
            }
        }
        return changes;
    }

    /**
     * Retire les lignes « il écrit » de cet auteur : il a quitté le groupe ou le flux, sa fin de saisie ne viendra
     * pas. All of them: an account on two devices may have two (D9).
     */
    @NonNull
    public static List<Change> removePresence(@NonNull List<modelMessageGroup> list, @NonNull String idUser) {
        final List<Change> changes = new ArrayList<>();
        synchronized (list) {
            // de la fin vers le début : chaque retrait décale les positions qui le suivent
            for (int i = list.size() - 1; i >= 0; i--) {
                final modelMessageGroup row = list.get(i);
                if (row != null && row.getTagMessage() == presCallMessageWs && idUser.equals(row.getIdUser())) {
                    list.remove(i);
                    changes.add(Change.removed(i));
                    typingHeard.remove(typingKey(row));
                }
            }
        }
        return changes;
    }

    /**
     * The longest an "is typing" line stays without being announced again (owner, 2026-11-24: one minute). The author
     * repeats the announcement every {@code TypingPresence.REFRESH_MS} while typing.
     */
    public static final long TYPING_MAX_AGE_MS = 60_000;

    /** When each "is typing" line was last announced, by author and id; bounded by {@link #heard}. */
    private static final Map<String, Long> typingHeard = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * Removes the "is typing" lines not announced again for {@link #TYPING_MAX_AGE_MS} (defect D8: the end of typing
     * may never come). A line whose announcement this process did not hear (shown before) counts from now.
     */
    @NonNull
    public static List<Change> expireTyping(@NonNull List<modelMessageGroup> list, long now) {
        final List<Change> changes = new ArrayList<>();
        synchronized (list) {
            for (int i = list.size() - 1; i >= 0; i--) {
                final modelMessageGroup row = list.get(i);
                if (row == null || row.getTagMessage() != presCallMessageWs) continue;
                final String key = typingKey(row);
                final Long last = typingHeard.putIfAbsent(key, now);
                if (last != null && now - last >= TYPING_MAX_AGE_MS) {
                    list.remove(i);
                    changes.add(Change.removed(i));
                    typingHeard.remove(key);
                }
            }
        }
        return changes;
    }

    private static void heard(@NonNull String key, long now) {
        typingHeard.put(key, now);
        // the lines of a list nobody shows any more are never expired there: their times go after a while
        if (typingHeard.size() > 256) typingHeard.values().removeIf(last -> now - last > 10 * TYPING_MAX_AGE_MS);
    }

    @NonNull
    private static String typingKey(@NonNull modelMessageGroup row) {
        return row.getIdUser() + "\n" + row.getIdMessage();
    }

    /**
     * Retire le message de cet identifiant : son auteur l'a supprimé. Rien ne le remplace.
     *
     * <p>Seul un vrai message est retiré : la ligne « il écrit » porte l'identifiant du message à venir, et
     * l'événement de suppression ne la concerne pas. Le retrait d'un identifiant que la liste ne contient
     * pas (message plus ancien que ce qui est chargé, groupe jamais ouvert) ne change rien.
     */
    @NonNull
    public static List<Change> removeMessage(@NonNull List<modelMessageGroup> list, @Nullable String idMessage) {
        final List<Change> changes = new ArrayList<>();
        if (idMessage == null) return changes;
        synchronized (list) {
            // de la fin vers le début : chaque retrait décale les positions qui le suivent
            for (int i = list.size() - 1; i >= 0; i--) {
                final modelMessageGroup row = list.get(i);
                if (row != null && row.getTagMessage() != presCallMessageWs && idMessage.equals(row.getIdMessage())) {
                    list.remove(i);
                    changes.add(Change.removed(i));
                }
            }
        }
        return changes;
    }

    /**
     * Déclare obsolète le message de cet identifiant, s'il ne l'est pas déjà : sa durée d'affichage est
     * écoulée. Ne touche à aucun autre état de la liste — en particulier pas à l'attente d'un rechargement
     * (AD-61).
     */
    @NonNull
    public static List<Change> markObsolete(@NonNull List<modelMessageGroup> list, @Nullable String idMessage) {
        final List<Change> changes = new ArrayList<>();
        if (idMessage == null) return changes;
        synchronized (list) {
            for (int i = 0; i < list.size(); i++) {
                final modelMessageGroup message = list.get(i);
                if (message != null && idMessage.equals(message.getIdMessage()) && !message.isObsolete()) {
                    message.setObsolete(true);
                    changes.add(Change.changed(i));
                    break;
                }
            }
        }
        return changes;
    }

    /**
     * Pose la ligne d'attente d'un rechargement en tête. Une seule ligne, même si le défilement redemande
     * un chargement avant la fin du premier.
     */
    @NonNull
    public static List<Change> addWaitRow(@NonNull List<modelMessageGroup> list) {
        synchronized (list) {
            if (!list.isEmpty() && list.get(0) == null) return Collections.emptyList();
            list.add(0, null);
            return Collections.singletonList(Change.inserted(0, 1));
        }
    }

    /**
     * Retire la ligne d'attente. Elle n'était retirée nulle part : le {@code null} posé par
     * {@link #addWaitRow} restait dans la liste partagée du groupe, où chaque parcours le rencontrait.
     * {@link #addAll} la retire quand les messages arrivent ; ceci couvre l'échec du chargement.
     */
    @NonNull
    public static List<Change> removeWaitRow(@NonNull List<modelMessageGroup> list) {
        final List<Change> changes = new ArrayList<>();
        synchronized (list) {
            dropWaitRows(list, changes);
        }
        return changes;
    }

    // ---- aides ----

    /**
     * The position of the "is typing" line of this message by this author, or -1 (D9: a line belongs to its message;
     * the author must match, so that nobody removes or replaces the line of someone else). À appeler sous le verrou
     * de la liste.
     */
    private static int typingRow(@NonNull List<modelMessageGroup> list, @Nullable String idUser,
                                 @Nullable String idMessage) {
        if (idMessage == null) return -1;
        for (int i = 0; i < list.size(); i++) {
            final modelMessageGroup row = list.get(i);
            if (row != null && row.getTagMessage() == presCallMessageWs && idMessage.equals(row.getIdMessage())
                    && Objects.equals(idUser, row.getIdUser())) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Vrai quand un vrai message de cet identifiant est déjà dans la liste. La ligne « il écrit » porte
     * l'identifiant du message à venir : elle ne compte pas, sans quoi ce message ne remplacerait jamais
     * l'indicateur.
     */
    private static boolean isShown(@NonNull List<modelMessageGroup> list, @Nullable String idMessage) {
        if (idMessage == null) return false;
        for (modelMessageGroup row : list) {
            if (row != null && row.getTagMessage() != presCallMessageWs && idMessage.equals(row.getIdMessage())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Ajoute un message, en tête ou à la suite. En tête, la ligne qui le suivait se redessine : son avatar
     * se masque selon le message précédent, et c'est maintenant lui — non la ligne qui vient d'arriver
     * (AD-63). À la suite, aucun voisin ne dépend du nouveau.
     */
    private static void append(@NonNull List<modelMessageGroup> list, @NonNull modelMessageGroup message,
                               boolean reverseOrder, @NonNull List<Change> changes) {
        if (reverseOrder) {
            list.add(0, message);
            changes.add(Change.inserted(0, 1));
            if (list.size() > 1) changes.add(Change.changed(1));
        } else {
            list.add(message);
            changes.add(Change.inserted(list.size() - 1, 1));
        }
    }

    /**
     * Retire les lignes d'attente, de la fin vers le début.
     */
    private static void dropWaitRows(@NonNull List<modelMessageGroup> list, @NonNull List<Change> changes) {
        for (int i = list.size() - 1; i >= 0; i--) {
            if (list.get(i) == null) {
                list.remove(i);
                changes.add(Change.waitRowRemoved(i));
            }
        }
    }
}
