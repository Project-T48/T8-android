package com.project_t48.t8.settings;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.projectt48.T7.records.serverCard;

import org.junit.Test;

/** What the master-server screen shows of a server card (APRES-TESTS.md §7). */
public class MasterServerCardTest {

    private static final String TYPED = "https://hif.example.org/";

    @Test
    public void aServerUnderTheTypedAddressShowsItsHostAndFingerprint() {
        final MasterServerCard shown = MasterServerCard.of(
                new serverCard("hif-1", "https://HIF.example.org", "ABCDEFGHIJKL"), TYPED);
        assertEquals("hif.example.org", shown.name());
        assertEquals("ABCD EFGH IJKL", shown.fingerprint());
        assertTrue(shown.hasKey());
        assertFalse(shown.originDiffers());
    }

    @Test
    public void aServerWithoutPublicAddressIsNamedAfterTheTypedHost() {
        final MasterServerCard shown = MasterServerCard.of(new serverCard("hif-1", "", "ABCD"), TYPED);
        assertEquals("hif.example.org", shown.name());
        assertFalse(shown.originDiffers());
        assertEquals("", shown.origin());
    }

    @Test
    public void aServerIntroducingItselfUnderAnotherHostIsFlagged() {
        final MasterServerCard shown = MasterServerCard.of(
                new serverCard("hif-1", "https://other.example.net", "ABCD"), TYPED);
        assertEquals("other.example.net", shown.name());
        assertTrue(shown.originDiffers());
        assertEquals("https://other.example.net", shown.origin());
    }

    @Test
    public void aServerWithoutKeyCannotBePinned() {
        final MasterServerCard shown = MasterServerCard.of(new serverCard("hif-1", "", null), TYPED);
        assertFalse(shown.hasKey());
        assertEquals("", shown.fingerprint());
    }

    @Test
    public void theDefaultPortIsIgnoredAndAnotherOneKept() {
        assertEquals("hif.example.org", MasterServerCard.hostOf("https://hif.example.org:443/"));
        assertEquals("hif.example.org:8443", MasterServerCard.hostOf("https://hif.example.org:8443/"));
        assertTrue(MasterServerCard.of(new serverCard("hif-1", "https://hif.example.org:8443", "ABCD"), TYPED)
                .originDiffers());
    }
}
