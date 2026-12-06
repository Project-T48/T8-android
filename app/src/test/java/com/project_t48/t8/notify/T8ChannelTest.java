package com.project_t48.t8.notify;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.app.NotificationManager;

import com.project_t48.t8.res.TestStrings;

import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * « Cinq + permanente » (owner, 2026-12-06; HiF INTERFACE-V2-PARTIES.md §16): every sort of notification has its
 * channel, five a user may turn off plus the permanent one.
 */
public class T8ChannelTest {

    @Test
    public void cinqCanauxEtLaPermanente() {
        assertEquals(6, T8Channel.values().length);
        assertEquals(T8Channel.PRESENCE, T8Channel.of(T8Channel.Kind.STREAM));
        assertEquals("flux et bulle dans la même permanente", T8Channel.PRESENCE, T8Channel.of(T8Channel.Kind.BUBBLE));
        assertEquals(T8Channel.MESSAGES, T8Channel.of(T8Channel.Kind.INSTANCE_MESSAGE));
        assertEquals(T8Channel.MESSAGES, T8Channel.of(T8Channel.Kind.EPHEMERAL_MESSAGE));
        assertEquals(T8Channel.REQUESTS, T8Channel.of(T8Channel.Kind.GROUP_REQUEST));
        assertEquals(T8Channel.EVENTS, T8Channel.of(T8Channel.Kind.EVENT));
        assertEquals(T8Channel.SERVER, T8Channel.of(T8Channel.Kind.MAINTENANCE));
        assertEquals(T8Channel.SERVER, T8Channel.of(T8Channel.Kind.CAPACITY));
        assertEquals(T8Channel.UPLOADS, T8Channel.of(T8Channel.Kind.UPLOAD));
    }

    @Test
    public void chaqueSorteATrouveSonCanal() {
        final Set<T8Channel> reached = new HashSet<>();
        for (T8Channel.Kind kind : T8Channel.Kind.values()) reached.add(T8Channel.of(kind));
        assertEquals("aucun canal sans sorte", Set.of(T8Channel.values()), reached);
    }

    /** A retired id reused would bring back the settings the user gave the old channel, and be deleted at start. */
    @Test
    public void lesAnciensCanauxNeReviennentPas() {
        final Set<String> ids = new HashSet<>();
        for (T8Channel channel : T8Channel.values()) {
            assertTrue("id unique : " + channel.id(), ids.add(channel.id()));
            assertFalse("id d'une version précédente : " + channel.id(), T8Channel.RETIRED.contains(channel.id()));
        }
        assertEquals(List.of("t8_937", "t8_003", "t8_upload", "server_maintenance", "event_reminders", "instances",
                "t8.groups"), T8Channel.RETIRED);
    }

    @Test
    public void laPermanenteEtLesEnvoisSontSilencieux() {
        assertEquals(NotificationManager.IMPORTANCE_LOW, T8Channel.PRESENCE.importance());
        assertEquals(NotificationManager.IMPORTANCE_LOW, T8Channel.UPLOADS.importance());
        assertEquals("la maintenance se voit", NotificationManager.IMPORTANCE_HIGH, T8Channel.SERVER.importance());
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, T8Channel.MESSAGES.importance());
    }

    @Test
    public void chaqueCanalSeNommeEtSeDecrit() {
        final var texts = TestStrings.french();
        assertEquals("Présence de T8", texts.string(T8Channel.PRESENCE.label()));
        assertEquals("Messages", texts.string(T8Channel.MESSAGES.label()));
        assertEquals("Demandes et groupes", texts.string(T8Channel.REQUESTS.label()));
        assertEquals("Événements", texts.string(T8Channel.EVENTS.label()));
        assertEquals("Serveur", texts.string(T8Channel.SERVER.label()));
        assertEquals("Envois", texts.string(T8Channel.UPLOADS.label()));
        for (T8Channel channel : T8Channel.values()) {
            assertFalse(channel.name(), texts.string(channel.about()).isEmpty());
        }
    }
}
