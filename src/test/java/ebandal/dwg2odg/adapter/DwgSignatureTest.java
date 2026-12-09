// Copyright (c) 2026 Heesu Ban
// SPDX-License-Identifier: LicenseRef-dwg2odg-1.0.0
// See LICENSE and LICENSING.md in the project root.

package ebandal.dwg2odg.adapter;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

public class DwgSignatureTest {

    @TempDir
    Path temp;

    private Path write(String name, byte[] content) throws Exception {
        Path f = temp.resolve(name);
        Files.write(f, content);
        return f;
    }

    @Test
    void acceptsDwgVersionStrings() throws Exception {
        for (String v : new String[] {"AC1012", "AC1015", "AC1018", "AC1024", "AC1027", "AC1032"}) {
            byte[] head = (v + "\0\0\0\0").getBytes(StandardCharsets.US_ASCII);
            assertTrue(DwgSignature.matches(write(v + ".dwg", head)), v);
        }
    }

    @Test
    void rejectsOtherFiles() throws Exception {
        assertFalse(DwgSignature.matches(write("A.java", "// Copyright".getBytes(StandardCharsets.US_ASCII))));
        assertFalse(DwgSignature.matches(write("tasks.json", "{\n  \"version\"".getBytes(StandardCharsets.US_ASCII))));
        assertFalse(DwgSignature.matches(write("short.dwg", "AC10".getBytes(StandardCharsets.US_ASCII))));
        assertFalse(DwgSignature.matches(write("empty.dwg", new byte[0])));
        assertFalse(DwgSignature.matches(write("letters.dwg", "ACABCD".getBytes(StandardCharsets.US_ASCII))));
        assertFalse(DwgSignature.matches(temp.resolve("missing.dwg")));
    }
}
