// Copyright (c) 2026 Heesu Ban
// SPDX-License-Identifier: LicenseRef-dwg2odg-1.0.0
// See LICENSE and LICENSING.md in the project root.

package ebandal.dwg2odg.adapter;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

public class DwgClassifierTest {

    @TempDir
    Path temp;

    @Test
    void smallFileClassifiedAsSmall() throws Exception {
        Path f = temp.resolve("small.dwg");
        Files.write(f, new byte[1024]);
        DwgProfile p = DwgClassifier.classify(f);
        assertEquals(DwgProfile.Mode.SMALL, p.getMode());
        assertTrue(p.toDisplayString().contains("DWG"));
    }

    @Test
    void mediumFileClassifiedAsMedium() throws Exception {
        Path f = temp.resolve("medium.dwg");
        byte[] data = new byte[(int) (11L * 1024L * 1024L)];
        Files.write(f, data);
        DwgProfile p = DwgClassifier.classify(f);
        assertEquals(DwgProfile.Mode.MEDIUM, p.getMode());
        assertEquals("size>=10MB", p.getReason());
    }

    @Test
    void largeFileClassifiedAsLarge() throws Exception {
        Path f = temp.resolve("large.dwg");
        try (java.io.RandomAccessFile raf = new java.io.RandomAccessFile(f.toFile(), "rw")) {
            raf.setLength(101L * 1024L * 1024L);
        }
        DwgProfile p = DwgClassifier.classify(f);
        assertEquals(DwgProfile.Mode.LARGE, p.getMode());
        assertTrue(p.toDisplayString().contains("DWG"));
    }

    @Test
    void smallFileWithAnyBytesStaysSmall() throws Exception {
        // bytes that look like huge extents must not make a small file LARGE
        Path f = temp.resolve("extents.dwg");
        byte[] buf = new byte[256];
        ByteBuffer bb = ByteBuffer.wrap(buf).order(ByteOrder.LITTLE_ENDIAN);
        bb.position(0x20);
        bb.putDouble(0.0);
        bb.putDouble(0.0);
        bb.putDouble(200000.0);
        bb.putDouble(100.0);
        Files.write(f, buf);
        DwgProfile p = DwgClassifier.classify(f);
        assertEquals(DwgProfile.Mode.SMALL, p.getMode());
        assertEquals("size<10MB", p.getReason());
    }
}
