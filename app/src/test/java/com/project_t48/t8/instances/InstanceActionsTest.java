package com.project_t48.t8.instances;

import com.project_t48.t8.R;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.project_t48.t8.fonction.StringSource;
import com.project_t48.t8.res.TestStrings;

import org.junit.BeforeClass;
import org.junit.Test;

/** What the view of another instance says after a vote, a report, or for a file name. */
public class InstanceActionsTest {

    private static final String B = "hif-b.example.org";
    private static StringSource texts;

    @BeforeClass
    public static void load() {
        texts = TestStrings.french();
    }

    @Test
    public void aVoteSaysWhatTheInstanceAnswered() {
        assertEquals("Vote enregistré sur hif-b.example.org.", InstanceActions.vote(texts, B, true, "ok", null));
        assertEquals("Vous avez déjà voté pour ce message.", InstanceActions.vote(texts, B, true, "exist", null));
        assertEquals("On ne vote pas pour son propre message.", InstanceActions.vote(texts, B, true, "author", null));
        assertEquals(texts.string(com.project_t48.t8.R.string.instance_view_vote_points, B),
                InstanceActions.vote(texts, B, false, null, "points"));
        assertEquals("Hors de portée sur hif-b.example.org : le 13ème cercle vous sépare de ce compte.",
                InstanceActions.vote(texts, B, false, null, "circle13"));
        assertEquals("Le vote n’a pas pu être enregistré sur hif-b.example.org.",
                InstanceActions.vote(texts, B, false, null, "network"));
    }

    @Test
    public void aReportSaysWhatTheInstanceAnswered() {
        assertEquals("Signalement envoyé à hif-b.example.org.", InstanceActions.report(texts, B, true, "ok", null));
        assertEquals("Ce message a déjà été signalé.", InstanceActions.report(texts, B, true, "reportExist", null));
        assertEquals("Pas assez de points dépensables sur hif-b.example.org pour ce signalement.",
                InstanceActions.report(texts, B, false, null, "points"));
        assertEquals(texts.string(R.string.report_dialog_interrupted), InstanceActions.report(texts, B, true, "interrupted", null));
        assertNull("explained by the view itself", InstanceActions.report(texts, B, false, null, "network"));
    }

    @Test
    public void theExtensionOfAFileKeepsItsDotInLowerCase() {
        assertEquals(".jpg", InstanceUpload.extensionOf("IMG_0001.JPG"));
        assertEquals(".mp4", InstanceUpload.extensionOf("clip.final.mp4"));
        assertEquals("", InstanceUpload.extensionOf("noextension"));
        assertEquals("", InstanceUpload.extensionOf("dot."));
    }
}
