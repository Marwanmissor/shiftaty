package com.marwan.shifts;

import static org.junit.Assert.*;

import org.junit.Test;

import java.nio.charset.StandardCharsets;

public class QrEncoderTest {

    @Test
    public void shortInputIsVersion1() {
        boolean[][] m = QrEncoder.encode("hi".getBytes(StandardCharsets.UTF_8));
        assertNotNull(m);
        assertEquals(21, m.length);
    }

    @Test
    public void longestVersion15InputFitsAndOneMoreByteDoesNot() {
        assertNotNull(QrEncoder.encode(new byte[412]));
        assertNull(QrEncoder.encode(new byte[413]));
    }

    @Test
    public void shareLinkMatchesStoredQrMatrix() {
        byte[] data = ShareApp.LINK.getBytes(StandardCharsets.UTF_8);
        boolean found = false;
        for (int mask = 0; mask < 8 && !found; mask++) {
            boolean[][] m = QrEncoder.encode(data, mask);
            assertEquals(QrData.N, m.length);          // version 5
            boolean same = true;
            for (int y = 0; y < QrData.N && same; y++) {
                for (int x = 0; x < QrData.N && same; x++) {
                    if (m[y][x] != QrData.dark(x, y)) same = false;
                }
            }
            found = same;
        }
        assertTrue("no mask reproduces QrData", found);
    }
}
