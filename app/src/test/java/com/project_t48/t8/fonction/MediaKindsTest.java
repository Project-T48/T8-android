package com.project_t48.t8.fonction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.project_t48.t8.fonction.MediaKinds.Kind;
import com.project_t48.t8.model.modelMediaContentRead;
import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.modelMedia;
import com.projectt48.T6.model.modelMediaSend;
import com.projectt48.T6.model.modelMessageGroup;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * What a file is, from its extension. The kinds HiF's resource server stores since the owner added HEIC,
 * MOV, FLAC, OPUS and AMR must be classified like their siblings.
 */
public class MediaKindsTest {

    private static final String BASE = "RessourceUser/u1/ressources_Group_g1/media_message_m1/";

    @Test
    public void heicAndHeifAreImagesLikeJpeg() {
        assertEquals(Kind.IMAGE, MediaKinds.kindOf("heic"));
        assertEquals(Kind.IMAGE, MediaKinds.kindOf("heif"));
        assertEquals(Kind.IMAGE, MediaKinds.kindOf("jpg"));
    }

    @Test
    public void movIsAVideoLikeMp4() {
        assertEquals(Kind.VIDEO, MediaKinds.kindOf("mov"));
        assertEquals(Kind.VIDEO, MediaKinds.kindOf("mp4"));
    }

    @Test
    public void flacOpusAndAmrAreSoundsLikeMp3() {
        assertEquals(Kind.AUDIO, MediaKinds.kindOf("flac"));
        assertEquals(Kind.AUDIO, MediaKinds.kindOf("opus"));
        assertEquals(Kind.AUDIO, MediaKinds.kindOf("amr"));
        for (String sibling : new String[]{"mp3", "aac", "m4a", "ogg", "wav"}) {
            assertEquals(sibling, Kind.AUDIO, MediaKinds.kindOf(sibling));
        }
    }

    @Test
    public void theExtensionIsReadWhateverItsWriting() {
        assertEquals(Kind.IMAGE, MediaKinds.kindOf("HEIC"));
        assertEquals(Kind.IMAGE, MediaKinds.kindOf(".heic"));
        assertEquals(Kind.IMAGE, MediaKinds.kindOf("IMG_0001.HEIC"));
        assertEquals(Kind.VIDEO, MediaKinds.kindOf("clip.Mov"));
        assertEquals(Kind.AUDIO, MediaKinds.kindOf(" voice.AMR "));
    }

    @Test
    public void whatIsNotKnownIsUnknown() {
        assertEquals(Kind.UNKNOWN, MediaKinds.kindOf(null));
        assertEquals(Kind.UNKNOWN, MediaKinds.kindOf(""));
        assertEquals(Kind.UNKNOWN, MediaKinds.kindOf("."));
        assertEquals(Kind.UNKNOWN, MediaKinds.kindOf("report.pdf"));
        assertEquals(Kind.UNKNOWN, MediaKinds.kindOf("page.html"));
        assertEquals(Kind.UNKNOWN, MediaKinds.kindOf("archive.jpg.exe"));
    }

    @Test
    public void aFamilyNeverOverlapsAnother() {
        for (String extension : MediaKinds.IMAGES) {
            assertTrue(extension, !MediaKinds.VIDEOS.contains(extension) && !MediaKinds.AUDIOS.contains(extension));
        }
        for (String extension : MediaKinds.VIDEOS) assertTrue(extension, !MediaKinds.AUDIOS.contains(extension));
    }

    @Test
    public void everyExtensionHasAMediaType() {
        for (Set<String> family : List.of(MediaKinds.IMAGES, MediaKinds.VIDEOS, MediaKinds.AUDIOS)) {
            for (String extension : family) {
                final String mime = MediaKinds.mimeOf(extension);
                assertTrue(extension + " has no media type", mime != null && mime.contains("/"));
            }
        }
    }

    @Test
    public void theMediaTypeFollowsTheFamily() {
        for (String extension : MediaKinds.IMAGES) assertTrue(extension, MediaKinds.mimeOf(extension).startsWith("image/"));
        for (String extension : MediaKinds.VIDEOS) assertTrue(extension, MediaKinds.mimeOf(extension).startsWith("video/"));
        for (String extension : MediaKinds.AUDIOS) assertTrue(extension, MediaKinds.mimeOf(extension).startsWith("audio/"));
    }

