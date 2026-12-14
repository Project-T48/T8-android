package com.project_t48.t8.chat;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.projectt48.T6.enums.enumRefMedia;
import com.projectt48.T6.model.format.enumMessageFormat;
import com.projectt48.T6.model.format.modelMessageFormat;
import com.projectt48.T6.model.format.modelVoiceWave;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The pure rules of the media batch (HiF FORMATS.md step 3). */
public class MediaFormatsTest {

    private static final enumRefMedia IMAGE = enumRefMedia.simpleImage;
    private static final enumRefMedia VIDEO = enumRefMedia.simpleVideo;
    private static final enumRefMedia SOUND = enumRefMedia.simpleSound;

    @Test
    public void aWaveHasSixtyFourPeaksFromZeroToAHundredWhateverTheSamples() {
        final List<Integer> none = MediaFormats.peaks(List.of(), VoiceRecorder.LOUDEST);
        assertEquals(modelVoiceWave.PEAKS, none.size());
        assertTrue(none.stream().allMatch(peak -> peak == 0));

        final List<Integer> few = MediaFormats.peaks(List.of(0, 32_767, 8_000), VoiceRecorder.LOUDEST);
        assertEquals(modelVoiceWave.PEAKS, few.size());
        assertTrue(few.stream().allMatch(peak -> peak >= 0 && peak <= 100));
        assertTrue(few.contains(100));

        final List<Integer> many = new ArrayList<>(Collections.nCopies(1_000, 3_000));
        many.set(999, 40_000);
        final List<Integer> peaks = MediaFormats.peaks(many, VoiceRecorder.LOUDEST);
        assertEquals(modelVoiceWave.PEAKS, peaks.size());
        // a sample louder than the scale stays at 100; a quiet voice still shows (square root)
        assertEquals(100, (int) peaks.get(63));
        assertTrue(peaks.get(0) > 20);
    }

    @Test
    public void aLoopLastsThreeToSixSecondsGivenAFewFrames() {
        assertFalse(MediaFormats.loopFits(0));
        assertFalse(MediaFormats.loopFits(2_500));
        assertTrue(MediaFormats.loopFits(2_800));
        assertTrue(MediaFormats.loopFits(6_200));
        assertFalse(MediaFormats.loopFits(7_000));
    }

    @Test
    public void aVoiceNoteKeepsUnderTheCircleAndUnderWhatTheMasterSets() {
        assertEquals(0, MediaFormats.voiceLimitMs(0, 300));
        // the circle is shorter: 2 min
        assertEquals(120_000, MediaFormats.voiceLimitMs(2, 300));
        // the master is shorter: its 5 min
        assertEquals(300_000, MediaFormats.voiceLimitMs(48, 300));
        // a master that allows an hour lets the circle's 48 min through
        assertEquals(48 * 60_000L, MediaFormats.voiceLimitMs(48, 3600));
    }

    @Test
    public void theSlideshowSharesItsSoundBetweenItsPhotos() {
        // 30 s for 3 photos: 8 s each at most, then round again
        assertEquals(0, MediaFormats.slideAt(0, 30_000, 3));
        assertEquals(1, MediaFormats.slideAt(8_000, 30_000, 3));
        assertEquals(2, MediaFormats.slideAt(16_000, 30_000, 3));
        assertEquals(0, MediaFormats.slideAt(24_000, 30_000, 3));
        // 6 s for 2 photos: 3 s each
        assertEquals(1, MediaFormats.slideAt(3_000, 6_000, 2));
        // a short sound and many photos: never under 1.5 s each
        assertEquals(1, MediaFormats.slideAt(1_500, 2_000, 10));
        assertEquals(0, MediaFormats.slideAt(5_000, 0, 1));
    }

    @Test
    public void aDurationReadsAsMinutesAndSeconds() {
        assertEquals("0:00", MediaFormats.clock(0));
        assertEquals("0:42", MediaFormats.clock(42_000));
        assertEquals("4:05", MediaFormats.clock(245_000));
    }

