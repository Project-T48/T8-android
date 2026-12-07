package com.project_t48.t8.mesh;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

/** Owner, 2026-12-07: two accounts of the same name must be told apart everywhere in the ephemeral groups. */
public class MeshPeopleTest {

    private static final String CLEO = "hif13nda6qski55fnzxc42r2oa2gfsf2jzezovisbhcsc2365qxsvwtq";

    @Test
    public void aNameIsFollowedByTheStartOfItsIdentifier() {
        assertEquals("Cleo · hif13nda6q…", MeshPeople.label("Cleo", CLEO));
    }

    @Test
    public void anUnknownNameShowsTheStartOfTheIdentifierAlone() {
        assertEquals("hif13nda6q…", MeshPeople.label(CLEO, CLEO));
        assertEquals("hif13nda6q…", MeshPeople.label(null, CLEO));
        assertEquals("hif13nda6q…", MeshPeople.label(" ", CLEO));
        assertEquals("short", MeshPeople.label(null, "short"));
        assertEquals("?", MeshPeople.label("Cleo", null).substring(MeshPeople.label("Cleo", null).length() - 1));
    }

    @Test
    public void theHoursLeftAreRoundedUp() {
        final long hour = 3_600_000L;
        assertEquals(24, MeshPeople.hoursLeft(0, 24 * hour));
        assertEquals(1, MeshPeople.hoursLeft(0, 1));
        assertEquals(2, MeshPeople.hoursLeft(0, hour + 1));
        assertEquals(0, MeshPeople.hoursLeft(5, 5));
        assertEquals(0, MeshPeople.hoursLeft(5, 0));
    }
}
