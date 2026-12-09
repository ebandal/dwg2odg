// Copyright (c) 2026 Heesu Ban
// SPDX-License-Identifier: LicenseRef-dwg2odg-1.0.0
// See LICENSE and LICENSING.md in the project root.

package ebandal.dwg2odg.adapter;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Sorts a DWG file into a mode by its size alone, before it is read.
 * (The header variables such as EXTMIN/EXTMAX are bit-packed and, from R2004, compressed:
 * they cannot be read reliably without parsing, so they are not guessed at here.)
 */
public final class DwgClassifier {
    public static final long SMALL_MAX_BYTES = 10L * 1024L * 1024L;
    public static final long LARGE_MIN_BYTES = 100L * 1024L * 1024L;

    private DwgClassifier() {}

    public static DwgProfile classify(Path dwg) throws IOException {
        long size = Files.size(dwg);
        if (size >= LARGE_MIN_BYTES) return new DwgProfile(size, DwgProfile.Mode.LARGE, "size>=100MB");
        if (size >= SMALL_MAX_BYTES) return new DwgProfile(size, DwgProfile.Mode.MEDIUM, "size>=10MB");
        return new DwgProfile(size, DwgProfile.Mode.SMALL, "size<10MB");
    }
}
