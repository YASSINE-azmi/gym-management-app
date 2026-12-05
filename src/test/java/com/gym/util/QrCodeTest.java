package com.gym.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.zxing.BinaryBitmap;
import com.google.zxing.LuminanceSource;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.qrcode.QRCodeReader;
import org.junit.jupiter.api.Test;

class QrCodeTest {

    /** What a scanner would read from the printed card must be exactly the member code. */
    @Test
    void qrCodeDecodesBackToTheMemberCode() throws Exception {
        String code = MemberCode.of(123);
        BitMatrix matrix = QrCode.matrix(code, 160);
        assertEquals(160, matrix.getWidth());

        String read = new QRCodeReader().decode(new BinaryBitmap(new HybridBinarizer(new Pixels(matrix)))).getText();
        assertEquals("M000123", read);
        assertEquals(123, MemberCode.parse(read));
    }

    /** Feeds the black/white matrix to the ZXing reader as a grey-scale picture. */
    private static final class Pixels extends LuminanceSource {
        private final BitMatrix m;

        Pixels(BitMatrix m) {
            super(m.getWidth(), m.getHeight());
            this.m = m;
        }

        @Override
        public byte[] getRow(int y, byte[] row) {
            byte[] r = row != null && row.length >= getWidth() ? row : new byte[getWidth()];
            for (int x = 0; x < getWidth(); x++) {
                r[x] = (byte) (m.get(x, y) ? 0 : 255);
            }
            return r;
        }

        @Override
        public byte[] getMatrix() {
            byte[] all = new byte[getWidth() * getHeight()];
            for (int y = 0; y < getHeight(); y++) {
                System.arraycopy(getRow(y, null), 0, all, y * getWidth(), getWidth());
            }
            return all;
        }
    }
}
