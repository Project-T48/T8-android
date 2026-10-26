package com.project_t48.t8.adapter.publicinfo;

import static com.project_t48.t8.adapter.publicinfo.PublicInfoAccess.Condition.OPEN;
import static com.project_t48.t8.adapter.publicinfo.PublicInfoAccess.Condition.PRIVATE;
import static com.project_t48.t8.adapter.publicinfo.PublicInfoAccess.Condition.PROTECTED;
import static com.project_t48.t8.adapter.publicinfo.PublicInfoAccess.Report.ALREADY;
import static com.project_t48.t8.adapter.publicinfo.PublicInfoAccess.Report.AVAILABLE;
import static com.project_t48.t8.adapter.publicinfo.PublicInfoAccess.Report.NONE;
import static com.project_t48.t8.adapter.publicinfo.PublicInfoAccess.Report.OWN;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.enums.enumTypeGroup;

import org.junit.Test;

/**
 * La décision de la fiche d'un groupe : public, protégé ou privé, suivi ou non, même niveau ou non, et le
 * signalement. Les valeurs sont celles que la fiche lit ; rien ici ne demande un appareil.
 */
public class PublicInfoAccessTest {

    /** Un visiteur qui n'est pas l'auteur de la fiche, auteur connu, rien de signalé. */
    private static PublicInfoAccess visitor(enumTypeGroup type, boolean known, boolean followed, boolean sameLevel) {
        return PublicInfoAccess.ofGroup(type, false, known, followed, sameLevel, true, false);
    }

    /** Ce que la fiche propose : suivre, inviter, demander. */
    private static void assertActions(PublicInfoAccess access, boolean follow, boolean invite, boolean request) {
        assertEquals("suivre", follow, access.canFollow());
        assertEquals("inviter", invite, access.canInvite());
        assertEquals("demander", request, access.canRequest());
    }

    // --- groupe public

    @Test
    public void unGroupePublicNonRejointSeSuitSeRejointEtSInvite() {
        final PublicInfoAccess access = visitor(enumTypeGroup.Public, false, false, false);

        assertFalse(access.isKnown());
        assertEquals(OPEN, access.condition());
        assertTrue(access.showsFavorite());
        assertFalse(access.isMarked());
        assertActions(access, true, true, false);
    }

    @Test
    public void unGroupePublicDejaSuiviAllumeLEtoileEtNeProposeRien() {
        final PublicInfoAccess access = visitor(enumTypeGroup.Public, true, true, false);

        assertTrue(access.isKnown());
        assertTrue(access.showsFavorite());
        assertTrue(access.isMarked());
        assertActions(access, false, false, false);
    }

    @Test
    public void unGroupePublicSimplementDemandeResteAllumeSansRienProposer() {
        // « connu » couvre aussi une demande en attente : le groupe n'est plus à suivre, sans être suivi
        final PublicInfoAccess access = visitor(enumTypeGroup.Public, true, false, false);

        assertTrue(access.isMarked());
        assertActions(access, false, false, false);
    }

    // --- groupe protégé

    @Test
    public void unGroupeProtegeDuMemeNiveauSeSuitSansInvitation() {
        final PublicInfoAccess access = visitor(enumTypeGroup.Protected, false, false, true);

        assertEquals(OPEN, access.condition());
        assertTrue(access.showsFavorite());
        assertFalse(access.isMarked());
        assertActions(access, true, false, false);
    }

    @Test
    public void unGroupeProtegeDuMemeNiveauDejaSuiviAllumeLEtoile() {
        final PublicInfoAccess access = visitor(enumTypeGroup.Protected, true, true, true);

        assertTrue(access.isMarked());
        assertActions(access, false, false, false);
    }

    @Test
    public void unGroupeProtegeDUnAutreNiveauSeVoitSansSeSuivre() {
        final PublicInfoAccess access = visitor(enumTypeGroup.Protected, false, false, false);

        assertEquals(PROTECTED, access.condition());
        assertTrue(access.showsFavorite());
        assertFalse(access.isMarked());
        assertActions(access, false, false, false);
    }

    @Test
    public void unGroupeProtegeDUnAutreNiveauNEstJamaisAllumeMemeSiLeSuiviExiste() {
        // le niveau de l'auteur a pu changer depuis le suivi : l'étoile ne dit pas « suivi »
        final PublicInfoAccess access = visitor(enumTypeGroup.Protected, true, true, false);

        assertFalse(access.isMarked());
        assertActions(access, false, false, false);
    }

