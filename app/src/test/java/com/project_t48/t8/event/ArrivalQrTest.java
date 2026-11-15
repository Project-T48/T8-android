package com.project_t48.t8.event;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.RGBLuminanceSource;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import com.projectt48.T6.enums.enumEventPrivate;
import com.projectt48.T6.model.modelEventArrival;

import org.junit.Test;

import java.util.EnumMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;

/** The QR of the private content handed on the spot (HiF CARTE.md §4.4). */
public class ArrivalQrTest {

    private static String readBack(BitMatrix matrix) throws Exception {
        final int[] pixels = new int[matrix.getWidth() * matrix.getHeight()];
        for (int y = 0; y < matrix.getHeight(); y++) {
            for (int x = 0; x < matrix.getWidth(); x++) {
                pixels[y * matrix.getWidth() + x] = matrix.get(x, y) ? 0xFF000000 : 0xFFFFFFFF;
            }
        }
        final LuminanceSource source = new RGBLuminanceSource(matrix.getWidth(), matrix.getHeight(), pixels);
        final Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
        hints.put(DecodeHintType.CHARACTER_SET, "UTF-8");
        return new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(source)), hints).getText();
    }

    @Test
    public void theQrCarriesTheContentItself() throws Exception {
        final String text = ArrivalQr.text(new modelEventArrival("e1", enumEventPrivate.text, "Code de la porte : 4521 — à gauche"));
        assertEquals("Code de la porte : 4521 — à gauche", readBack(ArrivalQr.matrix(text, 300)));
        assertEquals("https://example.org/a", ArrivalQr.text(new modelEventArrival("e1", enumEventPrivate.url, "https://example.org/a")));
        assertEquals("t8-survey:s1", ArrivalQr.text(new modelEventArrival("e1", enumEventPrivate.survey, "s1")));
    }

    @Test
    public void nothingToShowGivesNoQr() {
        assertEquals("", ArrivalQr.text(null));
        assertEquals("", ArrivalQr.text(new modelEventArrival("e1", enumEventPrivate.none, "")));
        assertEquals("", ArrivalQr.text(new modelEventArrival("e1", enumEventPrivate.text, null)));
        assertEquals("", ArrivalQr.text(new modelEventArrival("e1", null, "x")));
    }
}
