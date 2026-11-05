package com.project_t48.t8.adapter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Les retraits d'une liste affichée : ce qui part de la liste, et les plages annoncées à RecyclerView. La
 * preuve est de rejouer les annonces sur une copie de l'ancienne liste, comme RecyclerView les applique, et de
 * retrouver exactement la nouvelle.
 */
public class ListChangesTest {

    private static List<String> list(String... items) {
        return new ArrayList<>(Arrays.asList(items));
    }

    /** Applique les plages à une copie de l'ancienne liste, dans l'ordre où RecyclerView les reçoit. */
    private static List<String> replay(List<String> before, List<ListChanges.Range> ranges) {
        final List<String> view = new ArrayList<>(before);
        for (ListChanges.Range range : ranges) {
            view.subList(range.position(), range.position() + range.count()).clear();
        }
        return view;
    }

    @Test
    public void riensNEstRetireQuandRienNeCorrespond() {
        final List<String> list = list("a", "b");

        assertTrue(ListChanges.removeWhere(list, tag -> false).isEmpty());
        assertEquals(list("a", "b"), list);
    }

    @Test
    public void unElementIsoleEstUnePlageDUnElement() {
        final List<String> list = list("a", "b", "c");

        final List<ListChanges.Range> ranges = ListChanges.removeWhere(list, "b"::equals);

        assertEquals(List.of(new ListChanges.Range(1, 1)), ranges);
        assertEquals(list("a", "c"), list);
    }

    @Test
    public void desElementsConsecutifsFontUneSeulePlage() {
        final List<String> list = list("a", "b", "c", "d");

        final List<ListChanges.Range> ranges = ListChanges.removeWhere(list, Set.of("b", "c")::contains);

        assertEquals(List.of(new ListChanges.Range(1, 2)), ranges);
        assertEquals(list("a", "d"), list);
    }

    /** De la dernière plage à la première : annoncer la plus lointaine d'abord ne déplace pas les autres. */
    @Test
    public void lesPlagesSontRenduesDeLaDerniereALaPremiere() {
        final List<String> list = list("a", "x", "b", "x", "x", "c", "x");

        final List<ListChanges.Range> ranges = ListChanges.removeWhere(list, "x"::equals);

        assertEquals(List.of(new ListChanges.Range(6, 1), new ListChanges.Range(3, 2), new ListChanges.Range(1, 1)), ranges);
        assertEquals(list("a", "b", "c"), list);
    }

    @Test
    public void toutRetirerEstUneSeulePlage() {
        final List<String> list = list("a", "b", "c");

        assertEquals(List.of(new ListChanges.Range(0, 3)), ListChanges.removeWhere(list, tag -> true));
        assertTrue(list.isEmpty());
    }

    @Test
    public void viderUneListeRendLaPlageDeToutEtUneListeVideNeDitRien() {
        final List<String> list = list("a", "b");

        assertEquals(List.of(new ListChanges.Range(0, 2)), ListChanges.removeEverything(list));
        assertTrue(list.isEmpty());
        assertTrue(ListChanges.removeEverything(list).isEmpty());
    }

    @Test
    public void retirerLaPremiereOccurrenceLaisseLesSuivantes() {
        final List<String> list = list("a", "b", "a");

        assertEquals(new ListChanges.Range(0, 1), ListChanges.removeFirst(list, "a"));
        assertEquals(list("b", "a"), list);
    }

    @Test
    public void retirerUnAbsentNeRetireRienEtNeDitRien() {
        final List<String> list = list("a");

        assertNull(ListChanges.removeFirst(list, "z"));
        assertNull(ListChanges.removeFirst(list, null));
        assertEquals(list("a"), list);
    }

    @Test
    public void ajouterEnFinDeListeRendLaPlageAjoutee() {
        final List<String> list = list("a");

        assertEquals(new ListChanges.Range(1, 3), ListChanges.append(list, List.of("b", "c", "d")));
        assertEquals(list("a", "b", "c", "d"), list);
        assertEquals(new ListChanges.Range(0, 1), ListChanges.append(list(), java.util.Collections.singletonList("x")));
    }

    @Test
    public void ajouterRienNeDitRien() {
        final List<String> list = list("a");

        assertNull(ListChanges.append(list, List.of()));
        assertEquals(list("a"), list);
    }

    /** Une insertion puis un retrait, rejoués : RecyclerView compte comme la liste. */
    @Test
    public void unAjoutPuisUnRetraitLaissentLeBonNombreDeLignes() {
        final List<String> list = list("a", "b");
        final ListChanges.Range added = ListChanges.append(list, List.of("c", "d"));
        final List<ListChanges.Range> removed = ListChanges.removeWhere(list, "b"::equals);

        assertEquals(new ListChanges.Range(2, 2), added);
        assertEquals(List.of(new ListChanges.Range(1, 1)), removed);
        assertEquals(list("a", "c", "d"), list);
    }

    /**
     * Cent listes au hasard : rejouer les plages sur l'ancienne liste donne la nouvelle, quel que soit le motif
     * des retraits — c'est ce que RecyclerView contrôle (« Inconsistency detected » sinon).
     */
    @Test
    public void rejouerLesPlagesSurLAncienneListeDonneLaNouvelle() {
        final Random random = new Random(7);
        for (int run = 0; run < 100; run++) {
            final int size = random.nextInt(12);
            final List<String> before = new ArrayList<>();
            for (int i = 0; i < size; i++) before.add(Character.toString((char) ('a' + random.nextInt(5))));

            final Set<String> doomed = new java.util.HashSet<>();
            for (int i = 0; i < 5; i++) if (random.nextBoolean()) doomed.add(Character.toString((char) ('a' + i)));

            final List<String> after = new ArrayList<>(before);
            final List<ListChanges.Range> ranges = ListChanges.removeWhere(after, doomed::contains);

            assertEquals("run " + run + " : " + before + " sans " + doomed, after, replay(before, ranges));
            int removed = 0;
            for (ListChanges.Range range : ranges) removed += range.count();
            assertEquals(before.size() - after.size(), removed);
        }
    }
}
