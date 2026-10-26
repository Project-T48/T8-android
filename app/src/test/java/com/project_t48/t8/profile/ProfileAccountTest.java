package com.project_t48.t8.profile;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.enums.enumRefUserUpdate;
import com.projectt48.T6.model.modelUserUpdate;

import org.junit.Test;

/**
 * Ce que le flux change du compte affiché : le nom, la signature et la lecture 13+ de l'utilisateur
 * connecté, et rien d'autre.
 */
public class ProfileAccountTest {

    private static final String ME = "me123";

    private static ProfileAccount account() {
        return new ProfileAccount(ME, "Alice", "Bonjour", "alice@example.org", false, 631_152_000_000L, 1_700_000_000_000L);
    }

    private static modelUserUpdate update(String idUser, enumRefUserUpdate ref, String value) {
        final modelUserUpdate update = new modelUserUpdate();
        update.setIdUser(idUser);
        update.setRefUpdate(ref);
        update.setValueUpdate(value);
        return update;
    }

    @Test
    public void unNouveauNomChangeLeNomSeulement() {
        final ProfileAccount next = account().apply(update(ME, enumRefUserUpdate.name, "Alicia"));
        assertNotNull(next);
        assertEquals("Alicia", next.name());
        assertEquals("Bonjour", next.signature());
        assertEquals("alice@example.org", next.email());
        assertFalse(next.read13Circle());
        assertEquals(Long.valueOf(631_152_000_000L), next.birthDate());
        assertEquals(Long.valueOf(1_700_000_000_000L), next.registrationDate());
    }

    @Test
    public void uneNouvelleSignatureChangeLaSignatureSeulement() {
        final ProfileAccount next = account().apply(update(ME, enumRefUserUpdate.signature, "Salut"));
        assertNotNull(next);
        assertEquals("Alice", next.name());
        assertEquals("Salut", next.signature());
    }

    @Test
    public void laLectureSeLitDansLaValeurTexte() {
        assertTrue(account().apply(update(ME, enumRefUserUpdate.read13Circle, "true")).read13Circle());
        assertFalse(account().apply(update(ME, enumRefUserUpdate.read13Circle, "false")).read13Circle());
        // une valeur illisible vaut « non » : on ne lit pas de contenu signalé par erreur
        assertFalse(account().apply(update(ME, enumRefUserUpdate.read13Circle, "peut-être")).read13Circle());
    }

    @Test
    public void laModificationDUnAutreMembreNeChangeRien() {
        // le flux annonce aussi les noms des autres : le profil de l'utilisateur connecté ne s'y écrit pas
        assertNull(account().apply(update("autre", enumRefUserUpdate.name, "Bob")));
        assertNull(account().apply(update("autre", enumRefUserUpdate.signature, "Hé")));
        assertNull(account().apply(update("autre", enumRefUserUpdate.read13Circle, "true")));
        assertNull(account().apply(update(null, enumRefUserUpdate.name, "Bob")));
    }

    @Test
    public void laPhotoEtUneModificationSansChampNeChangentRien() {
        assertNull(account().apply(update(ME, enumRefUserUpdate.photo, "https://exemple.org/a.jpg")));
        assertNull(account().apply(update(ME, null, "Bob")));
    }

    @Test
    public void uneValeurAbsenteVideLeTexte() {
        assertEquals("", account().apply(update(ME, enumRefUserUpdate.name, null)).name());
        assertEquals("", account().apply(update(ME, enumRefUserUpdate.signature, null)).signature());
    }

    @Test
    public void laMemeValeurRendTouteFoisUnNouveauCompte() {
        // l'écran apprend ainsi que la modification demandée a abouti, même si elle ne change rien
        final ProfileAccount before = account();
        final ProfileAccount next = before.apply(update(ME, enumRefUserUpdate.name, "Alice"));
        assertNotNull(next);
        assertNotSame(before, next);
        assertEquals(before, next);
    }

    @Test
    public void unCompteInconnuSAfficheVide() {
        final ProfileAccount empty = new ProfileAccount("", "", "", "", false, null, null);
        assertFalse(empty.hasBirthDate());
        assertNull(empty.apply(update(ME, enumRefUserUpdate.name, "Bob")));
    }

    @Test
    public void uneDateDeNaissanceNonDonneeEstCachee() {
        assertTrue(account().hasBirthDate());
        assertFalse(new ProfileAccount(ME, "", "", "", false, 0L, null).hasBirthDate());
        assertFalse(new ProfileAccount(ME, "", "", "", false, -5L, null).hasBirthDate());
        assertFalse(new ProfileAccount(ME, "", "", "", false, null, null).hasBirthDate());
    }
}
