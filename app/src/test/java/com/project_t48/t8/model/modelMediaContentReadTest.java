package com.project_t48.t8.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.modelMedia;
import com.projectt48.T6.model.modelMediaSend;
import com.projectt48.T6.model.modelMessageGroup;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * Quels médias d'un message la ligne du chat affiche, à quelle adresse, et de quel genre. Tout ce qui
 * est ici s'exécute sur la JVM ; l'affichage (Glide, le lecteur) demande un appareil.
 */
public class modelMediaContentReadTest {

    private static final String BASE = "RessourceUser/u1/ressources_Group_g1/media_message_m1/";

    private static modelMessageGroup message(modelMedia... medias) {
        final modelMessageGroup message = new modelMessageGroup();
        message.setIdUser("u1");
        message.setIdGroup("g1");
        message.setIdMessage("m1");
        final ArrayList<modelMediaSend> sends = new ArrayList<>();
        for (modelMedia media : medias) {
            final modelMediaSend send = new modelMediaSend();
            send.setMediaSelectedBrut(media);
            sends.add(send);
        }
        message.setMediaSends(sends);
        return message;
    }

    private static modelMedia media(String name, String path, String extension, enumRefMedia type) {
        final modelMedia media = new modelMedia();
        media.setName(name);
        media.setPath(path);
        media.setExtension(extension);
        media.setMediaType(type);
        return media;
    }

    @Test
    public void unMessageSansMediaNeDonneRien() {
        assertTrue(modelMediaContentRead.of(null).isEmpty());
        assertTrue(modelMediaContentRead.of(new modelMessageGroup()).isEmpty());
        assertTrue(modelMediaContentRead.of(message()).isEmpty());
    }

    @Test
    public void l_historiqueRendLAdresseEnregistreeParLeServeur() {
        final List<modelMediaContentRead> reads = modelMediaContentRead.of(message(
                media("photo.jpg", BASE + "photo.jpg", "jpg", enumRefMedia.simpleImage)));
        assertEquals(1, reads.size());
        assertEquals(BASE + "photo.jpg", reads.get(0).getUrl());
        assertEquals(modelMediaContentRead.TYPE_IMAGE, reads.get(0).getType());
    }

    @Test
    public void laBarreInitialeDuCheminEnregistreEstRetiree() {
        final List<modelMediaContentRead> reads = modelMediaContentRead.of(message(
                media("photo.jpg", "/" + BASE + "photo.jpg", "jpg", enumRefMedia.simpleImage)));
        assertEquals(BASE + "photo.jpg", reads.get(0).getUrl());
    }

    @Test
    public void unMessageEnDirectRecalculeLAdresseDepuisLeMessage() {
        // le flux porte le chemin du fichier sur l'appareil de l'auteur : il ne dit rien au lecteur
        final List<modelMediaContentRead> reads = modelMediaContentRead.of(message(
                media("photo 1.jpg", "/storage/emulated/0/DCIM/photo 1.jpg", ".jpg", enumRefMedia.simpleImage)));
        assertEquals(1, reads.size());
        assertEquals(BASE + "photo%201.jpg", reads.get(0).getUrl());
    }

    @Test
    public void leNomManquantSeLitDansLeChemin() {
        final List<modelMediaContentRead> reads = modelMediaContentRead.of(message(
                media(null, "/storage/emulated/0/DCIM/clip.mp4", null, enumRefMedia.simpleVideo)));
        assertEquals(1, reads.size());
        assertEquals(BASE + "clip.mp4", reads.get(0).getUrl());
        assertEquals(modelMediaContentRead.TYPE_VIDEO, reads.get(0).getType());
    }

    @Test
    public void lExtensionPrimeSurLeTypeDeclare() {
        // la caméra envoie « .MP4 » avec un point ; le serveur a pu classer le média en image
        final List<modelMediaContentRead> reads = modelMediaContentRead.of(message(
                media("clip.MP4", BASE + "clip.MP4", ".MP4", enumRefMedia.simpleImage)));
        assertEquals(modelMediaContentRead.TYPE_VIDEO, reads.get(0).getType());
    }

    @Test
    public void uneExtensionInconnueSuitLeTypeDeclare() {
        final List<modelMediaContentRead> reads = modelMediaContentRead.of(message(
                media("a.xyz", BASE + "a.xyz", "xyz", enumRefMedia.simpleVideo),
                media("b.xyz", BASE + "b.xyz", "xyz", enumRefMedia.simpleImage)));
        assertEquals(2, reads.size());
        assertEquals(modelMediaContentRead.TYPE_VIDEO, reads.get(0).getType());
        assertEquals(modelMediaContentRead.TYPE_IMAGE, reads.get(1).getType());
    }

    @Test
    public void unSonNEstPasAffiche() {
        final List<modelMediaContentRead> reads = modelMediaContentRead.of(message(
                media("voix.mp3", BASE + "voix.mp3", "mp3", enumRefMedia.simpleSound),
                media("photo.png", BASE + "photo.png", "png", enumRefMedia.simpleImage)));
        assertEquals(1, reads.size());
        assertEquals(BASE + "photo.png", reads.get(0).getUrl());
    }

    @Test
    public void unMediaSansNomNiCheminEstEcarte() {
        assertTrue(modelMediaContentRead.of(message(
                media(null, null, "jpg", enumRefMedia.simpleImage))).isEmpty());
    }

    @Test
    public void unMessageEnDirectSansIdentifiantNeSaitPasOuChercher() {
        final modelMessageGroup message = message(
                media("photo.jpg", "/storage/emulated/0/DCIM/photo.jpg", "jpg", enumRefMedia.simpleImage));
        message.setIdMessage(null);
        assertTrue(modelMediaContentRead.of(message).isEmpty());
    }

    @Test
    public void lOrdreDuMessageEstGarde() {
        final List<modelMediaContentRead> reads = modelMediaContentRead.of(message(
                media("1.jpg", BASE + "1.jpg", "jpg", enumRefMedia.simpleImage),
                media("2.mp4", BASE + "2.mp4", "mp4", enumRefMedia.simpleVideo),
                media("3.png", BASE + "3.png", "png", enumRefMedia.simpleImage)));
        assertEquals(3, reads.size());
        assertEquals(BASE + "1.jpg", reads.get(0).getUrl());
        assertEquals(BASE + "2.mp4", reads.get(1).getUrl());
        assertEquals(BASE + "3.png", reads.get(2).getUrl());
    }

    @Test
    public void encodeChaqueElementDuChemin() {
        assertEquals("a/b%20c/%C3%A9%23%3F%25%2B.png", modelMediaContentRead.encode("a/b c/é#?%+.png"));
        // les caractères sûrs d'un chemin restent tels quels
        assertEquals("A-z_0.9~/x", modelMediaContentRead.encode("A-z_0.9~/x"));
    }

    @Test
    public void encodeEcarteLesElementsQuiRemonteraientLArborescence() {
        assertEquals("a/b", modelMediaContentRead.encode("/a//./../b"));
        assertEquals("", modelMediaContentRead.encode("../.."));
    }
}
