package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.model.modelMediaContentRead;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.modelMedia;
import com.projectt48.T6.model.modelMediaSend;
import com.projectt48.T6.model.modelMessageGroup;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * Ce que l'annonce d'un message à médias révèle aux autres membres du groupe. Elle part avant le
 * dépôt, avec les objets de l'écran de saisie : ils portent le chemin du fichier sur le téléphone de
 * l'auteur, qui ne doit pas sortir.
 */
public class fonctionAttachMediaTest {

    private static final String LOCAL = "/storage/emulated/0/DCIM/Camera/IMG_0001.jpg";

    private static modelMediaSend send(String name, String path, String extension, enumRefMedia type) {
        final modelMedia media = new modelMedia();
        media.setName(name);
        media.setPath(path);
        media.setExtension(extension);
        media.setMediaType(type);
        media.setSize(3L);

        final modelMediaSend send = new modelMediaSend();
        send.setMediaSelectedBrut(media);
        send.setIdSend("s1");
        send.setPosition(2);
        send.setDate(1234L);
        return send;
    }

    private static List<modelMediaSend> one() {
        final List<modelMediaSend> list = new ArrayList<>();
        list.add(send("IMG_0001.jpg", LOCAL, ".jpg", enumRefMedia.simpleImage));
        return list;
    }

    @Test
    public void l_annonceNePorteJamaisLeCheminDuTelephone() {
        final List<modelMediaSend> announced = fonctionAttachMedia.announcedMedias("u1", "g1", "m1", one());

        assertEquals(1, announced.size());
        final String path = announced.get(0).getMediaSelectedBrut().getPath();
        assertFalse(path.contains("/storage"));
        assertFalse(path.contains("DCIM"));
        assertEquals("RessourceUser/u1/ressources_Group_g1/media_message_m1/IMG_0001.jpg", path);
    }

    @Test
    public void l_annonceGardeCeQuiSertAuLecteur() {
        final modelMediaSend sent = announcedOne();

        assertEquals("IMG_0001.jpg", sent.getMediaSelectedBrut().getName());
        assertEquals(".jpg", sent.getMediaSelectedBrut().getExtension());
        assertEquals(enumRefMedia.simpleImage, sent.getMediaSelectedBrut().getMediaType());
        assertEquals(Long.valueOf(3L), sent.getMediaSelectedBrut().getSize());
        assertEquals("s1", sent.getIdSend());
        assertEquals(2, sent.getPosition());
        assertEquals(1234L, sent.getDate());
    }

    @Test
    public void lesObjetsDeLEcranDeSaisieNeSontPasModifies() {
        final List<modelMediaSend> source = one();
        final modelMediaSend original = source.get(0);

        final List<modelMediaSend> announced = fonctionAttachMedia.announcedMedias("u1", "g1", "m1", source);

        // le dépôt lit ce chemin et la réduction d'image le change : l'annonce n'y touche pas
        assertEquals(LOCAL, original.getMediaSelectedBrut().getPath());
        assertNotSame(original, announced.get(0));
        assertNotSame(original.getMediaSelectedBrut(), announced.get(0).getMediaSelectedBrut());
    }

    @Test
    public void lAnnonceEtLeMessageDefinitifPointentAuMemeFichier() {
        // le lecteur recalcule l'adresse d'un chemin qui n'est pas distant ; annoncée ou déduite, elle est la même
        final modelMessageGroup message = new modelMessageGroup();
        message.setIdUser("u1");
        message.setIdGroup("g1");
        message.setIdMessage("m1");
        message.setMediaSends(new ArrayList<>(fonctionAttachMedia.announcedMedias("u1", "g1", "m1", one())));

        final modelMessageGroup fromLocalPath = new modelMessageGroup();
        fromLocalPath.setIdUser("u1");
        fromLocalPath.setIdGroup("g1");
        fromLocalPath.setIdMessage("m1");
        fromLocalPath.setMediaSends(new ArrayList<>(one()));

        final List<modelMediaContentRead> announced = modelMediaContentRead.of(message);
        assertEquals(1, announced.size());
        assertEquals(modelMediaContentRead.of(fromLocalPath).get(0).getUrl(), announced.get(0).getUrl());
        assertEquals("RessourceUser/u1/ressources_Group_g1/media_message_m1/IMG_0001.jpg", announced.get(0).getUrl());
    }

    @Test
    public void unMediaSansNomEstEcarte() {
        final List<modelMediaSend> list = one();
        list.add(send("", LOCAL, ".jpg", enumRefMedia.simpleImage));
        list.add(send(null, LOCAL, ".jpg", enumRefMedia.simpleImage));
        list.add(new modelMediaSend());
        list.add(null);

        assertEquals(1, fonctionAttachMedia.announcedMedias("u1", "g1", "m1", list).size());
    }

    @Test
    public void sansAuteurGroupeOuMessageRienNEstAnnonce() {
        assertTrue(fonctionAttachMedia.announcedMedias(null, "g1", "m1", one()).isEmpty());
        assertTrue(fonctionAttachMedia.announcedMedias("u1", "", "m1", one()).isEmpty());
        assertTrue(fonctionAttachMedia.announcedMedias("u1", "g1", null, one()).isEmpty());
        assertTrue(fonctionAttachMedia.announcedMedias("u1", "g1", "m1", null).isEmpty());
        assertTrue(fonctionAttachMedia.announcedMedias("u1", "g1", "m1", new ArrayList<>()).isEmpty());
    }

    private static modelMediaSend announcedOne() {
        return fonctionAttachMedia.announcedMedias("u1", "g1", "m1", one()).get(0);
    }
}
