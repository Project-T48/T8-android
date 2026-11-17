package com.project_t48.t8.instances;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;

import com.project_t48.t8.outbox.PendingText;

import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** The send queues of the other instances share one file, each filed under its address. */
public class InstanceOutboxesTest {

    private static final String A = "https://hif-a.example.org";
    private static final String B = "https://hif-b.example.org";

    private static PendingText text(String idMessage) {
        return new PendingText("g1", "u1", idMessage, "bonjour", 1L, false);
    }

    @Test
    public void eachInstanceReadsItsOwnTexts() {
        final Map<String, ArrayList<PendingText>> file = new HashMap<>();
        file.put(A, new ArrayList<>(List.of(text("m1"))));
        assertEquals("m1", InstanceOutboxes.textsOf(file, A).get(0).idMessage());
        assertNull(InstanceOutboxes.textsOf(file, B));
        assertNull(InstanceOutboxes.textsOf(null, A));
    }

    @Test
    public void writingOneInstanceKeepsTheOthers() {
        final Map<String, ArrayList<PendingText>> file = new HashMap<>();
        file.put(A, new ArrayList<>(List.of(text("m1"))));
        final Map<String, ArrayList<PendingText>> next = InstanceOutboxes.withTexts(file, B, List.of(text("m2")));
        assertEquals(2, next.size());
        assertEquals("m1", next.get(A).get(0).idMessage());
        assertEquals("m2", next.get(B).get(0).idMessage());
        assertEquals("the file read is not changed", 1, file.size());
    }

    @Test
    public void anInstanceWithoutTextIsLeftOut() {
        final Map<String, ArrayList<PendingText>> file = new HashMap<>();
        file.put(A, new ArrayList<>(List.of(text("m1"))));
        final Map<String, ArrayList<PendingText>> next = InstanceOutboxes.withTexts(file, A, List.of());
        assertFalse(next.containsKey(A));
        assertEquals(0, InstanceOutboxes.withTexts(null, A, List.of()).size());
    }
}
