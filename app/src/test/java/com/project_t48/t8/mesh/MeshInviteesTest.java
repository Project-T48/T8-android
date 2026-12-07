package com.project_t48.t8.mesh;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class MeshInviteesTest {

    /** Owner, 2026-12-06: the phone's own account was offered on the sheet « Inviter ». */
    @Test
    public void neverTheOwnAccountNorAMember() {
        final List<String> known = Arrays.asList("me", "alice", null, "", "bob", "alice", "carol");
        final List<String> members = List.of("carol");
        assertEquals(List.of("alice", "bob"), MeshInvitees.of(known, members, MeshInvitees.mine("me", null)));
    }

    /** Owner, 2026-12-06 again: his second account « Alex De Jong » looked like his own. */
    @Test
    public void anotherAccountOfTheSameNameShowsTheStartOfItsIdentifier() {
        final java.util.function.BinaryOperator<String> words = (name, id) -> name + " · autre compte (" + id + ")";
        assertEquals("Alex De Jong · autre compte (hif1jjo6m7…)", MeshInvitees.label("Alex De Jong",
                "hif1jjo6m7lrswgczyi6u5d2txvr3kfwskdgzlx73pobztsmy2legvsa", List.of("alex de jong "), words));
        assertEquals("Ana", MeshInvitees.label("Ana", "hif1pp26z4prt6", List.of("Alex De Jong"), words));
        assertEquals("Bob · autre compte (b1)", MeshInvitees.label("Bob", "b1", Arrays.asList(null, "Bob"), words));
    }

    @Test
    public void theOwnIdentifiersWithoutTheAbsentOnes() {
        assertEquals(List.of("a", "b"), MeshInvitees.mine("a", null, " ", "b"));
        assertEquals(List.of(), MeshInvitees.mine((String[]) null));
        // the Vigil's identifier and the main account's are one on the main server: once
        assertEquals(List.of("a"), MeshInvitees.mine("a", "a", null));
    }
}
