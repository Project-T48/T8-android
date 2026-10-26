package com.project_t48.t8.chat;

import static com.project_t48.t8.chat.CameraMediaRules.Verdict.ACCEPTED;
import static com.project_t48.t8.chat.CameraMediaRules.Verdict.NOT_ALLOWED;
import static com.project_t48.t8.chat.CameraMediaRules.Verdict.TOO_LARGE;
import static org.junit.Assert.assertEquals;

import com.projectt48.T6.enums.enumRefMedia;

import org.junit.Test;

/**
 * La décision sur un média pris par la caméra, d'après la règle du cercle : autorisé ou non, dans la
 * limite ou non, et ce que la réduction des images change.
 */
public class CameraMediaRulesTest {

    private static final enumRefMedia IMAGE = enumRefMedia.simpleImage;
    private static final enumRefMedia VIDEO = enumRefMedia.simpleVideo;

    private static CameraMediaRules.Verdict image(long mb, boolean allowed, long limitMb, boolean compress) {
        return CameraMediaRules.check(IMAGE, mb, allowed, true, limitMb, 5, compress);
    }

    private static CameraMediaRules.Verdict video(long minutes, boolean allowed, long limitMin) {
        return CameraMediaRules.check(VIDEO, minutes, true, allowed, 2, limitMin, true);
    }

    @Test
    public void uneImageDansLaLimiteEstAcceptee() {
        assertEquals(ACCEPTED, image(1, true, 2, false));
    }

    @Test
    public void uneImagePileALaLimiteEstAcceptee() {
        assertEquals(ACCEPTED, image(2, true, 2, false));
    }

    @Test
    public void uneImageTropGrosseEstRefuseeSansReduction() {
        assertEquals(TOO_LARGE, image(3, true, 2, false));
    }

    @Test
    public void uneImageTropGrosseEstAccepteeSiElleEstReduite() {
        assertEquals(ACCEPTED, image(30, true, 2, true));
    }

    @Test
    public void uneImageNonAutoriseeLeResteMemeReduite() {
        assertEquals(NOT_ALLOWED, image(1, false, 2, true));
    }

    @Test
    public void uneVideoDansLaLimiteEstAcceptee() {
        assertEquals(ACCEPTED, video(5, true, 5));
    }

    @Test
    public void uneVideoTropLongueEstRefusee() {
        assertEquals(TOO_LARGE, video(6, true, 5));
    }

    @Test
    public void laReductionNeSauvePasUneVideo() {
        // la réduction ne concerne que les images
        assertEquals(TOO_LARGE, CameraMediaRules.check(VIDEO, 60, true, true, 2, 5, true));
    }

    @Test
    public void uneVideoNonAutoriseeEstRefusee() {
        assertEquals(NOT_ALLOWED, video(1, false, 5));
    }

    @Test
    public void lesImagesAutoriseesNeFontPasPasserLesVideos() {
        assertEquals(NOT_ALLOWED, CameraMediaRules.check(VIDEO, 1, true, false, 2, 5, false));
    }

    @Test
    public void unAutreGenreDeMediaOuUnGenreAbsentNEstPasAutorise() {
        assertEquals(NOT_ALLOWED, CameraMediaRules.check(enumRefMedia.simpleSound, 1, true, true, 2, 5, true));
        assertEquals(NOT_ALLOWED, CameraMediaRules.check(null, 1, true, true, 2, 5, true));
    }

    @Test
    public void l_extensionIncluLePoint() {
        assertEquals(".jpg", CameraMediaRules.extensionOf("/data/user/0/app/files/IMG_001.jpg"));
    }

    @Test
    public void unFichierSansExtensionN_enADeclarePas() {
        assertEquals("", CameraMediaRules.extensionOf("/data/user/0/app/files/capture"));
    }

    @Test
    public void unPointDansUnDossierN_estPasUneExtension() {
        assertEquals("", CameraMediaRules.extensionOf("/data/app.v2/files/capture"));
        assertEquals(".mp4", CameraMediaRules.extensionOf("/data/app.v2/files/clip.mp4"));
    }
}
