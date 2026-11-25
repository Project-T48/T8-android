package com.project_t48.t8.adapter;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.enumClass.enumRefKeyCommon;

import org.junit.Test;

/** The tabs read page by page (defect D14 of the tests of 2026-11-25). */
public class GroupTypePagesTest {

    @Test
    public void onlyTheThreeTypeTabsArePaged() {
        assertTrue(GroupTypePages.paged(enumRefKeyCommon.Public));
        assertTrue(GroupTypePages.paged(enumRefKeyCommon.Protected));
        assertTrue(GroupTypePages.paged(enumRefKeyCommon.Private));
        assertFalse(GroupTypePages.paged(enumRefKeyCommon.Suivi));
        assertFalse(GroupTypePages.paged(enumRefKeyCommon.RequestPrivateGroup));
        assertFalse(GroupTypePages.paged(null));
    }
}
