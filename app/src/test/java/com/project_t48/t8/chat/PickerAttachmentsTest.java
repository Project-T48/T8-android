package com.project_t48.t8.chat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.model.modelMedia;
import com.projectt48.T6.model.modelMediaSend;

import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Le tri de la table que le sélecteur de médias rend : seules les entrées nouvelles deviennent des
 * pièces jointes, quel que soit le nombre de fois où la table revient.
 */
public class PickerAttachmentsTest {

    private final AtomicInteger counter = new AtomicInteger();
    private final PickerAttachments attachments =
            new PickerAttachments(() -> "send" + counter.incrementAndGet(), () -> 777L);

    private static modelMedia media(String name) {
        final modelMedia media = new modelMedia();
        media.setName(name);
        return media;
    }

    private static Map<String, modelMedia> table(Object... keysAndMedias) {
        final Map<String, modelMedia> table = new LinkedHashMap<>();
        for (int i = 0; i < keysAndMedias.length; i += 2) {
            table.put((String) keysAndMedias[i], (modelMedia) keysAndMedias[i + 1]);
        }
        return table;
    }

    @Test
    public void uneEntreeNouvelleDevientUnePieceJointe() {
        final modelMedia photo = media("a.jpg");

        final List<modelMediaSend> added = attachments.added(table("k1", photo));

        assertEquals(1, added.size());
        assertSame(photo, added.get(0).getMediaSelectedBrut());
        assertEquals(777L, added.get(0).getDate());
        assertEquals("send1", added.get(0).getIdSend());
    }

    @Test
    public void uneEntreeRetireeNeRevientPasTantQueLaGalerieLaTient() {
        final modelMedia photo = media("a.jpg");
        final String idSend = attachments.added(table("k1", photo)).get(0).getIdSend();

        attachments.forget(idSend);

        assertEquals(0, attachments.size());
        assertTrue("la même ouverture de la galerie la nomme encore", attachments.added(table("k1", photo, "k2", media("b.jpg")))
                .stream().noneMatch(m -> m.getMediaSelectedBrut() == photo));
        attachments.added(table("k3", media("c.jpg")));
        assertEquals("une nouvelle ouverture peut la choisir de nouveau", 1, attachments.added(table("k1", photo)).size());
    }

    @Test
    public void retirerUnePieceDeLaCameraNeTouchePasLaGalerie() {
        attachments.added(table("k1", media("a.jpg")));
        attachments.forget("camera-1");
        attachments.forget(null);
        assertEquals(1, attachments.size());
    }

    @Test
    public void laMemeTableRendueDeuxFoisNeJointRienDeNouveau() {
        final Map<String, modelMedia> table = table("k1", media("a.jpg"));
        attachments.added(table);

        assertTrue(attachments.added(table).isEmpty());
        assertEquals(1, attachments.size());
    }

    @Test
    public void uneTableQuiGrossitNeDonneQueLesNouvelles() {
        final modelMedia first = media("a.jpg");
        final modelMedia second = media("b.jpg");
        attachments.added(table("k1", first));

        final List<modelMediaSend> added = attachments.added(table("k1", first, "k2", second));

        assertEquals(1, added.size());
        assertSame(second, added.get(0).getMediaSelectedBrut());
    }

    @Test
    public void lesEntreesSontJointesDansLOrdreDeLaTable() {
        final List<modelMediaSend> added = attachments.added(
                table("k3", media("c.jpg"), "k1", media("a.jpg"), "k2", media("b.jpg")));

        assertEquals("c.jpg", added.get(0).getMediaSelectedBrut().getName());
        assertEquals("a.jpg", added.get(1).getMediaSelectedBrut().getName());
        assertEquals("b.jpg", added.get(2).getMediaSelectedBrut().getName());
        // chaque pièce a son identifiant d'envoi
        assertEquals("send1", added.get(0).getIdSend());
        assertEquals("send3", added.get(2).getIdSend());
    }

    @Test
    public void uneTableAbsenteOuVideNeJointRien() {
        assertTrue(attachments.added(null).isEmpty());
        assertTrue(attachments.added(table()).isEmpty());
    }

    @Test
    public void apresClearToutesLesEntreesSontDeNouveauNouvelles() {
        final Map<String, modelMedia> table = table("k1", media("a.jpg"));
        attachments.added(table);

        attachments.clear();

        assertEquals(0, attachments.size());
        assertEquals(1, attachments.added(table).size());
    }
}
