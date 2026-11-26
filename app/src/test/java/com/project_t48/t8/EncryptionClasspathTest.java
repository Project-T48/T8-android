package com.project_t48.t8;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import com.projectt48.globalEncryptCore.enumClass.enumAlgoSymmetric;
import com.projectt48.globalEncryptCore.enumClass.enumLevel;
import com.projectt48.globalEncryptCore.model.parameterEncrypt;
import com.projectt48.globalEncryptVector.api.globalEncrypt;

import org.junit.Test;

/**
 * Le chiffrement de T7 traverse globalEncrypt-vector puis modelUnify, qui journalise par slf4j. Ce test
 * tourne avec le seul classpath de l'application : si une bibliothèque exigée à l'exécution n'est pas
 * déclarée dans {@code app/build.gradle}, il échoue ici sur une {@link NoClassDefFoundError} au lieu de
 * faire tomber l'application au premier message envoyé.
 *
 * <p>Since T7 1.2.0 its encryption class is internal (HiF T8-VERS-T7.md, phase 1): the test calls the same
 * library with the same parameters as T7 does.
 */
public class EncryptionClasspathTest {

    private static String encrypt(String plain) {
        final parameterEncrypt param = new parameterEncrypt();
        param.setPlainText(plain);
        param.setSymmetricOnly(true);
        param.setCompress(false);
        param.setLevel(enumLevel.normal);
        param.setAlgoSymmetric(enumAlgoSymmetric.AES);
        return globalEncrypt.encryptData(param);
    }

    @Test
    public void unTexteSimpleFaitLeTourDuChiffrement() {
        final String chiffre = encrypt("bonjour");

        assertFalse(chiffre.isEmpty());
        assertEquals("bonjour", globalEncrypt.decryptData(chiffre));
    }

    @Test
    public void unTexteQuiCommenceParUnChevronFaitLeTourDuChiffrement() {
        // « <3 » ou « <b>salut</b> » : modelUnify en teste la validité comme document XML
        assertEquals("<3 merci", globalEncrypt.decryptData(encrypt("<3 merci")));
    }

    @Test
    public void unTexteAvecDeuxPointsFaitLeTourDuChiffrement() {
        // « 12:30 » ou « ok : oui » : modelUnify en teste la validité comme document YAML
        assertEquals("rendez-vous à 12:30", globalEncrypt.decryptData(encrypt("rendez-vous à 12:30")));
    }
}
