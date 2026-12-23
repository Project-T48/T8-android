package com.project_t48.t8.exclusion;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.project_t48.t8.res.TestStrings;
import com.project_t48.t8.fonction.StringSource;
import com.projectt48.T6.enums.enumGroupExclusion;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;
import com.projectt48.T6.model.modelGroupExclusion;

import org.junit.Test;

import java.util.List;

/** The account banned or taken out of a group knows by whom (owner, 2026-12-23). */
public class ExclusionLineTest {

    private static final StringSource TEXTS = TestStrings.french();

    private static String text(enumRefActionGroupSuivi action, String by, Boolean creator) {
        return ExclusionLine.of(TEXTS, action, "Les jardins", by, creator, null).text();
    }

    @Test
    public void theModeratorIsNamedAndSaidToBeOne() {
        final ExclusionLine line = ExclusionLine.of(TEXTS, enumRefActionGroupSuivi.banned, "Les jardins", "Mona", false, null);
        assertEquals("Banni du groupe : Les jardins", line.title());
        assertEquals("Mona, de la modération du serveur, vous a banni.", line.text());
        assertEquals("Mona, de la modération du serveur, vous a retiré du groupe.", text(enumRefActionGroupSuivi.delete, "Mona", false));
        assertEquals("La modération du serveur vous a banni.", text(enumRefActionGroupSuivi.banned, "", false));
    }

    @Test
    public void theCreatorIsNamedToo() {
        assertEquals("Ana vous a banni.", text(enumRefActionGroupSuivi.banned, "Ana", true));
        assertEquals("Retiré du groupe : Les jardins",
                ExclusionLine.of(TEXTS, enumRefActionGroupSuivi.delete, "Les jardins", "Ana", true, null).title());
    }

    @Test
    public void nothingIsInventedWhenNobodyIsKnown() {
        assertEquals("a group forgotten since: the name alone", "Ana vous a banni.", text(enumRefActionGroupSuivi.banned, "Ana", null));
        assertEquals("Vous ne faites plus partie du groupe.", text(enumRefActionGroupSuivi.banned, "", null));
        assertEquals("Vous ne faites plus partie du groupe.", text(enumRefActionGroupSuivi.delete, "", true));
    }

    private static modelGroupExclusion line(long id, String group, enumGroupExclusion kind, String actor, boolean moderation, String reason) {
        return new modelGroupExclusion(id, group, "Les jardins", "ben", "Ben", actor.toLowerCase(java.util.Locale.ROOT), actor,
                moderation, kind, reason, 5);
    }

    @Test
    public void theReasonFollowsWhenThereIsOne() {
        assertEquals("Mona, de la modération du serveur, vous a banni. Raison : insultes",
                ExclusionLine.of(TEXTS, line(1, "g", enumGroupExclusion.banned, "Mona", true, "insultes")).text());
        assertEquals("Ana vous a retiré du groupe.",
                ExclusionLine.of(TEXTS, line(1, "g", enumGroupExclusion.removed, "Ana", false, "")).text());
        assertNull("a lifted ban is not announced", ExclusionLine.of(TEXTS, line(1, "g", enumGroupExclusion.lifted, "Ana", false, "")));
    }

    @Test
    public void onlyWhatIsNewAndStillTrueIsToldAtTheReturn() {
        final List<modelGroupExclusion> lines = List.of(line(9, "a", enumGroupExclusion.lifted, "Ana", false, ""),
                line(8, "b", enumGroupExclusion.banned, "Ana", false, ""), line(7, "a", enumGroupExclusion.banned, "Ana", false, ""),
                line(6, "b", enumGroupExclusion.removed, "Ana", false, ""), line(5, "c", enumGroupExclusion.banned, "Ana", false, ""));
        assertEquals(List.of(8L), ExclusionHistory.missed(lines, 5).stream().map(modelGroupExclusion::idExclusion).toList());
        assertEquals("the first time: history, not news", 0, ExclusionHistory.missed(lines, -1).size());
        assertEquals("an empty history was seen", 2, ExclusionHistory.missed(lines, 0).size());
        assertEquals(0, ExclusionHistory.missed(lines, 9).size());
    }

    @Test
    public void theHistorySaysWhoAndByWhom() {
        final modelGroupExclusion ban = line(1, "g", enumGroupExclusion.banned, "Mona", true, "insultes");
        assertEquals("Banni du groupe : Les jardins", ExclusionText.mine(TEXTS, ban));
        assertEquals("Ben a été banni de « Les jardins »", ExclusionText.others(TEXTS, ban));
        assertEquals("Par la modération du serveur : Mona", ExclusionText.by(TEXTS, ban, "ben"));
        assertEquals("Par vous", ExclusionText.by(TEXTS, ban, "mona"));
        assertEquals("Par Ana", ExclusionText.by(TEXTS, line(1, "g", enumGroupExclusion.lifted, "Ana", false, ""), "ben"));
        assertEquals("Bannissement levé : Les jardins", ExclusionText.mine(TEXTS, line(1, "g", enumGroupExclusion.lifted, "Ana", false, "")));
        assertEquals("deleted since", "Par le créateur du groupe", ExclusionText.by(TEXTS, line(1, "g", enumGroupExclusion.removed, "", false, ""), "ben"));
    }
}
