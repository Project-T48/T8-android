package com.project_t48.t8.mesh;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.model.mesh.modelMeshMessage;

import org.junit.Test;

public class MeshNoticeTest {

    private static final long NOW = 1_000_000_000L;

    private static modelMeshMessage text(String group, long iat) {
        return new modelMeshMessage(group, "bob", 1, modelMeshMessage.TEXT, "salut", iat);
    }

    /** Owner, 2026-12-06: the ephemeral group's texts never reached the channel « Messages ». */
    @Test
    public void aFreshTextOfAGroupNotOnScreenIsTold() {
        assertTrue(MeshNotice.tells(text("g", NOW - 1_000), NOW, null));
        assertTrue(MeshNotice.tells(text("g", NOW - 1_000), NOW, "other"));
        // another phone's clock a little ahead
        assertTrue(MeshNotice.tells(text("g", NOW + 30_000), NOW, null));
    }

    @Test
    public void notTheGroupOnScreenNorTheHistoryCaughtUpNorAName() {
        assertFalse(MeshNotice.tells(text("g", NOW), NOW, "g"));
        assertFalse(MeshNotice.tells(text("g", NOW - MeshNotice.FRESH_MS - 1), NOW, null));
        assertFalse(MeshNotice.tells(new modelMeshMessage("g", "bob", 2, modelMeshMessage.NAME, "Nom", NOW), NOW, null));
        assertFalse("an edit stays silent", MeshNotice.tells(new modelMeshMessage("g", "bob", 3, "edit",
                "{\"seq\":1,\"text\":\"x\"}", NOW), NOW, null));
    }

    /** Owner, 2026-12-13: « médias notifiés ». */
    @Test
    public void aPhotoOrASoundIsToldLikeAText() {
        final String photo = "{\"type\":\"image\",\"mime\":\"image/jpeg\",\"size\":10,\"sha256\":\"x\"}";
        assertTrue(MeshNotice.tells(new modelMeshMessage("g", "bob", 4, "media", photo, NOW), NOW, null));
        assertFalse("not on the screen showing it", MeshNotice.tells(
                new modelMeshMessage("g", "bob", 4, "media", photo, NOW), NOW, "g"));
        assertFalse("an unreadable media is no news", MeshNotice.tells(
                new modelMeshMessage("g", "bob", 5, "media", "?", NOW), NOW, null));
    }
}
