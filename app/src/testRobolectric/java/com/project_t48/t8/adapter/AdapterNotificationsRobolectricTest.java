package com.project_t48.t8.adapter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.app.Application;

import androidx.recyclerview.widget.RecyclerView;

import com.project_t48.t8.model.modelNotificationWs;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;

import java.util.ArrayList;
import java.util.List;

/**
 * Ce que les listes de notifications et d'étiquettes ANNONCENT à RecyclerView : des insertions et des retraits
 * exacts, jamais « tout a changé ». Les tests sur la JVM ordinaire ne peuvent pas l'observer (l'Observable
 * d'Android y est un stub) ; ici ce sont les vraies classes. La logique des plages est déjà prouvée dans
 * {@code ListChangesTest} : ceci vérifie que les adaptateurs la branchent.
 *
 * <p>Ne tourne qu'avec {@code -Probolectric} (voir app/build.gradle). L'application du manifeste n'est pas
 * démarrée : {@code T8Context} fait du travail que ces listes n'exigent pas.
 */
@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34, application = Application.class)
public class AdapterNotificationsRobolectricTest {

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

    private static modelNotificationWs notification(String text) {
        final modelNotificationWs notification = new modelNotificationWs();
        notification.setNotificationText(text);
        return notification;
    }

    // ---- adapterNotificationWs : le contexte et la session ne servent qu'à lier une ligne, aucune n'est liée ici

    @Test
    public void uneNotificationQuiArriveEstInsereeEnBas() {
        final adapterNotificationWs adapter = new adapterNotificationWs(null, null);
        watch(adapter);

        adapter.add(notification("un"));
        adapter.add(notification("deux"));

        assertEquals(List.of("inserted 0+1", "inserted 1+1"), events);
        assertEquals(2, adapter.getItemCount());
    }

    @Test
    public void uneListeQuiArriveEstUneSeulePlageInseree() {
        final adapterNotificationWs adapter = new adapterNotificationWs(null, null);
        adapter.add(notification("un"));
        watch(adapter);

        adapter.add(List.of(notification("deux"), notification("trois"), notification("quatre")));
        adapter.add(List.of());

        assertEquals(List.of("inserted 1+3"), events);
        assertEquals(4, adapter.getItemCount());
    }

    @Test
    public void retirerUneNotificationAnnonceSonRangEtUneAbsenteNeDitRien() {
        final adapterNotificationWs adapter = new adapterNotificationWs(null, null);
        final modelNotificationWs two = notification("deux");
        adapter.add(notification("un"));
        adapter.add(two);
        adapter.add(notification("trois"));
        watch(adapter);

        adapter.remove(two);
        adapter.remove(notification("absente"));

        assertEquals(List.of("removed 1+1"), events);
        assertEquals("trois", adapter.getItem(1).getNotificationText());
    }

    @Test
    public void retirerPlusieursNotificationsAnnonceLesPlagesDeLaDerniereALaPremiere() {
        final adapterNotificationWs adapter = new adapterNotificationWs(null, null);
        final modelNotificationWs a = notification("a");
        final modelNotificationWs b = notification("b");
        final modelNotificationWs c = notification("c");
        final modelNotificationWs d = notification("d");
        final modelNotificationWs e = notification("e");
        adapter.add(List.of(a, b, c, d, e));
        watch(adapter);

        adapter.remove(List.of(b, d, e));

        assertEquals(List.of("removed 3+2", "removed 1+1"), events);
        assertEquals(2, adapter.getItemCount());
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
        final adapterNotificationWs notifications = new adapterNotificationWs(null, null);
        final adapterGroupTag tags = new adapterGroupTag();
        watch(notifications);
        watch(tags);

        notifications.add(notification("un"));
        notifications.remove(notification("absente"));
        tags.add("a");
        tags.removeByList(new ArrayList<>());

        assertTrue(events.toString(), events.stream().noneMatch("changed"::equals));
    }
}
