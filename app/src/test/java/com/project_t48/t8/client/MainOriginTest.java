package com.project_t48.t8.client;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The public address of the main server, read on its card, against the address typed in the settings. */
public class MainOriginTest {

    @Test
    public void aCardIsAboutTheAddressItWasReadFor() {
        final MainOrigin.Read read = new MainOrigin.Read("https://alias.example.org/", "https://hif.example.org", "", 1);
        assertTrue(read.of("https://alias.example.org"));
        assertFalse("another address typed since: read again", read.of("https://other.example.org"));
    }

    @Test
    public void theSettingsSayThePublicAddressOnlyWhenItDiffers() {
        assertFalse("not read yet", MainOrigin.differs(null, "https://alias.example.org"));
        assertFalse("no public address set by the server", MainOrigin.differs(
                new MainOrigin.Read("https://alias.example.org", "", "", 1), "https://alias.example.org"));
        assertFalse("the same address", MainOrigin.differs(
                new MainOrigin.Read("https://hif.example.org", "https://hif.example.org", "", 1),
                "https://hif.example.org/"));
        assertTrue("an alias typed", MainOrigin.differs(
                new MainOrigin.Read("https://alias.example.org", "https://hif.example.org", "", 1),
                "https://alias.example.org"));
    }
}
