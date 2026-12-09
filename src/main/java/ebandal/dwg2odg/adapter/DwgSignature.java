// Copyright (c) 2026 Heesu Ban
// SPDX-License-Identifier: LicenseRef-dwg2odg-1.0.0
// See LICENSE and LICENSING.md in the project root.

package ebandal.dwg2odg.adapter;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Recognizes a DWG file by its first six bytes, the version string "AC" + four digits
 * (for example AC1015 for R2000, AC1032 for R2018). Type detection uses this so that
 * LibreOffice does not hand other files (text, XML, other drawings) to this filter.
 */
public final class DwgSignature {
    public static final int LENGTH = 6;

    private DwgSignature() {
    }

    public static boolean matches(byte[] head, int len) {
        if (head == null || len < LENGTH || head.length < LENGTH) return false;
        if (head[0] != 'A' || head[1] != 'C') return false;
        for (int i = 2; i < LENGTH; i++) {
            if (head[i] < '0' || head[i] > '9') return false;
        }
        return true;
    }

    public static boolean matches(Path file) {
        try (InputStream in = Files.newInputStream(file)) {
            byte[] head = new byte[LENGTH];
            int n = 0;
            while (n < LENGTH) {
                int r = in.read(head, n, LENGTH - n);
                if (r < 0) break;
                n += r;
            }
            return matches(head, n);
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }
}
