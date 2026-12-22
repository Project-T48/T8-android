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
 * What the label list ANNOUNCES to RecyclerView: exact insertions and removals, never « everything changed ». The
 * tests on the ordinary JVM cannot observe it (Android's Observable is a stub there); here these are the real
 * classes. The logic of the ranges is already proven in {@code ListChangesTest}: this checks that the adapter plugs
 * it in. The bubble's notification list, also tested here before, is deleted (interface v2, part 5: HiF BULLE-V2.md
 * C7).
 *
 * <p>Only runs with {@code -Probolectric} (see app/build.gradle). The manifest's application is not started: {@code
 * T8Context} does work these lists do not require.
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

    // ---- adapterGroupTag: its modifications go through runOnUiThread, which runs at once on the main thread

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
