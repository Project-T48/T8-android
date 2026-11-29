package com.project_t48.t8.instances;

import com.project_t48.t8.identity.KnownInstance;
import com.project_t48.t8.res.TestStrings;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import com.projectt48.T7.chat.TempleKey;

/** The favourites, the header select and the keys of what comes from another instance. */
public class FavouritesTest {

    @Test
    public void noFavouriteWhileTheCircleGivesNone() {
        assertFalse(Favourites.canAdd(List.of(), 0));
        assertEquals(List.of(), Favourites.toggle(List.of(), "https://b.exemple.org", 0));
        assertEquals(List.of(), Favourites.live(List.of("https://b.exemple.org"), List.of("https://b.exemple.org"), 0));
    }

    @Test
    public void favouritesUpToWhatTheCircleGivesAndDroppingIsAlwaysPossible() {
        List<String> chosen = Favourites.toggle(List.of(), "https://B.exemple.org/", 2);
        assertEquals(List.of("https://b.exemple.org"), chosen);
        chosen = Favourites.toggle(chosen, "https://c.exemple.org", 2);
        assertEquals("full: unchanged", chosen, Favourites.toggle(chosen, "https://d.exemple.org", 2));
        assertEquals(List.of("https://c.exemple.org"), Favourites.toggle(chosen, "https://b.exemple.org:443", 0));
        assertTrue(Favourites.chosen(chosen, "https://C.exemple.org/"));
    }

    @Test
    public void theLiveOnesAreTheFirstStillVisitedWithinWhatTheCircleGives() {
        final List<String> favourites = List.of("https://b.exemple.org", "https://gone.exemple.org", "https://c.exemple.org",
                "https://d.exemple.org");
        final List<String> visited = List.of("https://d.exemple.org/", "https://c.exemple.org", "https://B.exemple.org");
        assertEquals(List.of("https://b.exemple.org", "https://c.exemple.org"), Favourites.live(favourites, visited, 2));
        assertEquals(List.of(), Favourites.live(null, visited, 2));
    }

    @Test
    public void theSelectGivesTheMainServerThenTheFavouritesThenTheOthers() {
        final List<KnownInstance> visited = List.of(
                new KnownInstance("https://b.exemple.org", "K", 1.0, "c1", 1),
                new KnownInstance("https://c.exemple.org:8443", "K", null, null, 2),
                new KnownInstance("https://d.exemple.org", "K", null, null, 3),
                new KnownInstance("https://A.exemple.org/", "K", null, null, 4));
        final List<InstanceChoices.Choice> choices = InstanceChoices.of("https://a.exemple.org/", visited,
                List.of("https://d.exemple.org", "https://c.exemple.org:8443"));

        assertEquals(4, choices.size());
        assertTrue(choices.get(0).main());
        assertEquals("a.exemple.org", choices.get(0).label());
        assertEquals("d.exemple.org", choices.get(1).label());
        assertTrue(choices.get(1).favourite());
        assertEquals("c.exemple.org:8443", choices.get(2).label());
        assertEquals("b.exemple.org", choices.get(3).label());
        assertFalse(choices.get(3).favourite());
        assertEquals(3, InstanceChoices.indexOf(choices, "https://B.exemple.org:443/"));

        // the HTTP view keeps the main server and the instances without a stream; a favourite is in the bubble
        final List<InstanceChoices.Choice> http = InstanceChoices.httpOnly(choices);
        assertEquals(2, http.size());
        assertTrue(http.get(0).main());
        assertEquals("b.exemple.org", http.get(1).label());
        assertTrue(InstanceChoices.isFavourite(choices, "https://D.exemple.org:443/"));
        assertFalse(InstanceChoices.isFavourite(choices, "https://b.exemple.org"));
        assertFalse(InstanceChoices.isFavourite(choices, null));
        assertEquals(0, InstanceChoices.indexOf(choices, "https://unknown.exemple.org"));
        assertEquals(0, InstanceChoices.indexOf(choices, null));
    }

    @Test
    public void whatComesFromAnotherInstanceIsKeyedByItsAddress() {
        assertEquals("g1", TempleKey.of(null, "g1"));
        assertEquals("https://b.exemple.org|g1", TempleKey.of("https://B.exemple.org:443/", "g1"));
        assertFalse(TempleKey.of("https://b.exemple.org", "g1").equals(TempleKey.of("https://c.exemple.org", "g1")));
    }

    @Test
    public void theSentences() {
        assertTrue(InstanceText.allowance(TestStrings.french(), 0, 0).startsWith("Votre cercle ne donne aucune connexion"));
        assertEquals("Connexions en temps réel : 1 sur 2. Les autres instances sont lues à la demande.",
                InstanceText.allowance(TestStrings.french(), 1, 2));
        assertTrue(InstanceText.problem(TestStrings.french(), InstanceLink.WRONG_SERVER).startsWith("Un autre serveur répond"));
        assertTrue(InstanceText.problem(TestStrings.french(), InstanceLink.KEY_CHANGED).startsWith("La clé de ce serveur"));
        assertTrue(InstanceText.problem(TestStrings.french(), AppInstances.NOT_VISITED).startsWith("Cette instance n’est plus"));
        assertTrue(InstanceStreams.finalRefusal(InstanceLink.KEY_CHANGED));
        assertFalse(InstanceStreams.finalRefusal("network"));
    }
}
