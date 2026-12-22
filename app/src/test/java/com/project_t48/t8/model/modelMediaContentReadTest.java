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
 * Which media of a message the chat's row displays, at what address, and of what kind. Everything here runs on the
 * JVM; the display (Glide, the player) requires a device.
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
        // the stream carries the file's path on the author's device: it tells the reader nothing
        final List<modelMediaContentRead> reads = modelMediaContentRead.of(message(
                media("photo.jpg", "/storage/emulated/0/DCIM/photo.jpg", ".jpg", enumRefMedia.simpleImage)));
        assertEquals(1, reads.size());
        assertEquals(BASE + "photo.jpg", reads.get(0).getUrl());
    }

    @Test
    public void theComputedAddressUsesTheNameTheUploadSends() {
        // the upload sends IMG_0001.jpg for a camera name with a space (the server never renames), so the
        // reader of a live message looks for that name and not for the one with the space
        final List<modelMediaContentRead> reads = modelMediaContentRead.of(message(
                media("IMG 0001.jpg", "/storage/emulated/0/DCIM/IMG 0001.jpg", ".jpg", enumRefMedia.simpleImage)));
        assertEquals(1, reads.size());
        assertEquals(BASE + "IMG_0001.jpg", reads.get(0).getUrl());
    }

    @Test
    public void aMediaWhoseNameCannotBeStoredIsDropped() {
        assertTrue(modelMediaContentRead.of(message(
                media("...", "/storage/emulated/0/DCIM/x.jpg", ".jpg", enumRefMedia.simpleImage))).isEmpty());
    }

    @Test
    public void theRecordedAddressIsKeptAsIs() {
        // not encoded here: ResourceAccess builds the address and encodes each segment
        final List<modelMediaContentRead> reads = modelMediaContentRead.of(message(
                media("a b.jpg", BASE + "a b.jpg", "jpg", enumRefMedia.simpleImage)));
        assertEquals(BASE + "a b.jpg", reads.get(0).getUrl());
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
        // the camera sends « .MP4 » with a dot; the server may have classified the media as an image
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
    public void unSonAUneTuileDeLecture() {
        final List<modelMediaContentRead> reads = modelMediaContentRead.of(message(
                media("voix.mp3", BASE + "voix.mp3", "mp3", enumRefMedia.simpleSound),
                media("photo.png", BASE + "photo.png", "png", enumRefMedia.simpleImage)));
        assertEquals(2, reads.size());
        assertEquals(BASE + "voix.mp3", reads.get(0).getUrl());
        assertEquals(modelMediaContentRead.TYPE_SOUND, reads.get(0).getType());
        assertEquals(BASE + "photo.png", reads.get(1).getUrl());
        assertEquals(modelMediaContentRead.TYPE_IMAGE, reads.get(1).getType());
    }

    @Test
    public void lNomDuFichierEstLeDernierElementDuChemin() {
        final List<modelMediaContentRead> reads = modelMediaContentRead.of(message(
                media("voix 1.mp3", BASE + "voix 1.mp3", "mp3", enumRefMedia.simpleSound),
                media("clip.mp4", "/storage/emulated/0/DCIM/clip.mp4", ".mp4", enumRefMedia.simpleVideo)));
        assertEquals("voix 1.mp3", reads.get(0).getName());
        assertEquals("clip.mp4", reads.get(1).getName());
    }

    @Test
    public void unSonDontLExtensionEstInconnueNEstPasAffiche() {
        // declared a sound, but nothing in the extension confirms it: the player does not have to guess
        assertTrue(modelMediaContentRead.of(message(
                media("voix.xyz", BASE + "voix.xyz", "xyz", enumRefMedia.simpleSound))).isEmpty());
    }

    @Test
    public void lesTypesDeTuileSontDistincts() {
        // each is also the list's view type: two kinds do not share a recycled row
        final int[] types = {modelMediaContentRead.TYPE_IMAGE, modelMediaContentRead.TYPE_SOUND,
                modelMediaContentRead.TYPE_VIDEO};
        assertEquals(3, java.util.Arrays.stream(types).distinct().count());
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
}
