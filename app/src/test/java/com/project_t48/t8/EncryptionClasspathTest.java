package com.project_t48.t8;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import com.projectt48.T7.part.encryption;

import org.junit.Test;

/**
 * Le chiffrement de T7 traverse globalEncrypt-vector puis modelUnify, qui journalise par slf4j. Ce test
 * tourne avec le seul classpath de l'application : si une bibliothèque exigée à l'exécution n'est pas
 * déclarée dans {@code app/build.gradle}, il échoue ici sur une {@link NoClassDefFoundError} au lieu de
 * faire tomber l'application au premier message envoyé.
 */
public class EncryptionClasspathTest {

    @Test
    public void unTexteSimpleFaitLeTourDuChiffrement() {
        final String chiffre = encryption.encrypt("bonjour");

        assertFalse(chiffre.isEmpty());
        assertEquals("bonjour", encryption.decrypt(chiffre));
    }

    @Test
    public void unTexteQuiCommenceParUnChevronFaitLeTourDuChiffrement() {
        // « <3 » ou « <b>salut</b> » : modelUnify en teste la validité comme document XML
        final String chiffre = encryption.encrypt("<3 merci");

        assertEquals("<3 merci", encryption.decrypt(chiffre));
    }

    @Test
    public void unTexteAvecDeuxPointsFaitLeTourDuChiffrement() {
        // « 12:30 » ou « ok : oui » : modelUnify en teste la validité comme document YAML
        final String chiffre = encryption.encrypt("rendez-vous à 12:30");

        assertEquals("rendez-vous à 12:30", encryption.decrypt(chiffre));
    }
}
