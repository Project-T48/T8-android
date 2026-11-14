package com.project_t48.t8.event;

import com.google.zxing.common.BitMatrix;
import com.projectt48.T6.model.modelEventPresence;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/** The presence QR drawn by the author and read by the participant's camera (HiF APRES-TESTS.md §1). */
public class PresenceQrTest {

    private static final String SECRET = "00112233445566778899aabbccddeeff00112233445566778899aabbccddeeff";

    /** The luminance of a QR as a camera's Y plane would give it, with a wider row than the image. */
    private static byte[] frame(BitMatrix matrix, int rowStride) {
        final byte[] luminance = new byte[rowStride * matrix.getHeight()];
        for (int y = 0; y < matrix.getHeight(); y++) {
            for (int x = 0; x < matrix.getWidth(); x++) {
                luminance[y * rowStride + x] = (byte) (matrix.get(x, y) ? 0 : 255);
            }
        }
        return luminance;
    }

    @Test
    public void theQrOfTheAuthorIsReadBackByTheCamera() throws Exception {
        final String payload = modelEventPresence.payload("event-42", SECRET, 1_763_000_000_000L);
        final BitMatrix matrix = PresenceQr.matrix(payload, 300);
        final int stride = matrix.getWidth() + 16;
        assertEquals(payload, PresenceQr.decode(frame(matrix, stride), stride, matrix.getWidth(), matrix.getHeight()));
    }

    @Test
    public void aQrOfSomethingElseIsIgnored() throws Exception {
        final BitMatrix matrix = PresenceQr.matrix("https://example.org/", 300);
        assertNull(PresenceQr.decode(frame(matrix, matrix.getWidth()), matrix.getWidth(), matrix.getWidth(),
                matrix.getHeight()));
    }

    @Test
    public void aFrameWithoutQrOrTooShortGivesNothing() {
        assertNull(PresenceQr.decode(new byte[100 * 100], 100, 100, 100));
        assertNull(PresenceQr.decode(new byte[10], 100, 100, 100));
        assertNull(PresenceQr.decode(new byte[100], 5, 10, 10));
        assertNull(PresenceQr.decode(new byte[0], 0, 0, 0));
    }
}