    @Test
    public void theNewKindsHaveTheTypesHiFAnswersWith() {
        assertEquals("image/heic", MediaKinds.mimeOf("heic"));
        assertEquals("video/quicktime", MediaKinds.mimeOf("MOV"));
        assertEquals("audio/flac", MediaKinds.mimeOf("flac"));
        assertEquals("audio/amr", MediaKinds.mimeOf(".amr"));
        // Ogg Opus is an Ogg file (RFC 7845)
        assertEquals("audio/ogg", MediaKinds.mimeOf("opus"));
    }

    @Test
    public void anUnknownExtensionHasNoMediaTypeOfItsOwn() {
        assertNull(MediaKinds.mimeOf("pdf"));
        assertNull(MediaKinds.mimeOf(null));
        assertNull(MediaKinds.mimeOf(""));
    }

    // ---------------------------------------------------------------------------------------------
    // what the chat row does with them
    // ---------------------------------------------------------------------------------------------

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

    private static modelMedia media(String name, String extension, enumRefMedia declared) {
        final modelMedia media = new modelMedia();
        media.setName(name);
        media.setPath(BASE + name);
        media.setExtension(extension);
        media.setMediaType(declared);
        return media;
    }

    @Test
    public void aHeicPhotoDeclaredAnyKindIsShownAsAnImage() {
        // HiF declares every extension it does not list as an image; the extension decides here anyway
        final List<modelMediaContentRead> reads = modelMediaContentRead.of(message(
                media("photo.heic", "heic", enumRefMedia.simpleImage),
                media("photo2.HEIC", ".HEIC", enumRefMedia.simpleVideo),
                media("photo3.heif", "heif", enumRefMedia.simpleSound)));

        assertEquals(3, reads.size());
        for (modelMediaContentRead read : reads) assertEquals(modelMediaContentRead.TYPE_IMAGE, read.getType());
    }

    @Test
    public void aMovDeclaredAsAnImageIsShownAsAVideo() {
        // this is what the server's history answers for a .mov (its list of video extensions is short)
        final List<modelMediaContentRead> reads = modelMediaContentRead.of(message(
                media("clip.mov", "mov", enumRefMedia.simpleImage),
                media("clip2.MOV", ".MOV", enumRefMedia.simpleImage)));

        assertEquals(2, reads.size());
        assertEquals(modelMediaContentRead.TYPE_VIDEO, reads.get(0).getType());
        assertEquals(modelMediaContentRead.TYPE_VIDEO, reads.get(1).getType());
    }

    @Test
    public void aSoundGetsASoundTileWhateverKindTheMessageDeclares() {
        // declared as an image (the server's default for an extension it does not list), as a video, as a sound
        final List<modelMediaContentRead> reads = modelMediaContentRead.of(message(
                media("a.flac", "flac", enumRefMedia.simpleImage),
                media("b.opus", ".opus", enumRefMedia.simpleVideo),
                media("c.amr", "amr", enumRefMedia.simpleSound),
                media("d.mp3", "mp3", enumRefMedia.simpleImage),
                media("e.png", "png", enumRefMedia.simpleImage)));

        assertEquals(5, reads.size());
        for (int i = 0; i < 4; i++) assertEquals(modelMediaContentRead.TYPE_SOUND, reads.get(i).getType());
        assertEquals(BASE + "e.png", reads.get(4).getUrl());
        assertEquals(modelMediaContentRead.TYPE_IMAGE, reads.get(4).getType());
    }

    @Test
    public void theKindIsReadFromTheNameWhenTheMessageCarriesNoExtension() {
        final List<modelMediaContentRead> reads = modelMediaContentRead.of(message(
                media("photo.heic", null, enumRefMedia.simpleImage),
                media("clip.mov", "", enumRefMedia.simpleImage),
                media("voice.opus", "", enumRefMedia.simpleImage)));

        assertEquals(3, reads.size());
        assertEquals(modelMediaContentRead.TYPE_IMAGE, reads.get(0).getType());
        assertEquals(modelMediaContentRead.TYPE_VIDEO, reads.get(1).getType());
        assertEquals(modelMediaContentRead.TYPE_SOUND, reads.get(2).getType());
    }
}
