package com.project_t48.t8.profile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;

import com.project_t48.t8.fonction.CircleRulesText;

import org.junit.Test;

/** Owner, 2026-12-06: « perdre la connexion au serveur fait perdre les données (cercle user) lors des réactualisations ». */
public class ProfileCircleTest {

    private static final CircleRulesFormatter.Input GOLD = new CircleRulesFormatter.Input("Gold", null, true, false, false,
            new CircleRulesText.Rule(10, 3_600_000L, 5, 20));

    @Test
    public void aReadingWithoutRulesKeepsTheRulesShownWithTheNewPoints() {
        final ProfileCircle kept = ProfileCircle.keepKnown(new ProfileCircle(GOLD, 12f), new ProfileCircle(null, 15f));
        assertSame(GOLD, kept.rules());
        assertEquals(15f, kept.points(), 0f);
    }

    @Test
    public void newRulesReplaceTheOldAndNothingIsInventedBeforeTheFirst() {
        final CircleRulesFormatter.Input silver = new CircleRulesFormatter.Input("Silver", null, false, false, false,
                new CircleRulesText.Rule(5, 60_000L, 2, 10));
        assertSame(silver, ProfileCircle.keepKnown(new ProfileCircle(GOLD, 1f), new ProfileCircle(silver, 1f)).rules());
        assertNull(ProfileCircle.keepKnown(null, new ProfileCircle(null, 0f)).rules());
        assertNull(ProfileCircle.keepKnown(new ProfileCircle(null, 0f), new ProfileCircle(null, 0f)).rules());
    }
}
