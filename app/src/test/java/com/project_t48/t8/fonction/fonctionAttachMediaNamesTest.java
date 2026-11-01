package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.model.modelMediaContentRead;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.modelMedia;
import com.projectt48.T6.model.modelMediaSend;
import com.projectt48.T6.model.modelMessageGroup;
import com.projectt48.T7.api.resources;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Two files of the same name in one message must not land on the same remote path (the server replaces
 * a file by the next one stored under its path): the names are made distinct before anything derives a
 * path from them.
 */
public class fonctionAttachMediaNamesTest {

    private static final String DIR = "RessourceUser/u1/ressources_Group_g1/media_message_m1/";

    private static List<String> unique(String... names) {
        return fonctionAttachMedia.uniqueNames(Arrays.asList(names));
    }

    private static modelMediaSend send(String name, String path, String idSend) {
        final modelMedia media = new modelMedia();
        media.setName(name);
        media.setPath(path);
        media.setExtension(".jpg");
        media.setMediaType(enumRefMedia.simpleImage);
        media.setSize(2L);

        final modelMediaSend send = new modelMediaSend();
        send.setMediaSelectedBrut(media);
        send.setIdSend(idSend);
        send.setPosition(1);
        send.setPourcent(7);
        send.setDate(99L);
        return send;
    }

    private static boolean allValidAndDistinct(List<String> names) {
        final Set<String> seen = new HashSet<>();
        for (String name : names) {
            if (!resources.isValidSegment(name)) return false;
            if (!seen.add(name.toLowerCase(Locale.ROOT))) return false;
        }
        return true;
    }

    // ---------------------------------------------------------------------------------------------
    // the rule
    // ---------------------------------------------------------------------------------------------

    @Test
    public void namesThatDifferAreLeftAlone() {
        assertEquals(Arrays.asList("a.jpg", "b.jpg", "c.mp4"), unique("a.jpg", "b.jpg", "c.mp4"));
    }

    @Test
    public void aSingleNameAndAnEmptyListAreLeftAlone() {
        assertEquals(Arrays.asList("image.jpg"), unique("image.jpg"));
        assertTrue(unique().isEmpty());
    }

    @Test
    public void theSecondFileOfTheSameNameIsNumberedAndTheFirstKeepsItsName() {
        assertEquals(Arrays.asList("image.jpg", "image_2.jpg"), unique("image.jpg", "image.jpg"));
    }

    @Test
    public void threeFilesOfTheSameNameGetTwoThreeAndTheFirstKeepsIt() {
        assertEquals(Arrays.asList("image.jpg", "image_2.jpg", "image_3.jpg"),
                unique("image.jpg", "image.jpg", "image.jpg"));
    }

    @Test
    public void repeatsOfSeveralNamesAreNumberedIndependently() {
        assertEquals(Arrays.asList("a.jpg", "b.jpg", "a_2.jpg", "b_2.jpg", "a_3.jpg"),
                unique("a.jpg", "b.jpg", "a.jpg", "b.jpg", "a.jpg"));
    }

    @Test
    public void namesThatDifferOnlyByCaseAreTheSameFile() {
        // a case-insensitive disk would store both under one path
        assertEquals(Arrays.asList("Photo.JPG", "photo_2.jpg"), unique("Photo.JPG", "photo.jpg"));
        assertEquals(Arrays.asList("A.jpg", "a_2.jpg", "A_3.jpg"), unique("A.jpg", "a.jpg", "A.jpg"));
    }

    @Test
    public void namesThatTheServerRuleMakesIdenticalAreTheSameFile() {
        // "IMG 0001.jpg" is sent as "IMG_0001.jpg": a space and an underscore end up on the same path
        final List<String> names = unique("IMG 0001.jpg", "IMG_0001.jpg");

        assertEquals("IMG 0001.jpg", names.get(0));
        assertEquals("IMG_0001_2.jpg", names.get(1));
        assertEquals(2, new HashSet<>(Arrays.asList(
                resources.sanitizeFileName(names.get(0)), resources.sanitizeFileName(names.get(1)))).size());
    }

