package com.project_t48.t8.client;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.R;
import com.project_t48.t8.fonction.StringSource;
import com.project_t48.t8.identity.EntryText;
import com.project_t48.t8.res.TestStrings;
import com.projectt48.T7.identity.CrossingFlow;

import org.junit.Test;

/** What an account excluded from a server reads (HiF UNDERGROUND.md §6.1). */
public class ExclusionNoticeTest {

    private final StringSource texts = TestStrings.french();

    @Test
    public void theLoginSaysUntilWhenAndWhatIsLeft() {
        assertEquals("Des membres de T8 vous ont signalé à plusieurs reprises : ce serveur vous exclut jusqu'au 21 juin 2027 09:00. "
                        + "Vous pourrez alors vous reconnecter, sans vos achats et avec les points de L'origine.",
                ExclusionNotice.text(texts, "21 juin 2027 09:00"));
    }

    @Test
    public void anotherInstanceSaysItWithoutADate() {
        assertEquals(texts.string(R.string.excluded_plain), EntryText.refusal(texts, CrossingFlow.Step.ENTER, "excluded"));
    }

    @Test
    public void onlyHiFsReasonIsAnExclusionAndItLeadsToTheLogin() {
        assertTrue(ExclusionNotice.is("excluded"));
        assertFalse(ExclusionNotice.is("session"));
        assertFalse(ExclusionNotice.is(null));
        assertTrue(sessionExpiry.isSessionLost("excluded"));
    }
}
