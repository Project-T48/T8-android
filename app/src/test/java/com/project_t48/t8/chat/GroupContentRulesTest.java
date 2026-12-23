package com.project_t48.t8.chat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.R;
import com.projectt48.T6.enums.enumGroupContent;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.modelGroup;

import org.junit.Test;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;

/** The content restriction of a group as T8 applies it before sending (HiF APRES-TESTS.md §3). */
public class GroupContentRulesTest {

    private static modelGroup forbidding(enumGroupContent... kinds) {
        final modelGroup group = new modelGroup();
        group.setForbiddenContent(kinds.length == 0 ? EnumSet.noneOf(enumGroupContent.class) : EnumSet.of(kinds[0], kinds));
        return group;
    }

    @Test
    public void aGroupNotKnownYetOrWithoutRestrictionAllowsEverything() {
        assertTrue(GroupContentRules.allows(null, enumGroupContent.video));
        assertTrue(GroupContentRules.allows(forbidding(), enumGroupContent.link));
        assertNull(GroupContentRules.refusedText(forbidding(), "see https://example.org"));
    }

    @Test
    public void textIsRefusedWhereTextIsForbiddenButAMediaAloneIsNot() {
        final modelGroup group = forbidding(enumGroupContent.text);
        assertEquals(enumGroupContent.text, GroupContentRules.refusedText(group, "hello"));
        assertNull(GroupContentRules.refusedText(group, ""));
        assertNull(GroupContentRules.refusedText(group, "   "));
    }

    @Test
    public void onlyATextHoldingALinkIsRefusedWhereLinksAreForbidden() {
        final modelGroup group = forbidding(enumGroupContent.link);
        assertEquals(enumGroupContent.link, GroupContentRules.refusedText(group, "www.example.org"));
        assertNull(GroupContentRules.refusedText(group, "example.org is a name, not a link"));
    }

    @Test
    public void mediaFollowTheirKind() {
        final modelGroup group = forbidding(enumGroupContent.video);
        assertTrue(GroupContentRules.allowsMedia(group, enumRefMedia.simpleImage));
        assertFalse(GroupContentRules.allowsMedia(group, enumRefMedia.simpleVideo));
        assertEquals(enumGroupContent.sound, GroupContentRules.of(enumRefMedia.simpleSound));
        assertTrue(GroupContentRules.allowsMedia(group, null));
    }

    @Test
    public void eachRefusalHasItsSentenceAndHiFReasonsAreRecognised() {
        assertEquals(R.string.group_content_forbidden_link, GroupContentRules.refusal(enumGroupContent.link));
        assertEquals(R.string.group_content_forbidden_other, GroupContentRules.refusal(enumGroupContent.survey));
        assertEquals(R.string.group_content_forbidden_text, GroupContentRules.refusalOf("forbidden_text"));
        assertEquals(R.string.group_content_forbidden_link, GroupContentRules.refusalOf("forbidden_link"));
        assertEquals("a conversation only read", R.string.conversation_locked_refused,
                GroupContentRules.refusalOf("conversationLocked"));
        assertEquals(0, GroupContentRules.refusalOf("sql"));
        assertEquals(0, GroupContentRules.refusalOf(null));
    }

    @Test
    public void theFormForbidsTheUntickedBoxes() {
        final Map<enumGroupContent, Boolean> boxes = new EnumMap<>(enumGroupContent.class);
        for (enumGroupContent kind : enumGroupContent.values()) boxes.put(kind, true);
        boxes.put(enumGroupContent.link, false);
        boxes.put(enumGroupContent.video, false);

        final EnumSet<enumGroupContent> forbidden = GroupContentRules.forbiddenFrom(boxes);
        assertEquals(EnumSet.of(enumGroupContent.video, enumGroupContent.link), forbidden);
        assertFalse(GroupContentRules.forbidsEverything(forbidden));
        assertTrue(GroupContentRules.forbidsEverything(EnumSet.allOf(enumGroupContent.class)));
    }
}