    @Test
    public void aRepeatNeverTakesTheNumberAnotherFileOfTheMessageAlreadyCarries() {
        // the third file is not a repeat: it keeps its name, the repeat moves on to the next number
        assertEquals(Arrays.asList("a.jpg", "a_3.jpg", "a_2.jpg"), unique("a.jpg", "a.jpg", "a_2.jpg"));
        assertEquals(Arrays.asList("a_2.jpg", "a.jpg", "a_3.jpg"), unique("a_2.jpg", "a.jpg", "a.jpg"));
    }

    @Test
    public void theExtensionIsKeptAndTheNumberGoesBeforeIt() {
        assertEquals("archive.tar_2.gz", unique("archive.tar.gz", "archive.tar.gz").get(1));
        assertEquals("video_2.MOV", unique("video.MOV", "video.MOV").get(1));
        // no extension: the number ends the name
        assertEquals(Arrays.asList("notes", "notes_2"), unique("notes", "notes"));
    }

    @Test
    public void aNameOfTheMaximumLengthStaysAValidSegmentWithItsExtension() {
        final String base = "x".repeat(60);
        final String name = base + ".jpg"; // 64 characters
        assertEquals(64, name.length());

        final List<String> names = unique(name, name, name);

        assertEquals(name, names.get(0));
        // the end of the base is cut, never the extension; every name is at most 64 characters
        assertEquals("x".repeat(58) + "_2.jpg", names.get(1));
        assertEquals("x".repeat(58) + "_3.jpg", names.get(2));
        assertTrue(allValidAndDistinct(names));
    }

    @Test
    public void aLongNameIsFirstMadeValidThenNumbered() {
        // 100 characters: the server rule cuts the base to 60 and keeps ".png"
        final String name = "y".repeat(96) + ".png";

        final List<String> names = unique(name, name);

        assertEquals("y".repeat(60) + ".png", resources.sanitizeFileName(name));
        assertEquals("y".repeat(58) + "_2.png", names.get(1));
        assertTrue(resources.isValidSegment(names.get(1)));
        // the first file is returned as it was received: the upload sanitises it the same way
        assertEquals(name, names.get(0));
    }

    @Test
    public void manyRepeatsOfALongNameStayValidAndDistinct() {
        final String name = "z".repeat(60) + ".jpg";
        final String[] repeated = new String[120];
        Arrays.fill(repeated, name);

        final List<String> names = unique(repeated);

        assertTrue(allValidAndDistinct(names));
        for (String each : names) assertTrue(each.endsWith(".jpg") && each.length() <= resources.MAX_SEGMENT_LENGTH);
        assertEquals("z".repeat(56) + "_120.jpg", names.get(119));
    }

    @Test
    public void aTailThatIsTooLongToBeAnExtensionIsPartOfTheName() {
        // the server rule treats a tail of more than 16 characters as part of the name
        final String name = "file." + "e".repeat(20);

        final List<String> names = unique(name, name);

        assertEquals(name + "_2", names.get(1));
        assertTrue(allValidAndDistinct(names));
    }

    @Test
    public void aLongTailAtTheLimitStillKeepsTheValidSegmentRule() {
        final String name = "a".repeat(40) + "." + "b".repeat(16);

        final List<String> names = unique(name, name, name);

        assertTrue(allValidAndDistinct(names));
        assertEquals("a".repeat(40) + "_2." + "b".repeat(16), names.get(1));
    }

    @Test
    public void aNameNothingCanBeStoredUnderIsLeftAloneAndIgnored() {
        final List<String> names = unique("", null, "...", "ok.jpg", "ok.jpg");

        assertEquals("", names.get(0));
        assertNull(names.get(1));
        assertEquals("...", names.get(2));
        assertEquals("ok.jpg", names.get(3));
        assertEquals("ok_2.jpg", names.get(4));
    }

