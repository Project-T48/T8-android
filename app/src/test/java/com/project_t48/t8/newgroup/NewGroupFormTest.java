package com.project_t48.t8.newgroup;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.newgroup.NewGroupForm.Field;
import com.projectt48.T6.enums.enumTypeGroup;
import com.projectt48.T6.model.modelGroup;

import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;

/**
 * Le formulaire de création d'un groupe : les étiquettes (avec ou sans blanc final, accents, doublons), les
 * champs obligatoires et le groupe construit, daté à la validation.
 */
public class NewGroupFormTest {

    private static NewGroupForm form(String name, String description, String tags) {
        return NewGroupForm.read(name, description, tags, enumTypeGroup.Public);
    }

    // --- étiquettes

    @Test
    public void uneEtiquetteTermineeParUnBlancEstPriseEnSaisie() {
        assertEquals(Arrays.asList("sport", "musique"), NewGroupForm.parseTags("sport musique ", false));
    }

    @Test
    public void laDerniereEtiquetteSansBlancAttendEnSaisieMaisCompteALaValidation() {
        assertEquals(Collections.singletonList("sport"), NewGroupForm.parseTags("sport musique", false));
        assertEquals(Arrays.asList("sport", "musique"), NewGroupForm.parseTags("sport musique", true));
    }

    @Test
    public void uneEtiquetteNePorteNiLeBlancNiLeResteDeLaSaisie() {
        // elles étaient stockées avec leur blanc final (« sport  »)
        assertEquals(Collections.singletonList("sport"), NewGroupForm.parseTags("sport\t", false));
        assertEquals(Arrays.asList("a", "b"), NewGroupForm.parseTags("  a   b  ", false));
    }

    @Test
    public void lesAccentsLesChiffresLeTiretEtLeSoulignementSontPermis() {
        assertEquals(Arrays.asList("café", "été_2024", "rock-n-roll"), NewGroupForm.parseTags("café été_2024 rock-n-roll", true));
    }

    @Test
    public void lesDoublonsSontRetiresEtLOrdreGarde() {
        assertEquals(Arrays.asList("b", "a"), NewGroupForm.parseTags("b a b a", true));
    }

    @Test
    public void uneSaisieSansEtiquetteNEnDonneAucune() {
        assertTrue(NewGroupForm.parseTags("", true).isEmpty());
        assertTrue(NewGroupForm.parseTags("   ", true).isEmpty());
        assertTrue(NewGroupForm.parseTags("***", true).isEmpty());
    }

    // --- champs obligatoires

    @Test
    public void unFormulaireCompletNeManqueDeRien() {
        assertTrue(form("Nom", "Description", "sport").validate().isEmpty());
    }

    @Test
    public void chaqueChampVideEstSignaleDansLOrdreDeLEcran() {
        assertEquals(EnumSet.of(Field.NAME, Field.DESCRIPTION, Field.TAGS), form("", "", "").validate());
        assertEquals(EnumSet.of(Field.DESCRIPTION), form("Nom", "", "sport").validate());
        assertEquals(EnumSet.of(Field.TAGS), form("Nom", "Description", "").validate());
    }

    @Test
    public void unChampDeBlancsEstVide() {
        assertEquals(EnumSet.of(Field.NAME, Field.DESCRIPTION), form("   ", "\n ", "sport").validate());
    }

    @Test
    public void laDerniereEtiquetteSansBlancSuffitALaValidation() {
        assertTrue(form("Nom", "Description", "sport").validate().isEmpty());
    }

    @Test
    public void desCaracteresSansEtiquetteLaissentLeChampVide() {
        assertEquals(EnumSet.of(Field.TAGS), form("Nom", "Description", "?! ...").validate());
    }

    // --- le groupe construit

    @Test
    public void leGroupePorteLesChampsRognesLeTypeEtLesIdentifiants() {
        final modelGroup group = NewGroupForm.read("  Mon groupe ", " ma description\n", "sport musique", enumTypeGroup.Private)
                .toGroup("g1", "u1", Clock.systemUTC());

        assertEquals("Mon groupe", group.getName());
        assertEquals("ma description", group.getDescriptif());
        assertEquals(Arrays.asList("sport", "musique"), group.getTags());
        assertEquals(enumTypeGroup.Private, group.getTypeGroup());
        assertEquals("g1", group.getIdGroup());
        assertEquals("u1", group.getIdUser());
    }

    @Test
    public void leGroupeEstDateALInstantDeLaConstructionEtNonDeLaLecture() {
        final NewGroupForm form = form("Nom", "Description", "sport");

        final Clock first = Clock.fixed(Instant.ofEpochMilli(1_000L), ZoneOffset.UTC);
        final Clock later = Clock.fixed(Instant.ofEpochMilli(3_600_000L), ZoneOffset.UTC);

        assertEquals(1_000L, (long) form.toGroup("g1", "u1", first).getDate());
        assertEquals(3_600_000L, (long) form.toGroup("g1", "u1", later).getDate());
    }

    @Test
    public void sansTypeChoisiLeGroupeEstPublic() {
        final modelGroup group = NewGroupForm.read("Nom", "Description", "sport", null)
                .toGroup("g1", "u1", Clock.systemUTC());

        assertEquals(enumTypeGroup.Public, group.getTypeGroup());
    }

    @Test
    public void lesEtiquettesDuGroupeSontUneCopie() {
        final NewGroupForm form = form("Nom", "Description", "sport");
        final modelGroup one = form.toGroup("g1", "u1", Clock.systemUTC());
        one.getTags().add("autre");

        assertEquals(Collections.singletonList("sport"), form.toGroup("g2", "u1", Clock.systemUTC()).getTags());
    }
}
