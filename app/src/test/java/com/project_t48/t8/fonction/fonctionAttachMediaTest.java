package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.model.modelMediaContentRead;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.modelMedia;
import com.projectt48.T6.model.modelMediaSend;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T7.api.resources;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/**
 * What the announcement of a message with media reveals to the other members of the group. It leaves before the
 * upload, with the input screen's objects: they carry the file's path on the author's phone, which must not get out.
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

        // the upload reads this path and image reduction changes it: the announcement does not touch it
        assertEquals(LOCAL, original.getMediaSelectedBrut().getPath());
        assertNotSame(original, announced.get(0));
        assertNotSame(original.getMediaSelectedBrut(), announced.get(0).getMediaSelectedBrut());
    }

    @Test
    public void lAnnonceEtLeMessageDefinitifPointentAuMemeFichier() {
        // the reader computes again the address of a path that is not remote; announced or deduced, it is the same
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

    // ---------------------------------------------------------------------------------------------
    // the announced path is the path that is sent
    // ---------------------------------------------------------------------------------------------

    @Test
    public void aCameraNameWithASpaceIsAnnouncedAsTheUploadSendsIt() {
        final List<modelMediaSend> list = new ArrayList<>();
        list.add(send("IMG 0001.jpg", LOCAL, ".jpg", enumRefMedia.simpleImage));

        final List<modelMediaSend> announced = fonctionAttachMedia.announcedMedias("u1", "g1", "m1", list);

        assertEquals(1, announced.size());
        assertEquals("RessourceUser/u1/ressources_Group_g1/media_message_m1/IMG_0001.jpg",
                announced.get(0).getMediaSelectedBrut().getPath());
        // the name shown to the reader stays the one of the file
        assertEquals("IMG 0001.jpg", announced.get(0).getMediaSelectedBrut().getName());
    }

    @Test
    public void thePathIsBuiltFromWhatTheUploadSends() {
        // the upload sends resources.sanitizeDir(dir) and resources.sanitizeFileName(name): the path built
        // here ends with exactly those two, for any name a phone can produce
        for (String name : new String[]{"IMG 0001.jpg", "photo été.JPG", "nul.jpg", "a/b.mp4",
                "x".repeat(100) + ".png", "video (1).mp4", "IMG-0001.jpg", "Screenshot_20260101-120000.png"}) {
            final String dir = fonctionAttachMedia.subDir("g1", "m1");
            final String path = fonctionAttachMedia.remotePath("u1", dir, name);

            assertEquals(name, "RessourceUser/u1/" + resources.sanitizeDir(dir) + "/" + resources.sanitizeFileName(name), path);
            assertTrue(name, resources.isValidUserPath(path));
        }
    }

    @Test
    public void aNameThatCannotBeStoredHasNoPath() {
        assertNull(fonctionAttachMedia.remotePath("u1", fonctionAttachMedia.subDir("g1", "m1"), "..."));
        assertNull(fonctionAttachMedia.remotePath("u1", fonctionAttachMedia.subDir("g1", "m1"), ""));
        assertNull(fonctionAttachMedia.remotePath("u1", fonctionAttachMedia.subDir("g1", "m1"), null));
        assertNull(fonctionAttachMedia.remotePath(null, fonctionAttachMedia.subDir("g1", "m1"), "a.jpg"));
        assertNull(fonctionAttachMedia.remotePath("u1", fonctionAttachMedia.subDir(null, "m1"), "a.jpg"));

        final List<modelMediaSend> list = new ArrayList<>();
        list.add(send("...", LOCAL, ".jpg", enumRefMedia.simpleImage));
        assertTrue(fonctionAttachMedia.announcedMedias("u1", "g1", "m1", list).isEmpty());
    }

    @Test
    public void theMessageFoldersAreTheOnesOfTheConvention() {
        assertEquals("ressources_Group_g1/media_message_m1", fonctionAttachMedia.subDir("g1", "m1"));
        assertEquals("RessourceUser", fonctionAttachMedia.MAIN_DIR);
    }

    @Test
    public void theServerAnswerIsAnnouncedAsItIs() {
        final List<modelMediaSend> list = new ArrayList<>();
        list.add(send("IMG_0001.jpg", LOCAL, ".jpg", enumRefMedia.simpleImage));
        list.add(send("IMG_0002.jpg", LOCAL, ".jpg", enumRefMedia.simpleImage));
        final List<String> uploaded = new ArrayList<>();
        uploaded.add("RessourceUser/u1/ressources_Group_g1/media_message_m1/IMG_0001.jpg");
        // no path was answered for the second one: the computed path is announced
        uploaded.add(null);

        final List<modelMediaSend> announced = fonctionAttachMedia.announcedMedias("u1", "g1", "m1", list, uploaded);

        assertEquals(2, announced.size());
        assertEquals("RessourceUser/u1/ressources_Group_g1/media_message_m1/IMG_0001.jpg",
                announced.get(0).getMediaSelectedBrut().getPath());
        assertEquals("RessourceUser/u1/ressources_Group_g1/media_message_m1/IMG_0002.jpg",
                announced.get(1).getMediaSelectedBrut().getPath());
    }

    @Test
    public void theServerAnswerWinsOverTheComputedPath() {
        final List<String> uploaded = new ArrayList<>();
        uploaded.add("RessourceUser/u1/ressources_Group_g1/media_message_m1/other.jpg");

        final List<modelMediaSend> announced = fonctionAttachMedia.announcedMedias("u1", "g1", "m1", one(), uploaded);

        assertEquals("RessourceUser/u1/ressources_Group_g1/media_message_m1/other.jpg",
                announced.get(0).getMediaSelectedBrut().getPath());
    }

    @Test
    public void anAnnouncementAndItsReaderAgreeOnASanitisedName() {
        // a live message from a sender who announced "IMG_0001.jpg" and a reader that works it out from
        // the name of the file: both land on the path the server stored
        final modelMessageGroup fromAnnouncement = new modelMessageGroup();
        fromAnnouncement.setIdUser("u1");
        fromAnnouncement.setIdGroup("g1");
        fromAnnouncement.setIdMessage("m1");
        final List<modelMediaSend> list = new ArrayList<>();
        list.add(send("IMG 0001.jpg", LOCAL, ".jpg", enumRefMedia.simpleImage));
        fromAnnouncement.setMediaSends(new ArrayList<>(fonctionAttachMedia.announcedMedias("u1", "g1", "m1", list)));

        final modelMessageGroup fromLocalPath = new modelMessageGroup();
        fromLocalPath.setIdUser("u1");
        fromLocalPath.setIdGroup("g1");
        fromLocalPath.setIdMessage("m1");
        fromLocalPath.setMediaSends(new ArrayList<>(list));

        assertEquals(modelMediaContentRead.of(fromLocalPath).get(0).getUrl(),
                modelMediaContentRead.of(fromAnnouncement).get(0).getUrl());
        assertEquals("RessourceUser/u1/ressources_Group_g1/media_message_m1/IMG_0001.jpg",
                modelMediaContentRead.of(fromAnnouncement).get(0).getUrl());
    }

    @Test
    public void theProfileAndBackgroundPathsAreTheOnesOfTheConvention() {
        assertEquals("RessourceUser/u1/ressources_Profil/avatar.jpg",
                com.project_t48.t8.fragment.fragmentUploadImage.remotePath("u1", resources.PROFILE_DIR,
                        resources.PROFILE_PHOTO_NAME));
        assertEquals("RessourceUser/u1/ressources_Group_g1/background/background.jpg",
                com.project_t48.t8.fragment.fragmentUploadImage.remotePath("u1",
                        resources.groupBackgroundDir("g1"), resources.GROUP_BACKGROUND_NAME));
    }

    private static modelMediaSend announcedOne() {
        return fonctionAttachMedia.announcedMedias("u1", "g1", "m1", one()).get(0);
    }
}
