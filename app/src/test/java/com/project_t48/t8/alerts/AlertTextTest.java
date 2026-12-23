package com.project_t48.t8.alerts;

import com.google.gson.Gson;
import com.project_t48.t8.res.TestStrings;
import com.projectt48.T6.enums.enumAlertType;
import com.projectt48.T6.enums.enumEventRegistration;
import com.projectt48.T6.model.modelEventReminder;
import com.projectt48.T6.model.modelEventRequest;
import com.projectt48.T6.model.modelGroupDeleted;
import com.projectt48.T6.model.modelMaintenance;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import com.projectt48.T7.herald.HeraldAlert;

/** The words of the Alerts section, read from strings.xml. */
public class AlertTextTest {

    private static final long NOW = 1_800_000_000_000L;
    private static final long HOUR = 3_600_000L;
    private static final TestStrings TEXTS = TestStrings.french();
    private static final Gson GSON = new Gson();

    private static HeraldAlert alert(enumAlertType type, Object body, long at) {
        return new HeraldAlert("a", type.name(), at, GSON.toJson(body), false, null);
    }

    @Test
    public void everyShownKindHasItsOwnPageName() {
        assertEquals("Demandes d’inscription", AlertText.page(TEXTS, enumAlertType.eventRequest));
        assertEquals("Réponses d’inscription", AlertText.page(TEXTS, enumAlertType.eventDecision));
        assertEquals("Rappels d’événements", AlertText.page(TEXTS, enumAlertType.eventReminder));
        assertEquals("Maintenance", AlertText.page(TEXTS, enumAlertType.maintenance));
        assertEquals("Maintenance (3)", AlertText.tab(TEXTS, enumAlertType.maintenance, 3));
        assertEquals("Maintenance", AlertText.tab(TEXTS, enumAlertType.maintenance, 0));
    }

    @Test
    public void aRequestNamesTheMemberWhenKnown() {
        final HeraldAlert request = alert(enumAlertType.eventRequest,
                new modelEventRequest("e", "g", "Pique-nique", NOW, "u1", enumEventRegistration.requested), NOW);
        final AlertText.Line known = AlertText.line(TEXTS, request, NOW, id -> "Alice");
        assertEquals("Demande d'inscription : Pique-nique", known.title());
        assertEquals("Alice demande à s'inscrire.", known.detail());
        assertEquals("Un membre demande à s'inscrire.", AlertText.line(TEXTS, request, NOW, id -> "").detail());
    }

    @Test
    public void aDecisionSaysAcceptedOrRefused() {
        final AlertText.Line accepted = AlertText.line(TEXTS, alert(enumAlertType.eventDecision,
                new modelEventRequest("e", "g", "Concert", NOW, "me", enumEventRegistration.accepted), NOW), NOW, id -> "");
        assertEquals("Inscription acceptée : Concert", accepted.title());
        assertTrue(accepted.detail().startsWith("Commence le "));
        final AlertText.Line refused = AlertText.line(TEXTS, alert(enumAlertType.eventDecision,
                new modelEventRequest("e", "g", "Concert", NOW, "me", enumEventRegistration.refused), NOW), NOW, id -> "");
        assertEquals("Inscription refusée : Concert", refused.title());
    }

    @Test
    public void aReminderGivesTheEventAndItsStart() {
        final AlertText.Line line = AlertText.line(TEXTS, alert(enumAlertType.eventReminder,
                new modelEventReminder("e", "g", "Atelier", NOW + HOUR), NOW), NOW, id -> "");
        assertEquals("Bientôt : Atelier", line.title());
        assertEquals("Commence le " + AlertText.date(NOW + HOUR), line.detail());
    }

