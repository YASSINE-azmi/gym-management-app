package com.gym.util;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import java.util.Map;
import javafx.scene.image.Image;
import javafx.scene.image.PixelWriter;
import javafx.scene.image.WritableImage;
import javafx.scene.paint.Color;

/** QR codes for member cards (ZXing). */
public final class QrCode {

    private QrCode() {
    }

    /** The QR code of {@code text} as black/white squares, {@code size} x {@code size}, with a 1-module quiet border. */
    public static BitMatrix matrix(String text, int size) {
        try {
            return new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, size, size, Map.of(EncodeHintType.MARGIN, 1));
        } catch (WriterException e) {
            throw new IllegalArgumentException("Cannot make a QR code for " + text, e);
        }
    }

    public static Image image(String text, int size) {
        BitMatrix m = matrix(text, size);
        WritableImage image = new WritableImage(m.getWidth(), m.getHeight());
        PixelWriter px = image.getPixelWriter();
        for (int y = 0; y < m.getHeight(); y++) {
            for (int x = 0; x < m.getWidth(); x++) {
                px.setColor(x, y, m.get(x, y) ? Color.BLACK : Color.WHITE);
            }
        }
        return image;
    }
}