    // --- groupe privé

    @Test
    public void unGroupePriveNonRejointSeDemandeEtNeMontrePasLEtoile() {
        final PublicInfoAccess access = visitor(enumTypeGroup.Private, false, false, true);

        assertEquals(PRIVATE, access.condition());
        assertFalse(access.showsFavorite());
        assertActions(access, false, false, true);
    }

    @Test
    public void unGroupePriveDemandeMaisPasEncoreAccepteNeSeDemandePlusEtResteFerme() {
        final PublicInfoAccess access = visitor(enumTypeGroup.Private, true, false, true);

        assertEquals(PRIVATE, access.condition());
        assertTrue(access.showsFavorite());
        assertTrue(access.isMarked());
        assertActions(access, false, false, false);
    }

    @Test
    public void unGroupePriveSuiviEstOuvertEtSonEtoileEstAllumee() {
        final PublicInfoAccess access = visitor(enumTypeGroup.Private, true, true, false);

        assertEquals(OPEN, access.condition());
        assertTrue(access.showsFavorite());
        assertTrue(access.isMarked());
        assertActions(access, false, false, false);
    }

    // --- le visiteur, le type, le niveau

    @Test
    public void laFicheDeSoiMemeNeProposeAucuneAction() {
        for (enumTypeGroup type : enumTypeGroup.values()) {
            final PublicInfoAccess access = PublicInfoAccess.ofGroup(type, true, false, false, true, true, false);

            assertFalse(type.name(), access.showsFavorite());
            assertActions(access, false, false, false);
        }
    }

    @Test
    public void unTypeInconnuNeProposeRienEtNAnnonceAucunStatut() {
        final PublicInfoAccess access = visitor(null, false, false, true);

        assertNull(access.condition());
        assertFalse(access.showsFavorite());
        assertActions(access, false, false, false);
    }

    @Test
    public void leNiveauNeCompteQuePourUnGroupeProtege() {
        for (enumTypeGroup type : new enumTypeGroup[]{enumTypeGroup.Public, enumTypeGroup.Private}) {
            for (boolean known : new boolean[]{false, true}) {
                for (boolean followed : new boolean[]{false, true}) {
                    final PublicInfoAccess same = visitor(type, known, followed, true);
                    final PublicInfoAccess other = visitor(type, known, followed, false);

                    assertEquals(same.condition(), other.condition());
                    assertEquals(same.isMarked(), other.isMarked());
                    assertActions(other, same.canFollow(), same.canInvite(), same.canRequest());
                }
            }
        }
    }

    // --- signalement

    @Test
    public void unGroupeSansAuteurNeSeSignalePas() {
        final PublicInfoAccess access = PublicInfoAccess.ofGroup(enumTypeGroup.Public, false, false, false, false, false, false);

        assertEquals(NONE, access.report());
        assertFalse(access.canReport());
    }

    @Test
    public void unGroupeDeSoiMemeNeSeSignalePas() {
        assertEquals(OWN, PublicInfoAccess.ofGroup(enumTypeGroup.Public, true, false, false, false, true, false).report());
    }

    @Test
    public void unGroupeDejaSignaleNeSeSignaleQuUneFois() {
        final PublicInfoAccess access = PublicInfoAccess.ofGroup(enumTypeGroup.Public, false, false, false, false, true, true);

        assertEquals(ALREADY, access.report());
        assertFalse(access.canReport());
    }

    @Test
    public void unGroupeEtrangerNonSignaleSeSignale() {
        assertTrue(visitor(enumTypeGroup.Public, false, false, false).canReport());
        assertEquals(AVAILABLE, visitor(enumTypeGroup.Private, false, false, false).report());
    }

    @Test
    public void leSignalementDUnContenuDistingueSonAuteurLeDejaSignaleEtLeLibre() {
        // l'utilisateur et le message : la comparaison porte sur le visiteur, pas sur la fiche elle-même
        assertEquals(OWN, PublicInfoAccess.report(true, false));
        assertEquals(OWN, PublicInfoAccess.report(true, true));
        assertEquals(ALREADY, PublicInfoAccess.report(false, true));
        assertEquals(AVAILABLE, PublicInfoAccess.report(false, false));
    }
}
