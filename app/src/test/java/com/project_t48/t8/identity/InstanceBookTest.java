package com.project_t48.t8.identity;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.junit.Test;

import java.net.URI;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The instances visited and the points last read on each (owner, 2026-11-16). */
public class InstanceBookTest {

    /** A file in memory; {@code null} until something is written. */
    private static final class Memory implements InstanceBook.Store {
        List<KnownInstance> saved;
        int writes;

        @Nullable
        @Override
        public List<KnownInstance> load() {
            return saved == null ? null : new ArrayList<>(saved);
        }

        @Override
        public void save(@NonNull List<KnownInstance> instances) {
            saved = new ArrayList<>(instances);
            writes++;
        }
    }

    /** « host[:port] », as the app reads an address. */
    private static String authority(String server) {
        try {
            return URI.create(server).getRawAuthority();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private final Memory memory = new Memory();
    private final InstanceBook book = new InstanceBook(memory, InstanceBookTest::authority);

    private static KnownInstance visit(String server, Double points, long seenAt) {
        return new KnownInstance(server, "fp", points, "esZ6eR29", seenAt);
    }

    @Test
    public void noFileMeansNoInstance() {
        assertTrue(book.list().isEmpty());
    }

    @Test
    public void aNewVisitReplacesTheLastOneToTheSameServerWhateverWayItsAddressIsWritten() {
        book.record(visit("https://b.example:8443/", 12.5, 1));
        book.record(visit("https://B.example:8443", 40.0, 2));
        final List<KnownInstance> instances = book.list();
        assertEquals(1, instances.size());
        assertEquals(Double.valueOf(40.0), instances.get(0).points());
        assertEquals(2, instances.get(0).seenAt());
    }

    @Test
    public void pointsThatCouldNotBeReadStayUnknown() {
        book.record(visit("https://b.example", null, 1));
        assertNull(book.list().get(0).points());
    }

    @Test
    public void theInstancesComeByAddress() {
        book.record(visit("https://c.example", 1.0, 1));
        book.record(visit("https://a.example", 2.0, 2));
        book.record(visit("https://b.example", 3.0, 3));
        final List<String> servers = new ArrayList<>();
        for (KnownInstance instance : book.list()) servers.add(instance.server());
        assertEquals(Arrays.asList("https://a.example", "https://b.example", "https://c.example"), servers);
    }

    @Test
    public void removingForgetsOnlyThatServer() {
        book.record(visit("https://a.example", 2.0, 1));
        book.record(visit("https://b.example", 3.0, 2));
        book.remove("https://A.example/");
        assertEquals(1, book.list().size());
        assertEquals("https://b.example", book.list().get(0).server());
    }

    @Test
    public void removingAServerNotInTheListWritesNothing() {
        book.record(visit("https://a.example", 2.0, 1));
        final int writes = memory.writes;
        book.remove("https://z.example");
        assertEquals(writes, memory.writes);
    }

    @Test
    public void anEntryWithoutAddressIsLeftOut() {
        memory.saved = new ArrayList<>(Arrays.asList(visit("", 1.0, 1), null, visit("https://a.example", 2.0, 2)));
        assertEquals(1, book.list().size());
    }
}
