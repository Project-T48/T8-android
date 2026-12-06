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

    @Test
    public void theOwnIdentifiersWithoutTheAbsentOnes() {
        assertEquals(List.of("a", "b"), MeshInvitees.mine("a", null, " ", "b"));
        assertEquals(List.of(), MeshInvitees.mine((String[]) null));
    }
}
