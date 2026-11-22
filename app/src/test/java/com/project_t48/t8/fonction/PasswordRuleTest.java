package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

/** A new password follows HiF's rule before T8 sends it: 16 characters, A-Z, a-z, a digit and a special one. */
public class PasswordRuleTest {

    @Test
    public void aPasswordWithEveryKindAndSixteenCharactersPasses() {
        assertTrue(PasswordRule.accepts("Abcdefghijklm1n!"));
        assertTrue(PasswordRule.accepts("Zz9§-----------x"));
    }

    @Test
    public void eachMissingKindRefusesIt() {
        assertFalse("too short", PasswordRule.accepts("Abcdefghijkl1n!"));
        assertFalse("no uppercase", PasswordRule.accepts("abcdefghijklm1n!"));
        assertFalse("no lowercase", PasswordRule.accepts("ABCDEFGHIJKLM1N!"));
        assertFalse("no digit", PasswordRule.accepts("Abcdefghijklmno!"));
        assertFalse("no special", PasswordRule.accepts("Abcdefghijklm1no"));
        assertFalse("a space is not one of T10's specials", PasswordRule.accepts("Abcdefghijklm1n "));
        assertFalse(PasswordRule.accepts(""));
        assertFalse(PasswordRule.accepts(null));
    }

    @Test
    public void theRuleIsHiFsOne() {
        assertEquals(16, PasswordRule.MIN_LENGTH);
        assertEquals("@$!%*?&#_+=^§-", PasswordRule.SPECIAL);
    }
}
