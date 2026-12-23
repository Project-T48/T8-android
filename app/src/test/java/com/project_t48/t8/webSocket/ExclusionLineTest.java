package com.project_t48.t8.webSocket;

import static org.junit.Assert.assertEquals;

import com.project_t48.t8.res.TestStrings;
import com.project_t48.t8.fonction.StringSource;
import com.projectt48.T6.enums.enumRefActionGroupSuivi;

import org.junit.Test;

/** The account banned or taken out of a group knows by whom (owner, 2026-12-23). */
public class ExclusionLineTest {

    private static final StringSource TEXTS = TestStrings.french();

    private static String text(enumRefActionGroupSuivi action, String by, Boolean creator) {
        return ExclusionLine.of(TEXTS, action, "Les jardins", by, creator).text();
    }

    @Test
    public void theModeratorIsNamedAndSaidToBeOne() {
        final ExclusionLine line = ExclusionLine.of(TEXTS, enumRefActionGroupSuivi.banned, "Les jardins", "Mona", false);
        assertEquals("Banni du groupe : Les jardins", line.title());
        assertEquals("Mona, de la modération du serveur, vous a banni.", line.text());
        assertEquals("Mona, de la modération du serveur, vous a retiré du groupe.", text(enumRefActionGroupSuivi.delete, "Mona", false));
        assertEquals("La modération du serveur vous a banni.", text(enumRefActionGroupSuivi.banned, "", false));
    }

    @Test
    public void theCreatorIsNamedToo() {
        assertEquals("Ana vous a banni.", text(enumRefActionGroupSuivi.banned, "Ana", true));
        assertEquals("Retiré du groupe : Les jardins",
                ExclusionLine.of(TEXTS, enumRefActionGroupSuivi.delete, "Les jardins", "Ana", true).title());
    }

    @Test
    public void nothingIsInventedWhenNobodyIsKnown() {
        assertEquals("a group forgotten since: the name alone", "Ana vous a banni.", text(enumRefActionGroupSuivi.banned, "Ana", null));
        assertEquals("Vous ne faites plus partie du groupe.", text(enumRefActionGroupSuivi.banned, "", null));
        assertEquals("Vous ne faites plus partie du groupe.", text(enumRefActionGroupSuivi.delete, "", true));
    }
}
