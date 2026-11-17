package com.project_t48.t8.instances;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** The identity a HiF gives itself: what a list shows of it, and when it changed. */
public class InstanceProfilesTest {

    @Test
    public void aListShowsTheNameOrElseTheHost() {
        assertEquals("Hif des Alpes", InstanceProfiles.titleOf("Hif des Alpes", "hif-a.example.org"));
        assertEquals("hif-a.example.org", InstanceProfiles.titleOf("", "hif-a.example.org"));
        assertEquals("hif-a.example.org", InstanceProfiles.titleOf("  ", "hif-a.example.org"));
    }

    @Test
    public void anIdentityChangesWithItsNameItsDescriptionOrItsLogo() {
        final InstanceProfiles.Known one = new InstanceProfiles.Known(" Alpes ", "Montagne", "https://a/instanceLogo?v=1");
        assertEquals("Alpes", one.name());
        assertEquals(one, new InstanceProfiles.Known("Alpes", "Montagne", "https://a/instanceLogo?v=1"));
        assertNotEquals(one, new InstanceProfiles.Known("Alpes", "Montagne", "https://a/instanceLogo?v=2"));
        assertNotEquals(one, new InstanceProfiles.Known("Alpes", "Mer", "https://a/instanceLogo?v=1"));
        assertTrue(new InstanceProfiles.Known(null, null, null).isEmpty());
        assertFalse(one.isEmpty());
    }

    @Test
    public void outsideTheApplicationNothingIsKnown() {
        assertEquals("", InstanceProfiles.name("https://hif-a.example.org"));
        assertEquals("hif-a.example.org", InstanceIdentityView.title("https://hif-a.example.org"));
    }
}
