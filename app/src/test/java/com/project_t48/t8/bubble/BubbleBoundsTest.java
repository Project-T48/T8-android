package com.project_t48.t8.bubble;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/**
 * C4 and C5 of HiF BULLE-V2.md: the closed bubble and its remove target stay between the real bars, and the bubble comes
 * back where the user left it.
 */
public class BubbleBoundsTest {

    /** A 1080 × 2400 phone: status bar with cutout 110 px, three-button navigation bar 132 px. */
    private static final BubbleBounds PHONE = BubbleBounds.of(1080, 2400, 0, 110, 0, 132, 0, 0);

    @Test
    public void theBarsAreTakenOffTheScreen() {
        assertEquals(new BubbleBounds(0, 110, 1080, 2268), PHONE);
        assertEquals(1080, PHONE.width());
        assertEquals(2158, PHONE.height());
        assertEquals(540, PHONE.centerX());
    }

    @Test
    public void aFrameOffsetMovesTheAreaIntoTheWindowCoordinates() {
        // a device that still starts the frame below the status bar: y 0 of the window is already 110 px down
        final BubbleBounds shifted = BubbleBounds.of(1080, 2400, 0, 110, 0, 132, 0, 110);
        assertEquals(new BubbleBounds(0, 0, 1080, 2158), shifted);
    }

    @Test
    public void theBubbleNeverGoesUnderTheNavigationBarNorTheStatusBar() {
        // 2400 - 25 dp × 2.75 was the old limit: 2331 for a 200 px bubble, i.e. 63 px under the navigation bar
        assertEquals(2068, PHONE.clampY(2331, 200));
        assertEquals(110, PHONE.clampY(0, 200));
        assertEquals(900, PHONE.clampY(900, 200));
    }

    @Test
    public void aBubbleHigherThanTheAreaStaysAtItsTop() {
        final BubbleBounds tiny = new BubbleBounds(0, 50, 800, 150);
        assertEquals(50, tiny.clampY(120, 300));
        assertEquals(0f, tiny.fractionOf(120, 300), 0f);
    }

    @Test
    public void edgesFollowTheSideBars() {
        // landscape, navigation bar on the right, cutout on the left
        final BubbleBounds landscape = BubbleBounds.of(2400, 1080, 110, 63, 132, 0, 0, 0);
        assertEquals(110, landscape.leftX());
        assertEquals(2268 - 180, landscape.rightX(180));
        assertEquals(110, landscape.rightX(5000));
    }

    @Test
    public void theSideIsTheHalfOfTheUsableArea() {
        assertFalse(PHONE.rightSide(540));
        assertTrue(PHONE.rightSide(541));
    }

    @Test
    public void aHeightIsKeptAsAShareOfTheAreaAndComesBackAfterARotation() {
        final float share = PHONE.fractionOf(1000, 200);
        assertEquals(1000, PHONE.yAt(share, 200));
        final BubbleBounds landscape = BubbleBounds.of(2400, 1080, 110, 63, 132, 0, 0, 0);
        final int y = landscape.yAt(share, 200);
        assertEquals(share, landscape.fractionOf(y, 200), 0.002f);
        assertEquals(PHONE.top(), PHONE.yAt(-3f, 200));
        assertEquals(PHONE.bottom() - 200, PHONE.yAt(7f, 200));
        assertEquals(PHONE.top(), PHONE.yAt(Float.NaN, 200));
    }

    @Test
    public void theTargetSitsCentredOnTheBottomOfTheArea() {
        assertEquals(430, PHONE.targetX(220));
        assertEquals(2268 - 220, PHONE.targetY(220));
    }

    @Test
    public void theRemoveZoneReachesOneAndAHalfImagesAndTheNavigationBar() {
        // image of 220 px: 330 px around the centre, from 330 px above the bottom of the area
        assertTrue(PHONE.inRemoveZone(540, 2268 - 330, 220, 220));
        assertTrue(PHONE.inRemoveZone(540 + 330, 2300, 220, 220));
        assertTrue(PHONE.inRemoveZone(540, 2399, 220, 220));
        assertFalse(PHONE.inRemoveZone(540, 2268 - 331, 220, 220));
        assertFalse(PHONE.inRemoveZone(540 - 331, 2300, 220, 220));
    }

    @Test
    public void negativeInsetsCountAsNone() {
        assertEquals(new BubbleBounds(0, 0, 1080, 2400), BubbleBounds.of(1080, 2400, -4, -1, -2, -9, 0, 0));
    }

    @Test
    public void aStoredPositionIsReadBackOrForgotten() {
        assertSame(BubblePosition.NONE, BubblePosition.of(true, -1f));
        assertSame(BubblePosition.NONE, BubblePosition.of(false, Float.NaN));
        assertFalse(BubblePosition.NONE.known());
        final BubblePosition right = BubblePosition.of(true, 0.4f);
        assertTrue(right.known());
        assertTrue(right.right());
        assertEquals(0.4f, right.fraction(), 0f);
        assertEquals(1f, BubblePosition.of(false, 3f).fraction(), 0f);
    }
}
