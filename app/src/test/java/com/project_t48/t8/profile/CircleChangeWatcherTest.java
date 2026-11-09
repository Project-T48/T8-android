package com.project_t48.t8.profile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.model.modelCirclePurchase;
import com.projectt48.T6.model.modelUserWs;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * When the rights of the connected user really changed (AD-143), as HiF computed them: once per change, never
 * for the same profile delivered again, never for the first profile seen.
 */
public class CircleChangeWatcherTest {

    /** A user holding {@code held}; each circle listed is reached ("a"), or reached with the display time bought ("a+t"). */
    private static modelUserWs user(String id, String... circles) {
        final modelUserWs user = new modelUserWs();
        user.setIdUser(id);
        final ArrayList<modelCirclePurchase> purchases = new ArrayList<>();
        for (String circle : circles) {
            final modelCirclePurchase purchase = new modelCirclePurchase();
            purchase.setIdCircle(circle.replace("+t", ""));
            purchase.setCircle(true);
            purchase.setTimeDisplays(circle.endsWith("+t"));
            purchases.add(purchase);
            user.setIdCircle(purchase.getIdCircle());
        }
        user.setModelCirclePurchases(purchases);
        return user;
    }

    @Test
    public void theOrderOfTheServerIsNotAChange() {
        final modelUserWs ba = user("u", "b", "a");
        ba.setIdCircle("b");
        assertFalse(CircleChangeWatcher.changed(user("u", "a", "b"), ba));
    }

    @Test
    public void aMissingProfileOrListSaysNothing() {
        assertTrue(CircleChangeWatcher.stateOf(null).isEmpty());
        assertTrue(CircleChangeWatcher.stateOf(new modelUserWs()).isEmpty());
        assertFalse(CircleChangeWatcher.changed(new modelUserWs(), user("u")));
    }

    @Test
    public void aReachedCircleABoughtItemOrAnotherHeldCircleIsAChange() {
        assertTrue(CircleChangeWatcher.changed(user("u", "a"), user("u", "a", "b")));
        assertTrue(CircleChangeWatcher.changed(user("u", "a", "b"), user("u", "a")));
        assertTrue("an item bought", CircleChangeWatcher.changed(user("u", "a"), user("u", "a+t")));
        final modelUserWs fallen = user("u", "a");
        fallen.setIdCircle("fallen");
        assertTrue("the circle held, computed by HiF", CircleChangeWatcher.changed(user("u", "a"), fallen));
        final modelUserWs longer = user("u", "a");
        longer.setTimeDisplay(14_400_000L);
        assertTrue("the display time", CircleChangeWatcher.changed(user("u", "a"), longer));
    }

    @Test
    public void theFirstProfileSeenIsNotAChange() {
        assertFalse(CircleChangeWatcher.changed(null, user("u", "a")));
        assertFalse(CircleChangeWatcher.changed(user("u", "a"), null));
    }

    @Test
    public void theListenerIsCalledOncePerChange() {
        final AtomicInteger calls = new AtomicInteger();
        final modelUserWs first = user("me", "a");
        final modelUserWs second = user("me", "a", "b");

        // first sight: nothing to compare with
        assertFalse(CircleChangeWatcher.onProfilesReceived("me", null, List.of(first), calls::incrementAndGet));
        // the same circles delivered again
        assertFalse(CircleChangeWatcher.onProfilesReceived("me", first, List.of(user("me", "a")), calls::incrementAndGet));
        assertEquals(0, calls.get());

        // a real change, then the same new circles delivered again
        assertTrue(CircleChangeWatcher.onProfilesReceived("me", first, List.of(second), calls::incrementAndGet));
        final modelUserWs again = user("me", "b", "a");
        again.setIdCircle(second.getIdCircle());
        assertFalse(CircleChangeWatcher.onProfilesReceived("me", second, List.of(again), calls::incrementAndGet));
        assertEquals(1, calls.get());
    }

    @Test
    public void onlyTheProfileOfTheConnectedUserCounts() {
        final AtomicInteger calls = new AtomicInteger();
        final modelUserWs known = user("me", "a");

        assertFalse(CircleChangeWatcher.onProfilesReceived("me", known,
                Arrays.asList(user("other", "x", "y"), null), calls::incrementAndGet));
        assertFalse(CircleChangeWatcher.onProfilesReceived("me", known, Collections.emptyList(), calls::incrementAndGet));
        assertFalse(CircleChangeWatcher.onProfilesReceived(null, known, List.of(user("me", "z")), calls::incrementAndGet));
        assertFalse(CircleChangeWatcher.onProfilesReceived("me", known, List.of(user("me", "z")), null));
        assertEquals(0, calls.get());

        // among several profiles, the right one is found and the listener called once
        assertTrue(CircleChangeWatcher.onProfilesReceived("me", known,
                Arrays.asList(user("other", "x"), user("me", "a", "z")), calls::incrementAndGet));
        assertEquals(1, calls.get());
    }
}
