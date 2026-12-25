package com.project_t48.t8;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import com.projectt48.globalEncryptCore.enumClass.enumAlgoSymmetric;
import com.projectt48.globalEncryptCore.enumClass.enumLevel;
import com.projectt48.globalEncryptCore.model.parameterEncrypt;
import com.projectt48.globalEncryptVector.api.globalEncrypt;

import org.junit.Test;

/**
 * T7's encryption goes through globalEncrypt-vector then globalModel, which logs through slf4j. This test runs with
 * the application's classpath alone: if a library required at run time is not declared in {@code app/build.gradle},
 * it fails here on a {@link NoClassDefFoundError} instead of crashing the application at the first message sent.
 *
 * <p>Since T7 1.2.0 its encryption class is internal (HiF T8-VERS-T7.md, phase 1): the test calls the same library
 * with the same parameters as T7 does.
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
        // « <3 » or « <b>salut</b> »: globalModel tests its validity as an XML document
        assertEquals("<3 merci", globalEncrypt.decryptData(encrypt("<3 merci")));
    }

    @Test
    public void unTexteAvecDeuxPointsFaitLeTourDuChiffrement() {
        // « 12:30 » or « ok : oui »: globalModel tests its validity as a YAML document
        assertEquals("rendez-vous à 12:30", globalEncrypt.decryptData(encrypt("rendez-vous à 12:30")));
    }
}