    @Test
    public void eachFormSaysWhatIsMissingAmongTheAttachments() {
        assertNull(MediaFormats.need(enumMessageFormat.beforeAfter, List.of(IMAGE, IMAGE), 10));
        assertEquals(MediaFormats.Need.TWO_PHOTOS, MediaFormats.need(enumMessageFormat.beforeAfter, List.of(IMAGE), 10));
        assertEquals(MediaFormats.Need.TWO_PHOTOS, MediaFormats.need(enumMessageFormat.beforeAfter, List.of(IMAGE, VIDEO), 10));
        assertNull(MediaFormats.need(enumMessageFormat.annotated, List.of(IMAGE), 10));
        assertEquals(MediaFormats.Need.ONE_PHOTO, MediaFormats.need(enumMessageFormat.annotated, List.of(IMAGE, IMAGE), 10));
        assertNull(MediaFormats.need(enumMessageFormat.shortLoop, List.of(VIDEO), 10));
        assertEquals(MediaFormats.Need.ONE_VIDEO, MediaFormats.need(enumMessageFormat.shortLoop, List.of(), 10));
        assertNull(MediaFormats.need(enumMessageFormat.soundSlideshow, List.of(IMAGE, IMAGE, IMAGE), 10));
        assertEquals(MediaFormats.Need.PHOTOS, MediaFormats.need(enumMessageFormat.soundSlideshow, List.of(IMAGE, SOUND), 10));
        assertEquals(MediaFormats.Need.PHOTOS, MediaFormats.need(enumMessageFormat.soundSlideshow,
                Collections.nCopies(10, IMAGE), 10));
        // the circle allows 10 media: 9 photos and the sound
        assertNull(MediaFormats.need(enumMessageFormat.soundSlideshow, Collections.nCopies(9, IMAGE), 10));
        assertEquals(MediaFormats.Need.PHOTOS, MediaFormats.need(enumMessageFormat.soundSlideshow, List.of(IMAGE), 1));
    }

    @Test
    public void aFormTheMediaNoLongerFitIsDroppedToClassic() {
        assertEquals(enumMessageFormat.beforeAfter, MediaFormats.keptFor(enumMessageFormat.beforeAfter, List.of(IMAGE, IMAGE)));
        assertEquals(enumMessageFormat.classic, MediaFormats.keptFor(enumMessageFormat.beforeAfter, List.of(IMAGE)));
        assertEquals(enumMessageFormat.soundSlideshow,
                MediaFormats.keptFor(enumMessageFormat.soundSlideshow, List.of(IMAGE, IMAGE, SOUND)));
        assertEquals(enumMessageFormat.classic,
                MediaFormats.keptFor(enumMessageFormat.soundSlideshow, List.of(IMAGE, SOUND, IMAGE)));
        assertEquals(enumMessageFormat.classic, MediaFormats.keptFor(null, List.of(IMAGE)));
    }

    @Test
    public void theDraftKeepsItsFormOnlyWhileTheMediaFitIt() {
        final FormatDraft draft = new FormatDraft();
        draft.setKind(enumMessageFormat.beforeAfter);
        final modelMessageFormat pair = draft.forMedia(List.of(IMAGE, IMAGE));
        assertEquals(enumMessageFormat.beforeAfter, pair.format());
        assertFalse(draft.dropsKind(List.of(IMAGE, IMAGE)));
        assertTrue(draft.dropsKind(List.of(IMAGE)));
        // dropped, and nothing else chosen: a plain classic message
        assertNull(draft.forMedia(List.of(IMAGE)));
        draft.setViewOnce(true);
        assertEquals(enumMessageFormat.classic, draft.forMedia(List.of(IMAGE)).format());
        draft.mediaSent();
        assertNull(draft.kind());
        assertNull(draft.forMedia(List.of(IMAGE, IMAGE)));
    }

    @Test
    public void theLoopAndTheSlidesFollowTheMastersSetting() {
        // the master HiF sets them (beta-133): 3 to 6 s for a loop, 4 to 8 s for a slide
        assertTrue(MediaFormats.loopFits(4_000, 4));
        assertFalse(MediaFormats.loopFits(5_000, 4));
        assertTrue(MediaFormats.loopFits(6_000, 0));
        // 30 s shared by 3 photos is 10 s each: 8 s at most by default, 4 s when the master says 4
        assertEquals(1, MediaFormats.slideAt(8_000, 30_000, 3, 0));
        assertEquals(1, MediaFormats.slideAt(4_000, 30_000, 3, 4));
        assertEquals(2, MediaFormats.slideAt(8_000, 30_000, 3, 4));
    }
}
