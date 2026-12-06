package com.project_t48.t8.map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.chat.GroupContentRules;
import com.project_t48.t8.model.modelMediaContentRead;
import com.projectt48.T6.enums.enumGroupContent;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.modelCity;
import com.projectt48.T6.model.modelMedia;
import com.projectt48.T6.model.modelMediaSend;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T6.model.modelMessageLocation;
import com.projectt48.T7.api.maps;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import com.projectt48.T7.map.CityRules;

/** What a location sent in a group shows (HiF CARTE.md §4.1), and how a message carries it. */
public class MessageLocationRulesTest {

    private static modelMessageLocation location(String city, boolean fine) {
        final modelMessageLocation location = new modelMessageLocation();
        location.setIdMessage("m1");
        location.setCity(city);
        location.setCountry(city.isEmpty() ? "" : "FR");
        location.setLatitude(45.76);
        location.setLongitude(4.84);
        location.setFine(fine);
        location.setFineLatitude(45.7578);
        location.setFineLongitude(4.832);
        location.setKnown(true);
        return location;
    }

    @Test
    public void theWordsSayTheCityAndWhetherThePositionIsPrecise() {
        assertEquals("Lyon (FR)", MessageLocationRules.label(location("Lyon", false), "position précise"));
        assertEquals("Lyon (FR) · position précise", MessageLocationRules.label(location("Lyon", true), "position précise"));
        assertEquals("position précise", MessageLocationRules.label(location("", true), "position précise"));
        assertEquals("", MessageLocationRules.label(null, "position précise"));
        assertFalse("nothing to show", MessageLocationRules.shows(location("", false)));
        assertTrue(MessageLocationRules.shows(location("", true)));
    }

    @Test
    public void theMiniMapCentresOnThePrecisePositionCloser() {
        final modelCity fine = MessageLocationRules.asCity(location("Lyon", true), "position précise");
        assertEquals(45.7578, fine.getLatitude(), 0);
        assertEquals("Lyon (FR) · position précise", CityRules.label(fine));
        assertTrue(CityRules.drawsMap(fine, true));
        assertEquals(MessageLocationRules.FINE_ZOOM, MessageLocationRules.zoomOf(location("Lyon", true)), 0);

        final modelCity city = MessageLocationRules.asCity(location("Lyon", false), "position précise");
        assertEquals(45.76, city.getLatitude(), 0);
        assertEquals(MapRules.MINI_MAP_ZOOM, MessageLocationRules.zoomOf(location("Lyon", false)), 0);
    }

    @Test
    public void aLocationNotRecordedYetIsAskedAgainThreeTimes() {
        assertTrue(MessageLocationRules.retries(maps.REASON_NONE, 0));
        assertTrue(MessageLocationRules.retries(maps.REASON_NONE, 2));
        assertFalse(MessageLocationRules.retries(maps.REASON_NONE, 3));
        assertFalse("a refusal is final", MessageLocationRules.retries(maps.REASON_ACCESS, 0));
        assertFalse(MessageLocationRules.retries(null, 0));
    }

    @Test
    public void aMessageCarriesItsLocationAsAMediaWithoutAFile() {
        final modelMedia media = new modelMedia();
        media.setName("location");
        media.setExtension(MessageLocationRules.EXTENSION);
        media.setPath("");
        media.setMediaType(enumRefMedia.complexMap);
        final modelMediaSend send = new modelMediaSend();
        send.setMediaSelectedBrut(media);
        final modelMessageGroup message = new modelMessageGroup();
        message.setIdUser("u1");
        message.setIdGroup("g1");
        message.setIdMessage("m1");
        final ArrayList<modelMediaSend> sends = new ArrayList<>();
        sends.add(send);
        message.setMediaSends(sends);

        final List<modelMediaContentRead> reads = modelMediaContentRead.of(message);
        assertEquals(1, reads.size());
        assertEquals(modelMediaContentRead.TYPE_LOCATION, reads.get(0).getType());
        assertEquals("the tile asks HiF with the id of the message", "m1", reads.get(0).getUrl());
        assertEquals(enumGroupContent.location, GroupContentRules.of(enumRefMedia.complexMap));
    }
}
