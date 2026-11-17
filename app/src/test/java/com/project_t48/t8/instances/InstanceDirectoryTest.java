package com.project_t48.t8.instances;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

/** The names of the members of the other instances: per instance, asked once in a while, bounded. */
public class InstanceDirectoryTest {

    private static final String A = "https://hif-a.example.org";
    private static final String B = "https://hif-b.example.org";

    @Test
    public void aNameBelongsToItsInstanceOnly() {
        final InstanceDirectory directory = new InstanceDirectory();
        directory.put(A, "u1", "Alice");
        assertEquals("Alice", directory.name(A, "u1"));
        assertEquals("the same id on another instance is another person", "", directory.name(B, "u1"));
        assertEquals("", directory.name(A, null));
    }

    @Test
    public void theAddressIsReadAsItsOrigin() {
        final InstanceDirectory directory = new InstanceDirectory();
        directory.put(A + "/", "u1", "Alice");
        assertEquals("Alice", directory.name(A, "u1"));
    }

    @Test
    public void anEmptyNameIsNotKept() {
        final InstanceDirectory directory = new InstanceDirectory();
        directory.put(A, "u1", " ");
        directory.put(A, "u2", null);
        directory.put(A, null, "Nobody");
        assertEquals(List.of("u1", "u2"), directory.missing(A, List.of("u1", "u2")));
    }

    @Test
    public void theMissingIdsAreListedOnce() {
        final InstanceDirectory directory = new InstanceDirectory();
        directory.put(A, "u1", "Alice");
        assertEquals(List.of("u2"), directory.missing(A, Arrays.asList("u1", "u2", "u2", null, "")));
        assertEquals(List.of("u1", "u2"), directory.missing(B, List.of("u1", "u2")));
    }

    @Test
    public void anUnknownNameIsAskedAgainOnlyAfterAWhile() {
        final InstanceDirectory directory = new InstanceDirectory();
        assertEquals(List.of("u2"), directory.toAsk(A, List.of("u2"), 1_000));
        assertEquals("asked a moment ago: not again at each display", List.of(),
                directory.toAsk(A, List.of("u2"), 2_000));
        assertEquals("asked on another instance: its own", List.of("u2"), directory.toAsk(B, List.of("u2"), 2_000));
        assertEquals(List.of("u2"), directory.toAsk(A, List.of("u2"), 1_000 + InstanceDirectory.ASK_AGAIN_MS));
        directory.put(A, "u2", "Bob");
        assertEquals("known: never asked", List.of(),
                directory.toAsk(A, List.of("u2"), 10 * InstanceDirectory.ASK_AGAIN_MS));
    }

    @Test
    public void theOldestNamesAreForgottenBeyondTheBound() {
        final InstanceDirectory directory = new InstanceDirectory();
        for (int i = 0; i <= InstanceDirectory.MAX; i++) directory.put(A, "u" + i, "Name " + i);
        assertEquals("", directory.name(A, "u0"));
        assertEquals("Name " + InstanceDirectory.MAX, directory.name(A, "u" + InstanceDirectory.MAX));
    }

    @Test
    public void signingOutForgetsEverything() {
        final InstanceDirectory directory = new InstanceDirectory();
        directory.put(A, "u1", "Alice");
        directory.toAsk(A, List.of("u2"), 1_000);
        directory.clear();
        assertEquals("", directory.name(A, "u1"));
        assertEquals(List.of("u2"), directory.toAsk(A, List.of("u2"), 1_001));
    }

    @Test
    public void aMessageNotificationIsTitledByTheInstanceThenTheGroup() {
        assertEquals("hif-a.example.org · Amis", InstanceNotice.messageTitle(A, "Amis"));
        assertEquals("hif-a.example.org", InstanceNotice.messageTitle(A, null));
        assertEquals("hif-a.example.org", InstanceNotice.messageTitle(A, ""));
    }
}
