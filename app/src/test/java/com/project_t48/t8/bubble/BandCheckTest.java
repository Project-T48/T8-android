package com.project_t48.t8.bubble;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Owner, 2026-12-06: the band of the first opened bubble showed no group until the keyboard or a message changed the
 * sizes; and a group's picture must leave the bubble's Backdrop when it does not come.
 */
public class BandCheckTest {

    private static String source(String... path) throws Exception {
        return Files.readString(Paths.get("src", "main", "java", "com", "project_t48", "t8").resolve(String.join("/", path)));
    }

    @Test
    public void aBandWithGroupsButNoPillOrNoHeightIsShownEmpty() {
        assertTrue("no pill laid out", BandCheck.shownEmpty(3, 120, 16, 900, 0));
        assertTrue("no taller than its paddings", BandCheck.shownEmpty(3, 16, 16, 900, 3));
        assertTrue("no width", BandCheck.shownEmpty(3, 120, 16, 0, 3));
        assertFalse(BandCheck.shownEmpty(3, 120, 16, 900, 3));
        assertFalse("no group: nothing to show", BandCheck.shownEmpty(0, 16, 16, 900, 0));
    }

    @Test
    public void bothBandsLoseTheirFadeAndTheBandShownIsCheckedAfterOpening() throws Exception {
        final String bubble = source("bubble", "bubbleMainChat.java");
        assertTrue(bubble.contains("BandCheck.dress(recyclerview);"));
        assertTrue(bubble.contains("BandCheck.dress(tabsView);"));
        assertTrue(bubble.indexOf("BandCheck.afterOpening(") > bubble.indexOf("private void ExpanseView()"));
    }

    @Test
    public void theGroupPictureCoversThePanelAndAMissingOneLeavesTheBackdrop() throws Exception {
        final String bubble = source("bubble", "bubbleMainChat.java");
        // owner, 2026-12-06: the picture of the group covers the whole panel, on purpose
        assertTrue(bubble.contains("ChatController.create(context, bubbleRoot.findViewById(R.id.LinearViewService), session)"));
        final String download = source("appelReseau", "callDownloadImageUrl.java");
        final int failed = download.indexOf("public void onFailed(");
        assertTrue(download.indexOf("keepEmpty();", failed) > failed);
    }
}