    @Test
    public void aWindowsDeviceNameIsNumberedIntoAValidName() {
        final List<String> names = unique("con.jpg", "con.jpg");

        // the server rule puts an underscore in front of a device name
        assertEquals("con.jpg", names.get(0));
        assertEquals("_con_2.jpg", names.get(1));
        assertTrue(resources.isValidSegment(names.get(1)));
    }

    // ---------------------------------------------------------------------------------------------
    // the copies of a message
    // ---------------------------------------------------------------------------------------------

    @Test
    public void theMediaOfAMessageAreCopiedWithOnlyTheRepeatedNameChanged() {
        final modelMediaSend first = send("image.jpg", "/storage/0/DCIM/A/image.jpg", "s1");
        final modelMediaSend second = send("image.jpg", "/storage/0/DCIM/B/image.jpg", "s2");
        final List<modelMediaSend> source = new ArrayList<>(Arrays.asList(first, second));

        final ArrayList<modelMediaSend> named = fonctionAttachMedia.withUniqueNames(source);

        assertEquals(2, named.size());
        assertEquals("image.jpg", named.get(0).getMediaSelectedBrut().getName());
        assertEquals("image_2.jpg", named.get(1).getMediaSelectedBrut().getName());
        // the local files, the kinds, the identifiers and the order are the ones of the originals
        assertEquals("/storage/0/DCIM/A/image.jpg", named.get(0).getMediaSelectedBrut().getPath());
        assertEquals("/storage/0/DCIM/B/image.jpg", named.get(1).getMediaSelectedBrut().getPath());
        assertEquals("s2", named.get(1).getIdSend());
        assertEquals(1, named.get(1).getPosition());
        assertEquals(7, named.get(1).getPourcent());
        assertEquals(99L, named.get(1).getDate());
        assertEquals(".jpg", named.get(1).getMediaSelectedBrut().getExtension());
        assertEquals(enumRefMedia.simpleImage, named.get(1).getMediaSelectedBrut().getMediaType());
        assertEquals(Long.valueOf(2L), named.get(1).getMediaSelectedBrut().getSize());
    }

    @Test
    public void theObjectsOfTheComposeScreenAreNotModified() {
        final modelMediaSend first = send("image.jpg", "/a/image.jpg", "s1");
        final modelMediaSend second = send("image.jpg", "/b/image.jpg", "s2");

        final ArrayList<modelMediaSend> named = fonctionAttachMedia.withUniqueNames(Arrays.asList(first, second));

        assertEquals("image.jpg", second.getMediaSelectedBrut().getName());
        assertNotSame(second, named.get(1));
        assertNotSame(second.getMediaSelectedBrut(), named.get(1).getMediaSelectedBrut());
    }

    @Test
    public void anEntryWithoutAMediaIsKeptAsItIs() {
        final modelMediaSend empty = new modelMediaSend();

        final ArrayList<modelMediaSend> named = fonctionAttachMedia.withUniqueNames(
                Arrays.asList(send("a.jpg", "/a", "s1"), empty, null, send("a.jpg", "/b", "s2")));

        assertEquals(4, named.size());
        assertSame(empty, named.get(1));
        assertNull(named.get(2));
        assertEquals("a_2.jpg", named.get(3).getMediaSelectedBrut().getName());
    }

    @Test
    public void nothingToNameGivesAnEmptyList() {
        assertTrue(fonctionAttachMedia.withUniqueNames(null).isEmpty());
        assertTrue(fonctionAttachMedia.withUniqueNames(new ArrayList<>()).isEmpty());
    }

    // ---------------------------------------------------------------------------------------------
    // announce, upload and reader agree
    // ---------------------------------------------------------------------------------------------

