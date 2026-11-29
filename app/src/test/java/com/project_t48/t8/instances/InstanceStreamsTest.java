package com.project_t48.t8.instances;

import com.project_t48.t8.alerts.AlertText;
import com.projectt48.T7.herald.HeraldAlert;
import com.projectt48.T6.enums.enumAlertType;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.model.modelAlert;
import com.projectt48.T6.model.modelExtraGroupUser;
import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelKeyGroupUser;
import com.projectt48.T6.model.modelKeyPrivateUser;
import com.projectt48.T6.model.modelRegisteredGroupsWs;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** What a favourite's stream holds: the groups HiF connected there and their keys, for the real-time exchange. */
public class InstanceStreamsTest {

    private static modelGroup followed(String idGroup, String idUser, enumRefActionGroupSuivi status) {
        final modelGroup group = new modelGroup();
        group.setIdGroup(idGroup);
        final modelExtraGroupUser info = new modelExtraGroupUser();
        info.setUserAndStatus(idUser, status);
        group.setInfoUser(info);
        return group;
    }

    private static modelKeyGroupUser key(String idGroup, String messageKey) {
        final modelKeyGroupUser key = new modelKeyGroupUser();
        key.setIdGroup(idGroup);
        key.setMessageKey(messageKey);
        return key;
    }

    @Test
    public void onlyAGroupConnectedWithItsKeyCanRelayAText() {
        final InstanceStreams.Live live = new InstanceStreams.Live("https://b.exemple.org");
        final modelRegisteredGroupsWs registered = new modelRegisteredGroupsWs();
        registered.setRegisteredGroups(new ArrayList<>(List.of(
                followed("g1", "u-b", enumRefActionGroupSuivi.suivi),
                followed("g2", "u-b", enumRefActionGroupSuivi.request))));
        registered.setModelKeyUserGroup(new ArrayList<>(List.of(key("g1", "k1"), key("g2", "k2"))));

        InstanceStreams.connected(live, "u-b", registered);
        assertNull("no private keys yet: nothing leaves", live.messageKey("g1"));

        live.keys = new modelKeyPrivateUser();
        assertEquals("k1", live.messageKey("g1"));
        assertNull("followed only by a request: not connected", live.messageKey("g2"));
        assertNull(live.messageKey("g3"));

        live.reset();
        assertNull("the stream closed: keys and groups forgotten", live.messageKey("g1"));
        assertTrue(live.connected.isEmpty());
    }

    @Test
    public void theBubblePaneGetsTheGroupsFollowedThereInTheirOrder() {
        final InstanceStreams.Live live = new InstanceStreams.Live("https://b.exemple.org");
        assertNull("nothing registered yet: the pane keeps what it shows", live.groups);

        final modelRegisteredGroupsWs registered = new modelRegisteredGroupsWs();
        registered.setRegisteredGroups(new ArrayList<>(List.of(
                followed("g2", "u-b", enumRefActionGroupSuivi.suivi),
                followed("g9", "u-b", enumRefActionGroupSuivi.banned),
                followed("g1", "u-b", enumRefActionGroupSuivi.suivi))));
        InstanceStreams.connected(live, "u-b", registered);
        assertEquals(List.of("g2", "g1"), new ArrayList<>(live.groups.keySet()));

        // a group followed later comes after them; the same group registered again keeps its place
        final modelRegisteredGroupsWs again = new modelRegisteredGroupsWs();
        again.setRegisteredGroups(new ArrayList<>(List.of(
                followed("g3", "u-b", enumRefActionGroupSuivi.suivi),
                followed("g2", "u-b", enumRefActionGroupSuivi.suivi))));
        InstanceStreams.connected(live, "u-b", again);
        assertEquals(List.of("g2", "g1", "g3"), new ArrayList<>(live.groups.keySet()));

        // left there: out of the pane, its keys forgotten
        live.groupKeys.put("g1", key("g1", "k1"));
        live.left("g1");
        assertEquals(List.of("g2", "g3"), new ArrayList<>(live.groups.keySet()));
        assertFalse(live.connected.contains("g1"));
        assertNull(live.groupKeys.get("g1"));

        live.reset();
        assertNull("the stream closed: registered again at its next opening", live.groups);
    }

    @Test
    public void theIdOfAnotherInstanceIsNeverTakenForTheAccount() {
        final InstanceStreams.Live live = new InstanceStreams.Live("https://b.exemple.org");
        final modelRegisteredGroupsWs registered = new modelRegisteredGroupsWs();
        registered.setRegisteredGroups(new ArrayList<>(List.of(followed("g1", "someone-else", enumRefActionGroupSuivi.suivi))));
        InstanceStreams.connected(live, "u-b", registered);
        assertFalse(live.connected.contains("g1"));
        InstanceStreams.connected(live, null, registered);
        assertFalse(live.connected.contains("g1"));
    }

    @Test
    public void anAlertOfAnInstanceIsKeyedAndTitledByItsServer() {
        final modelAlert alert = new modelAlert(enumAlertType.maintenance, "a1", 1_800_000_000_000L, "{}", null);
        final HeraldAlert filed = HeraldAlert.of(alert, "https://B.exemple.org:443/");
        assertEquals("https://b.exemple.org|a1", filed.id());
        assertEquals("https://b.exemple.org", filed.server());
        assertEquals("a1", HeraldAlert.of(alert, null).id());
        assertNull(HeraldAlert.of(alert, null).server());
        assertEquals("b.exemple.org · Maintenance", InstanceNotice.title("https://b.exemple.org", new AlertText.Line("Maintenance", "")));
    }
}
