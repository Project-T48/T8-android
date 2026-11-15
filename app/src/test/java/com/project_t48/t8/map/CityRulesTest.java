package com.project_t48.t8.map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.R;
import com.project_t48.t8.groupsearch.GroupSearchRules;
import com.projectt48.T6.model.modelCity;

import org.junit.Test;

/** What the localisation shows of a city (HiF CARTE.md §3), and the search by city. */
public class CityRulesTest {

    private static modelCity city(boolean shared, String name, String country, boolean known) {
        final modelCity city = new modelCity();
        city.setShared(shared);
        city.setCity(name);
        city.setCountry(country);
        city.setLatitude(45.76);
        city.setLongitude(4.84);
        city.setKnown(known);
        return city;
    }

    @Test
    public void theNameCarriesTheCountryWhenThereIsOne() {
        assertEquals("Lyon (FR)", CityRules.label(city(true, "Lyon", "FR", true)));
        assertEquals("Lyon", CityRules.label(city(true, "Lyon", "", true)));
        assertEquals("", CityRules.label(city(true, "", "FR", true)));
        assertEquals("", CityRules.label(null));
    }

    @Test
    public void aMiniMapOnlyWhereHiFServesTheZoneAndOffersTheMap() {
        assertTrue(CityRules.drawsMap(city(true, "Lyon", "FR", true), true));
        assertFalse("outside the zones served: the name only", CityRules.drawsMap(city(true, "Lyon", "FR", false), true));
        assertFalse("the map switched off", CityRules.drawsMap(city(true, "Lyon", "FR", true), false));
        assertFalse("not shared", CityRules.drawsMap(city(false, "Lyon", "FR", true), true));
        assertFalse("shared, city still unknown", CityRules.shows(city(true, "", "", false)));
        assertTrue(CityRules.shows(city(true, "Lyon", "FR", false)));
    }

    @Test
    public void withACityTheQueryIsOptionalButOneTypedMustFit() {
        assertEquals(0, GroupSearchRules.problemOf("", true));
        assertEquals(0, GroupSearchRules.problemOf(null, true));
        assertEquals(R.string.group_search_too_short, GroupSearchRules.problemOf("a", true));
        assertEquals(R.string.group_search_too_short, GroupSearchRules.problemOf("", false));
        assertEquals(0, GroupSearchRules.problemOf("vélo", true));
    }
}