    @Test
    public void everyFileOfTheMessageIsAnnouncedUnderItsOwnPath() {
        final List<modelMediaSend> named = fonctionAttachMedia.withUniqueNames(Arrays.asList(
                send("image.jpg", "/a/image.jpg", "s1"),
                send("image.jpg", "/b/image.jpg", "s2"),
                send("IMAGE.JPG", "/c/IMAGE.JPG", "s3")));

        final List<modelMediaSend> announced = fonctionAttachMedia.announcedMedias("u1", "g1", "m1", named);

        assertEquals(3, announced.size());
        assertEquals(DIR + "image.jpg", announced.get(0).getMediaSelectedBrut().getPath());
        assertEquals(DIR + "image_2.jpg", announced.get(1).getMediaSelectedBrut().getPath());
        assertEquals(DIR + "IMAGE_3.JPG", announced.get(2).getMediaSelectedBrut().getPath());
    }

    @Test
    public void theUploadNamesAndTheAnnouncedPathsAgree() {
        // the upload sends resources.sanitizeFileName(name) into the folder: the path it ends up under is
        // the one announced, for every file of the message
        final List<modelMediaSend> named = fonctionAttachMedia.withUniqueNames(Arrays.asList(
                send("IMG 0001.jpg", "/a", "s1"), send("IMG_0001.jpg", "/b", "s2"), send("img_0001.JPG", "/c", "s3")));
        final String dir = fonctionAttachMedia.subDir("g1", "m1");

        final List<modelMediaSend> announced = fonctionAttachMedia.announcedMedias("u1", "g1", "m1", named);

        final Set<String> paths = new HashSet<>();
        for (int i = 0; i < named.size(); i++) {
            final String sent = fonctionAttachMedia.remotePath("u1", dir, named.get(i).getMediaSelectedBrut().getName());
            assertEquals(sent, announced.get(i).getMediaSelectedBrut().getPath());
            paths.add(sent.toLowerCase(Locale.ROOT));
        }
        assertEquals(3, paths.size());
    }

    @Test
    public void theReaderOfTheOtherMembersFindsEachFileAtItsOwnAddress() {
        final List<modelMediaSend> named = fonctionAttachMedia.withUniqueNames(Arrays.asList(
                send("image.jpg", "/a/image.jpg", "s1"), send("image.jpg", "/b/image.jpg", "s2")));
        final modelMessageGroup message = new modelMessageGroup();
        message.setIdUser("u1");
        message.setIdGroup("g1");
        message.setIdMessage("m1");

        // announced live (remote path) and as the history would give it back (local path only, the
        // reader recomputes the address from the name): same two distinct addresses
        message.setMediaSends(new ArrayList<>(fonctionAttachMedia.announcedMedias("u1", "g1", "m1", named)));
        final List<modelMediaContentRead> live = modelMediaContentRead.of(message);
        message.setMediaSends(new ArrayList<>(named));
        final List<modelMediaContentRead> recomputed = modelMediaContentRead.of(message);

        assertEquals(2, live.size());
        assertEquals(DIR + "image.jpg", live.get(0).getUrl());
        assertEquals(DIR + "image_2.jpg", live.get(1).getUrl());
        assertEquals(live.get(0).getUrl(), recomputed.get(0).getUrl());
        assertEquals(live.get(1).getUrl(), recomputed.get(1).getUrl());
    }

    @Test
    public void aMessageWithDistinctNamesIsAnnouncedExactlyAsBefore() {
        final List<modelMediaSend> source = Arrays.asList(
                send("a.jpg", "/a", "s1"), send("b.jpg", "/b", "s2"));

        final List<modelMediaSend> named = fonctionAttachMedia.withUniqueNames(source);

        assertEquals("a.jpg", named.get(0).getMediaSelectedBrut().getName());
        assertEquals("b.jpg", named.get(1).getMediaSelectedBrut().getName());
        assertEquals(fonctionAttachMedia.announcedMedias("u1", "g1", "m1", source).get(1).getMediaSelectedBrut().getPath(),
                fonctionAttachMedia.announcedMedias("u1", "g1", "m1", named).get(1).getMediaSelectedBrut().getPath());
    }
}
