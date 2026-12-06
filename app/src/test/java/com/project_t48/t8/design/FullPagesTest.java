package com.project_t48.t8.design;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Paths;

/**
 * Bugs of 2026-12-06 (owner): « le système d'information users n'utilise pas une page complète » and « la 1ère bubble
 * n'indique pas les groupes », both put right by the next action.
 */
public class FullPagesTest {

    @Test
    public void aPageNotAsWideAsTheListIsFound() {
        assertEquals("half as wide", 360, FullPages.wrongPage(720, new int[]{360, 720}));
        assertEquals(-1, FullPages.wrongPage(720, new int[]{720, 720}));
        assertEquals("not laid out yet", -1, FullPages.wrongPage(720, new int[]{0}));
        assertEquals(-1, FullPages.wrongPage(720, new int[0]));
    }

    @Test
    public void thePagesAreBuiltAgainAsChangingPageDoesAndNeverInALoop() throws Exception {
        final String text = Files.readString(Paths.get("src", "main", "java", "com", "project_t48", "t8", "design",
                "FullPages.java"));
        assertTrue(text.contains("pager.setAdapter(null);"));
        assertTrue(text.contains("pager.setCurrentItem(shown, false);"));
        assertTrue(text.contains("rebuilds[0] >= MAX_REBUILDS"));
        assertTrue("checked after every layout of the window", text.contains("addOnGlobalLayoutListener(check)"));
    }

    @Test
    public void theOpenedBubbleReadsItsGroupsAgain() throws Exception {
        final String text = Files.readString(Paths.get("src", "main", "java", "com", "project_t48", "t8", "bubble",
                "bubbleMainChat.java"));
        final int open = text.indexOf("private void ExpanseView()");
        assertTrue(text.indexOf("for (Pane pane : panes.values()) pane.tabs.refresh();", open) > open);
    }
}
