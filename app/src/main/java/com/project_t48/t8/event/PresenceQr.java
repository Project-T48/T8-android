package com.project_t48.t8.event;

import android.graphics.Bitmap;
import android.graphics.Color;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.BinaryBitmap;
import com.google.zxing.DecodeHintType;
import com.google.zxing.EncodeHintType;
import com.google.zxing.LuminanceSource;
import com.google.zxing.NotFoundException;
import com.google.zxing.PlanarYUVLuminanceSource;
import com.google.zxing.ReaderException;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.projectt48.T6.model.modelEventPresence;

import java.util.EnumMap;
import java.util.Map;

/**
 * The presence QR of an event (HiF APRES-TESTS.md §1): the author's phone draws it (it changes every 10 seconds), a
 * participant's camera reads it. ZXing on both sides; nothing leaves the phone but what the participant then sends to
 * HiF with their precise position.
 */
public final class PresenceQr {

    private PresenceQr() {
    }

    /** The modules of the QR of this text, square, with a quiet zone. */
    @NonNull
    static BitMatrix matrix(@NonNull String text, int size) throws WriterException {
        final Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.MARGIN, 2);
        return new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints);
    }

    /** The QR of this text as an image; {@code null} when it cannot be drawn. */
    @Nullable
    public static Bitmap bitmap(@NonNull String text, int size) {
        try {
            final BitMatrix matrix = matrix(text, size);
            final int width = matrix.getWidth();
            final int height = matrix.getHeight();
            final int[] pixels = new int[width * height];
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) pixels[y * width + x] = matrix.get(x, y) ? Color.BLACK : Color.WHITE;
            }
            return Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888);
        } catch (WriterException | IllegalArgumentException cannotDraw) {
            return null;
        }
    }

    /**
     * The text of a QR found in a camera frame (its luminance: the Y plane), or {@code null}. Only a QR of an event is
     * kept: anything else the camera sees is ignored.
     */
    @Nullable
    public static String decode(@NonNull byte[] luminance, int rowStride, int width, int height) {
        if (width <= 0 || height <= 0 || rowStride < width || luminance.length < rowStride * (height - 1) + width) return null;
        final LuminanceSource source = new PlanarYUVLuminanceSource(luminance, rowStride, height, 0, 0, width, height, false);
        return decode(source);
    }

    @Nullable
    static String decode(@NonNull LuminanceSource source) {
        final Map<DecodeHintType, Object> hints = new EnumMap<>(DecodeHintType.class);
        hints.put(DecodeHintType.TRY_HARDER, Boolean.TRUE);
        try {
            final String text = new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(source)), hints).getText();
            return text != null && modelEventPresence.parse(text) != null ? text : null;
        } catch (NotFoundException nothing) {
            return null;
        } catch (ReaderException | RuntimeException unreadable) {
            return null;
        }
    }
}
