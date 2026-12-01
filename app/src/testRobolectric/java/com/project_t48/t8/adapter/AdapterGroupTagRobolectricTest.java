package com.project_t48.t8.adapter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import androidx.recyclerview.widget.RecyclerView;


import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/**
 * Ce que la liste d'étiquettes ANNONCE à RecyclerView : des insertions et des retraits
 * exacts, jamais « tout a changé ». Les tests sur la JVM ordinaire ne peuvent pas l'observer (l'Observable
 * d'Android y est un stub) ; ici ce sont les vraies classes. La logique des plages est déjà prouvée dans
 * {@code ListChangesTest} : ceci vérifie que l'adaptateur la branche. La liste de notifications de la bulle, testée
 * ici aussi, est supprimée (interface v2, partie 5 : HiF BULLE-V2.md C7).
 *
 * <p>Ne tourne qu'avec {@code -Probolectric} (voir app/build.gradle). L'application du manifeste n'est pas
 * démarrée : {@code T8Context} fait du travail que ces listes n'exigent pas.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = Application.class)
public class AdapterGroupTagRobolectricTest {

    private final List<String> events = new ArrayList<>();

    private void watch(RecyclerView.Adapter<?> adapter) {
        adapter.registerAdapterDataObserver(new RecyclerView.AdapterDataObserver() {
            @Override
            public void onChanged() {
                events.add("changed");
            }

            @Override
            public void onItemRangeInserted(int positionStart, int itemCount) {
                events.add("inserted " + positionStart + "+" + itemCount);
            }

            @Override
            public void onItemRangeRemoved(int positionStart, int itemCount) {
                events.add("removed " + positionStart + "+" + itemCount);
            }
        });
    }

    // ---- adapterGroupTag : ses modifications passent par runOnUiThread, qui s'exécute tout de suite sur le fil principal

    @Test
    public void lesEtiquettesGardeesNeSontPasRedessinees() {
        final adapterGroupTag tags = new adapterGroupTag();
        tags.addAll(new ArrayList<>(List.of("a", "x", "b", "x", "x")));
        watch(tags);

        tags.removeByList(new ArrayList<>(List.of("a", "b")));

        assertEquals(List.of("removed 3+2", "removed 1+1"), events);
        assertEquals(List.of("a", "b"), tags.getItems());
    }

    @Test
    public void toutRetirerEstUneSeulePlageEtUneListeVideNeDitRien() {
        final adapterGroupTag tags = new adapterGroupTag();
        tags.addAll(new ArrayList<>(List.of("a", "b", "c")));
        watch(tags);

        tags.removeAll();
        tags.removeAll();

        assertEquals(List.of("removed 0+3"), events);
        assertTrue(tags.getItems().isEmpty());
    }

    @Test
    public void rienNAnnonceToutChanger() {
        final adapterGroupTag tags = new adapterGroupTag();
        watch(tags);

        tags.add("a");
        tags.removeByList(new ArrayList<>());

        assertTrue(events.toString(), events.stream().noneMatch("changed"::equals));
    }
}
