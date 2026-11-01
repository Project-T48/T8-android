package com.project_t48.t8.session;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.model.modelGroup;
import com.projectt48.T6.model.modelMessageGroup;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Les groupes connectés : leur ordre d'arrivée, le remplacement du contenu sans changer de table, et
 * les messages que chaque groupe porte.
 */
public class GroupRegistryTest {

    private final GroupRegistry registry = new GroupRegistry();

    private static modelGroup group(String idGroup) {
        final modelGroup group = new modelGroup();
        group.setIdGroup(idGroup);
        return group;
    }

    private static modelMessageGroup message(String idMessage) {
        final modelMessageGroup message = new modelMessageGroup();
        message.setIdMessage(idMessage);
        return message;
    }

    private static String ids(ArrayList<modelMessageGroup> messages) {
        final StringBuilder out = new StringBuilder();
        for (modelMessageGroup message : messages) out.append(message.getIdMessage());
        return out.toString();
    }

    @Test
    public void lesGroupesGardentLOrdreDArrivee() {
        registry.put(group("c"));
        registry.put(group("a"));
        registry.put(group("b"));

        final ArrayList<modelGroup> groups = registry.snapshot();
        assertEquals("c", groups.get(0).getIdGroup());
        assertEquals("a", groups.get(1).getIdGroup());
        assertEquals("b", groups.get(2).getIdGroup());
    }

    @Test
    public void laCopieNeSuitPasLesChangementsSuivants() {
        registry.put(group("a"));
        final ArrayList<modelGroup> copy = registry.snapshot();
        registry.put(group("b"));
        registry.remove("a");

        assertEquals(1, copy.size());
        assertEquals(1, registry.snapshot().size());
    }

    @Test
    public void unGroupeConnecteSeRetrouveParSonIdentifiant() {
        final modelGroup a = group("a");
        registry.put(a);

        assertTrue(registry.isConnected("a"));
        assertSame(a, registry.get("a"));
        assertFalse(registry.isConnected("b"));
        assertNull(registry.get("b"));
        assertNull(registry.get(null));
    }

    @Test
    public void putRemplaceLeGroupeDeMemeIdentifiantSansChangerSaPlace() {
        registry.put(group("a"));
        registry.put(group("b"));
        final modelGroup newer = group("a");
        registry.put(newer);

        assertSame(newer, registry.snapshot().get(0));
        assertEquals(2, registry.snapshot().size());
    }

    @Test
    public void replaceAllRemplaceLeContenuSansChangerDeTable() {
        registry.put(group("a"));
        @SuppressWarnings("deprecation") final Map<String, modelGroup> held = registry.live();

        final Map<String, modelGroup> next = new LinkedHashMap<>();
        next.put("x", group("x"));
        next.put("y", group("y"));
        registry.replaceAll(next);

        assertFalse(registry.isConnected("a"));
        // la table tenue avant le remplacement voit le nouveau contenu
        assertEquals(2, held.size());
        assertTrue(held.containsKey("y"));
    }

    @Test
    public void replaceAllAvecNulOuAvecUnMapVideVideLaTable() {
        registry.put(group("a"));
        registry.replaceAll(null);
        assertTrue(registry.snapshot().isEmpty());

        registry.put(group("b"));
        registry.replaceAll(new LinkedHashMap<>());
        assertTrue(registry.snapshot().isEmpty());
    }

    @Test
    @SuppressWarnings("deprecation")
    public void replaceAllAvecLaTableElleMemeNeLaVidePas() {
        registry.put(group("a"));
        registry.replaceAll(registry.live());
        assertTrue(registry.isConnected("a"));
    }

    @Test
    public void snapshotMapGardeLOrdreEtLesIdentifiants() {
        registry.put(group("b"));
        registry.put(group("a"));
        final Map<String, modelGroup> copy = registry.snapshotMap();
        registry.remove("a");

        assertEquals(Arrays.asList("b", "a"), new ArrayList<>(copy.keySet()));
    }

    @Test
    public void lesMessagesSontCeuxDuGroupeConnecte() {
        final modelGroup a = group("a");
        registry.put(a);

        assertSame(a.getInfoMessage().getMessageGroups(), registry.messages("a"));
        assertNull(registry.messages("b"));
        assertNull(registry.messages(null));
    }

    @Test
    public void addMessagePlaceEnTeteOuEnQueue() {
        registry.put(group("a"));
        registry.addMessage("a", false, message("1"));
        registry.addMessage("a", false, message("2"));
        registry.addMessage("a", true, message("0"));

        assertEquals("012", ids(registry.messages("a")));
    }

    @Test
    public void addMessagesPlaceLeLotEnTeteOuEnQueue() {
        registry.put(group("a"));
        registry.addMessage("a", false, message("2"));
        registry.addMessages("a", true, new ArrayList<>(Arrays.asList(message("0"), message("1"))));
        registry.addMessages("a", false, new ArrayList<>(Arrays.asList(message("3"), message("4"))));

        assertEquals("01234", ids(registry.messages("a")));
    }

    @Test
    public void ajouterUnMessageAUnGroupeInconnuNeFaitRien() {
        registry.addMessage("absent", false, message("1"));
        registry.addMessages("absent", false, new ArrayList<>(Arrays.asList(message("2"))));
        assertTrue(registry.snapshot().isEmpty());
    }

    @Test
    public void clearOublieLesGroupesEtLeursMessages() {
        registry.put(group("a"));
        registry.addMessage("a", false, message("1"));
        registry.clear();

        assertFalse(registry.isConnected("a"));
        assertNull(registry.messages("a"));
    }
}
