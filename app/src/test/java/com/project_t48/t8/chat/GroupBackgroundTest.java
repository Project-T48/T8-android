package com.project_t48.t8.chat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.media.MediaFailure;

import org.junit.Test;

/**
 * The background of a group not defined is not read: T7 would answer its « missing » image, which became the
 * background of the conversation (BUGS-2026-12-01.md §2).
 */
public class GroupBackgroundTest {

    @Test
    public void nothingRecordedIsNotABackground() {
        assertFalse(GroupBackground.defined(null));
        assertFalse(GroupBackground.defined(""));
        assertFalse(GroupBackground.defined("   "));
        assertFalse(GroupBackground.defined("/"));
        assertFalse(GroupBackground.defined("./.."));
    }

    @Test
    public void aBareFolderIsNotABackground() {
        assertFalse(GroupBackground.defined("/RessourceUser/"));
        assertFalse(GroupBackground.defined("RessourceDefaultT8"));
        assertFalse(GroupBackground.defined("/RessourceDefaultT8/"));
    }

    @Test
    public void theMissingImageItselfIsNotABackground() {
        assertFalse(GroupBackground.defined("/RessourceDefaultT8/media_image-404.png"));
    }

    @Test
    public void aRecordedPictureIsOne() {
        assertTrue(GroupBackground.defined("/RessourceUser/u1/group/g1/background.jpg"));
        assertTrue(GroupBackground.defined("u1/group/g1/background.jpg"));
        assertTrue(GroupBackground.defined("\\RessourceUser\\u1\\background.jpg"));
    }

    @Test
    public void theDefaultBackgroundOfANewGroupLeavesTheBackdrop() {
        // T7 records it for a group created without a picture (GroupActions.DEFAULT_BACKGROUND): owner, 2026-12-06
        assertFalse(GroupBackground.defined("/RessourceDefaultT8/default_group_img.jpg"));
        assertFalse(GroupBackground.defined("RessourceDefaultT8\\default_group_img.jpg"));
        assertFalse(GroupBackground.defined("/RessourceDefaultT8/any_other_default.png"));
    }

    @Test
    public void aPictureForAnotherGroupOrAnotherPathIsDropped() {
        assertEquals(GroupBackground.key("g1", "/a.jpg"), GroupBackground.key("g1", "/a.jpg"));
        assertNotEquals(GroupBackground.key("g1", "/a.jpg"), GroupBackground.key("g2", "/a.jpg"));
        assertNotEquals(GroupBackground.key("g1", "/a.jpg"), GroupBackground.key("g1", "/b.jpg"));
        assertEquals(GroupBackground.key(null, null), GroupBackground.key("", ""));
    }

    @Test
    public void everyFailureHasItsWordsForTheLog() {
        for (MediaFailure failure : MediaFailure.values()) {
            assertFalse(GroupBackground.failure(failure).isBlank());
        }
    }
}
