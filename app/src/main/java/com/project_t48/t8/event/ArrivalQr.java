package com.project_t48.t8.event;

import android.graphics.Bitmap;
import android.graphics.Color;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel;
import com.projectt48.T6.enums.enumEventPrivate;
import com.projectt48.T6.model.modelEventArrival;

import java.util.EnumMap;
import java.util.Map;

/**
 * The QR of the private content an accepted registrant receives on the spot (HiF CARTE.md §4.4): drawn on the phone
 * with ZXing, never sent anywhere. It carries the content itself: the text, the address, or the survey.
 */
public final class ArrivalQr {

    /** What the QR of a survey says: its identifier, behind a prefix that tells it from a text. */
    static final String SURVEY_PREFIX = "t8-survey:";

    private ArrivalQr() {
    }

    /** What the QR carries; empty when there is nothing to show. */
    @NonNull
    static String text(@Nullable modelEventArrival arrival) {
        if (arrival == null || arrival.kind() == null || arrival.value() == null || arrival.value().isEmpty()) return "";
        return arrival.kind() == enumEventPrivate.survey ? SURVEY_PREFIX + arrival.value()
                : arrival.kind() == enumEventPrivate.none ? "" : arrival.value();
    }

    /** The modules of the QR of this text, square, with a quiet zone. */
    @NonNull
    static BitMatrix matrix(@NonNull String text, int size) throws WriterException {
        final Map<EncodeHintType, Object> hints = new EnumMap<>(EncodeHintType.class);
        hints.put(EncodeHintType.ERROR_CORRECTION, ErrorCorrectionLevel.M);
        hints.put(EncodeHintType.CHARACTER_SET, "UTF-8");
        hints.put(EncodeHintType.MARGIN, 2);
        return new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, hints);
    }

    /** The QR of this text as an image; {@code null} when it cannot be drawn. */
    @Nullable
    public static Bitmap bitmap(@NonNull String text, int size) {
        if (text.isEmpty()) return null;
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
}
