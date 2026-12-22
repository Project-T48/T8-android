package com.project_t48.t8.session;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;

import androidx.annotation.Nullable;

import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelReportedUser;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;
import com.projectt48.T7.chat.GroupRegistry;
import com.projectt48.T7.chat.OstracismRegistry;
import com.project_t48.t8.chat.ChatState;

/**
 * The session: its pieces fit together, {@code isGroupReady} requires the common key, and {@code clear} empties
 * everything that comes from the account — it is what separates one account from the next on sign-out.
 */
public class ChatSessionTest {

    /**
     * An avatar cache that counts its emptyings; the image itself cannot be made on the JVM.
     */
    private static final class FakeAvatarCache implements AvatarCache {
        int clears = 0;

        @Nullable
        @Override
        public Bitmap get(@Nullable String idUser) {
            return null;
        }

        @Override
        public void put(@Nullable String idUser, @Nullable Bitmap avatar) {
        }

        @Override
        public void remove(@Nullable String idUser) {
        }

        @Override
        public void clear() {
            clears++;
        }
    }

    private final StreamState stream = new StreamState();
    private final FakeUserDirectory users = new FakeUserDirectory();
    private final GroupRegistry groups = GroupRegistry.create();
    private final FakeAvatarCache avatars = new FakeAvatarCache();
    private final OstracismRegistry reports = OstracismRegistry.create(ChatState.clock());
    private final Set<String> commonKeys = new HashSet<>();
    private final ChatSession session =
            new ChatSession(stream, users, groups, avatars, reports, commonKeys::contains);

    private static modelGroup group(String idGroup) {
        final modelGroup group = new modelGroup();
        group.setIdGroup(idGroup);
        return group;
    }

    @Test
    public void laSessionDonneSesMorceaux() {
        assertEquals(users, session.users());
        assertEquals(groups, session.groups());
        assertEquals(avatars, session.avatars());
        assertEquals(reports, session.reports());
    }

    @Test
    public void leFluxEstFermeAuDepartEtLEtatSeLitDeLaSession() {
        assertFalse(session.isStreamOpen());
        session.setStreamOpen(true);
        assertTrue(session.isStreamOpen());
        assertTrue(stream.isOpen());
    }

    @Test
    public void unGroupeEstPretQuandIlEstConnecteEtSaCleCommuneConnue() {
        assertFalse(session.isGroupReady("a"));

        groups.put(group("a"));
        assertFalse("connecté mais sans clé commune", session.isGroupReady("a"));

        commonKeys.add("a");
        assertTrue(session.isGroupReady("a"));

        commonKeys.add("b");
        assertFalse("une clé sans groupe connecté", session.isGroupReady("b"));
        assertFalse(session.isGroupReady(null));
    }

    @Test
    public void clearVideProfilsGroupesAvatarsEtSignalements() {
        users.add("alice", "Alice");
        groups.put(group("a"));
        final modelReportedUser report = new modelReportedUser();
        report.setIdUserReported("alice");
        report.setNumberReport(4);
        // banished for good, as HiF decided it
        report.setBanLevel(4);
        report.setBannedUntil(modelReportedUser.FOREVER);
        reports.put(report);
        assertTrue(reports.isSuspended("alice"));

        session.clear();

        assertNull(users.peek("alice"));
        assertEquals(1, users.clears);
        assertFalse(groups.isConnected("a"));
        assertEquals(1, avatars.clears);
        assertFalse(reports.isSuspended("alice"));
    }

    @Test
    public void clearLaisseLeFluxCommeIlEtait() {
        session.setStreamOpen(true);
        session.clear();
        assertTrue("c'est la fermeture du flux qui le baisse", session.isStreamOpen());
    }
}
