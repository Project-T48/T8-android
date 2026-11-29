package com.project_t48.t8.instances;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

/** The Limbo of the other instances share one file, each filed under its address, in T7's JSON. */
public class InstanceOutboxesTest {

    private static final String A = "https://hif-a.example.org";
    private static final String B = "https://hif-b.example.org";
    private static final String M1 = "[{\"idGroup\":\"g1\",\"idMessage\":\"m1\"}]";
    private static final String M2 = "[{\"idGroup\":\"g1\",\"idMessage\":\"m2\"}]";

    @Test
    public void eachInstanceReadsItsOwnTexts() {
        final String file = "{\"" + A + "\":" + M1 + "}";
        assertEquals(M1, InstanceOutboxes.textsOf(file, A));
        assertNull(InstanceOutboxes.textsOf(file, B));
        assertNull(InstanceOutboxes.textsOf(null, A));
        assertNull(InstanceOutboxes.textsOf("unreadable", A));
    }

    @Test
    public void writingOneInstanceKeepsTheOthers() {
        final String file = "{\"" + A + "\":" + M1 + "}";
        final String next = InstanceOutboxes.withTexts(file, B, M2);
        assertEquals(M1, InstanceOutboxes.textsOf(next, A));
        assertEquals(M2, InstanceOutboxes.textsOf(next, B));
        assertEquals("the file read is not changed", M1, InstanceOutboxes.textsOf(file, A));
    }

    @Test
    public void anInstanceWithoutTextIsLeftOut() {
        final String file = "{\"" + A + "\":" + M1 + "}";
        assertNull(InstanceOutboxes.withTexts(file, A, null));
        assertNull(InstanceOutboxes.withTexts(null, A, null));
    }
}
