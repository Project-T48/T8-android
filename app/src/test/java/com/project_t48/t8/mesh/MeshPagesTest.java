package com.project_t48.t8.mesh;

import static org.junit.Assert.assertEquals;

import com.project_t48.t8.mesh.MeshPages.Page;

import org.junit.Test;

import java.util.List;

/** Owner, 2026-12-08: the ephemeral section in pages, « Groupe » or « Créer » (« Pastille masquée »). */
public class MeshPagesTest {

    @Test
    public void groupAndCreateNeverShowTogether() {
        assertEquals(List.of(Page.GROUP, Page.REQUESTS, Page.SETTINGS), MeshPages.pills(true));
        assertEquals(List.of(Page.CREATE, Page.REQUESTS, Page.SETTINGS), MeshPages.pills(false));
    }

    @Test
    public void theSectionOpensOnTheGroupElseTheInvitationsElseCreate() {
        assertEquals(Page.GROUP, MeshPages.target(null, null, true, 3));
        assertEquals(Page.REQUESTS, MeshPages.target(null, null, false, 1));
        assertEquals(Page.CREATE, MeshPages.target(null, null, false, 0));
    }

    @Test
    public void thePageAskedOrShownIsKept() {
        assertEquals(Page.REQUESTS, MeshPages.target(Page.REQUESTS, null, true, 0));
        assertEquals(Page.SETTINGS, MeshPages.target(null, Page.SETTINGS, false, 2));
        assertEquals("asked wins over shown", Page.SETTINGS, MeshPages.target(Page.SETTINGS, Page.REQUESTS, false, 0));
    }

    @Test
    public void groupAndCreateTakeEachOthersPlace() {
        assertEquals("the group made or joined", Page.GROUP, MeshPages.target(null, Page.CREATE, true, 0));
        assertEquals("the group left, even with invitations", Page.CREATE,
                MeshPages.target(null, Page.GROUP, false, 2));
        assertEquals("« + » while a group is held", Page.GROUP, MeshPages.target(Page.CREATE, null, true, 0));
        assertEquals("a notification of a group gone", Page.CREATE, MeshPages.target(Page.GROUP, null, false, 0));
    }
}
