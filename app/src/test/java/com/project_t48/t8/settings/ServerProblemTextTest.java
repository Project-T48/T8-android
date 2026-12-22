package com.project_t48.t8.settings;

import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;
import com.projectt48.T7.net.ServerAddress;

/**
 * Each reason for refusing an address has its text, and each is different: a reason added without its text would
 * throw on the screen, in front of the user who has just made a mistake.
 */
public class ServerProblemTextTest {

    @Test
    public void chaqueRaisonADonTexteDistinct() {
        final Set<Integer> seen = new HashSet<>();
        for (ServerAddress.Problem problem : ServerAddress.Problem.values()) {
            final int text = ServerProblemText.of(problem);
            assertNotEquals(problem.name(), 0, text);
            assertTrue(problem.name(), seen.add(text));
        }
    }
}
