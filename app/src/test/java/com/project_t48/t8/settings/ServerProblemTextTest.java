package com.project_t48.t8.settings;

import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.HashSet;
import java.util.Set;
import com.projectt48.T7.net.ServerAddress;

/**
 * Chaque raison de refus d'une adresse a son texte, et chacun est différent : une raison ajoutée sans son texte
 * lèverait à l'écran, devant l'utilisateur qui vient de se tromper.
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
