package com.project_t48.t8.session;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import com.projectt48.T6.model.modelKeyGroupUser;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Defect D13: the keys received for one registration join those kept instead of replacing them all.
 */
public class GroupKeysTest {

    private static modelKeyGroupUser key(String idGroup, String messageKey) {
        final modelKeyGroupUser key = new modelKeyGroupUser();
        key.setIdGroup(idGroup);
        key.setMessageKey(messageKey);
        return key;
    }

    private static List<String> groups(List<modelKeyGroupUser> keys) {
        final List<String> ids = new ArrayList<>();
        for (modelKeyGroupUser key : keys) ids.add(key.getIdGroup());
        return ids;
    }

    @Test
    public void registeringOneMoreGroupKeepsTheOtherKeys() {
        final modelKeyGroupUser first = key("A", "a1");
        final GroupKeys.Merge merge = GroupKeys.merged(List.of(first), List.of(key("B", "b1")));

        assertEquals(Arrays.asList("A", "B"), groups(merge.keys()));
        assertSame(first, merge.keys().get(0));
        assertEquals(1, merge.received());
        assertEquals(0, merge.replaced());
        assertEquals(1, merge.added());
    }

    @Test
    public void aKeyReplacesTheOneOfTheSameGroupInPlace() {
        final GroupKeys.Merge merge = GroupKeys.merged(List.of(key("A", "a1"), key("B", "b1")),
                List.of(key("A", "a2")));

        assertEquals(Arrays.asList("A", "B"), groups(merge.keys()));
        assertEquals("a2", merge.keys().get(0).getMessageKey());
        assertEquals(1, merge.replaced());
        assertEquals(0, merge.added());
    }

    @Test
    public void nothingKeptTakesTheAnswer() {
        final GroupKeys.Merge merge = GroupKeys.merged(null, List.of(key("A", "a1"), key("B", "b1")));

        assertEquals(Arrays.asList("A", "B"), groups(merge.keys()));
        assertEquals(2, merge.added());
    }

    @Test
    public void keysWithoutAGroupAreDropped() {
        final List<modelKeyGroupUser> kept = new ArrayList<>(Arrays.asList(key(null, "x"), null, key("A", "a1")));
        final List<modelKeyGroupUser> received = new ArrayList<>(Arrays.asList(null, key(null, "y"), key("B", "b1")));
        final GroupKeys.Merge merge = GroupKeys.merged(kept, received);

        assertEquals(Arrays.asList("A", "B"), groups(merge.keys()));
        assertEquals(1, merge.received());
    }

    @Test
    public void theLastKeyOfAGroupInTheAnswerWins() {
        final GroupKeys.Merge merge = GroupKeys.merged(List.of(), List.of(key("A", "a1"), key("A", "a2")));

        assertEquals(1, merge.keys().size());
        assertEquals("a2", merge.keys().get(0).getMessageKey());
        assertEquals(1, merge.received());
        assertEquals(1, merge.added());
    }

    @Test
    public void anEmptyAnswerKeepsEverything() {
        final GroupKeys.Merge merge = GroupKeys.merged(List.of(key("A", "a1")), null);

        assertEquals(Arrays.asList("A"), groups(merge.keys()));
        assertEquals(0, merge.received());
    }
}