    @Test
    public void aMaintenanceSaysWhatWasAnnouncedWhenItCame() {
        // announced for later; read once it started: the page still says what it announced
        final HeraldAlert later = alert(enumAlertType.maintenance, new modelMaintenance(NOW + HOUR, 0), NOW);
        final AlertText.Line line = AlertText.line(TEXTS, later, NOW + 2 * HOUR, id -> "");
        assertEquals("Maintenance du serveur", line.title());
        assertTrue(line.detail(), line.detail().startsWith("Le serveur sera en maintenance à partir de "));
        final HeraldAlert off = alert(enumAlertType.maintenance, new modelMaintenance(0, 0), NOW);
        assertEquals("La maintenance annoncée est annulée.", AlertText.line(TEXTS, off, NOW, id -> "").detail());
    }

    @Test
    public void aBodyThisVersionCannotReadStillNamesItsKind() {
        final HeraldAlert broken = new HeraldAlert("a", "eventReminder", NOW, "not json {", false, null);
        assertEquals(new AlertText.Line("Rappels d’événements", ""), AlertText.line(TEXTS, broken, NOW, id -> ""));
    }

    @Test
    public void anEventAlertKnowsItsEventAndGroupOtherKindsNone() {
        assertEquals(new AlertText.EventRef("e1", "g1"), AlertText.event(alert(enumAlertType.eventReminder,
                new modelEventReminder("e1", "g1", "Atelier", NOW), NOW)));
        assertEquals(new AlertText.EventRef("e2", "g2"), AlertText.event(alert(enumAlertType.eventRequest,
                new modelEventRequest("e2", "g2", "Atelier", NOW, "u", enumEventRegistration.requested), NOW)));
        assertEquals(new AlertText.EventRef("e3", "g3"), AlertText.event(alert(enumAlertType.eventDecision,
                new modelEventRequest("e3", "g3", "Atelier", NOW, "me", enumEventRegistration.accepted), NOW)));
        assertNull(AlertText.event(alert(enumAlertType.maintenance, new modelMaintenance(NOW, 0), NOW)));
        // a body without its group cannot be found at HiF: nothing to open
        assertNull(AlertText.event(alert(enumAlertType.eventReminder,
                new modelEventReminder("e1", null, "Atelier", NOW), NOW)));
        assertNull(AlertText.event(new HeraldAlert("a", "eventReminder", NOW, "not json {", false, null)));
    }

    @Test
    public void theTimeOfReceptionIsWritten() {
        assertEquals("Reçue le " + AlertText.date(NOW), AlertText.received(TEXTS, alert(enumAlertType.maintenance,
                new modelMaintenance(0, 0), NOW)));
    }

    /** A group deleted by its creator (owner, 2026-12-01): its page, its name as it was, who deleted it. */
    @Test
    public void aDeletedGroupSaysWhichOneAndWho() {
        assertEquals("Groupes supprimés", AlertText.page(TEXTS, enumAlertType.groupDeleted));
        final HeraldAlert deleted = alert(enumAlertType.groupDeleted,
                new modelGroupDeleted("g1", "Les jardins", "u1", NOW), NOW);
        final AlertText.Line known = AlertText.line(TEXTS, deleted, NOW, id -> "Alice");
        assertEquals("Groupe supprimé : Les jardins", known.title());
        assertEquals("Alice l’a supprimé.", known.detail());
        assertEquals("Son créateur ou la modération du serveur l’a supprimé.", AlertText.line(TEXTS, deleted, NOW, id -> "").detail());
        // HiF's moderator deleted it: the alert names nobody (HiF ROLES.md §7)
        final HeraldAlert moderated = alert(enumAlertType.groupDeleted, new modelGroupDeleted("g1", "Les jardins", null, NOW), NOW);
        assertEquals("Son créateur ou la modération du serveur l’a supprimé.", AlertText.line(TEXTS, moderated, NOW, id -> "Alice").detail());
        final HeraldAlert unnamed = alert(enumAlertType.groupDeleted, new modelGroupDeleted("g1", null, "u1", NOW), NOW);
        assertEquals("Un groupe a été supprimé", AlertText.line(TEXTS, unnamed, NOW, id -> "").title());
        assertNull("nothing to open: the group is gone", AlertText.event(deleted));
    }
}
