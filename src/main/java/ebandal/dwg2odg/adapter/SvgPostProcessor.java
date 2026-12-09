// Copyright (c) 2026 Heesu Ban
// SPDX-License-Identifier: LicenseRef-dwg2odg-1.0.0
// See LICENSE and LICENSING.md in the project root.

package ebandal.dwg2odg.adapter;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SvgPostProcessor {
    public static final class Result {
        public final Path svgPath;
        public final boolean changed;
        public final String message;
        public Result(Path svgPath, boolean changed, String message) {
            this.svgPath = svgPath; this.changed = changed; this.message = message;
        }
    }

    private static final Pattern VIEWBOX = Pattern.compile("viewBox\\s*=\\s*\"([^\"]+)\"");
    private static final Pattern WIDTH = Pattern.compile("width\\s*=\\s*\"([0-9.]+)([a-zA-Z%]*)\"");
    private static final Pattern HEIGHT = Pattern.compile("height\\s*=\\s*\"([0-9.]+)([a-zA-Z%]*)\"");

    private SvgPostProcessor() {}

    public static Result normalize(Path svgPath) throws IOException {
        byte[] bytes = readAll(svgPath);
        String xml = new String(bytes, StandardCharsets.UTF_8);
        String original = xml;

        if (xml.indexOf("viewBox") < 0) {
            Matcher wm = WIDTH.matcher(xml);
            Matcher hm = HEIGHT.matcher(xml);
            if (wm.find() && hm.find()) {
                String w = wm.group(1);
                String h = hm.group(1);
                xml = xml.replaceFirst("<svg\\b", "<svg viewBox=\"0 0 " + w + " " + h + "\"");
            }
        }

        // Ensure width/height exist for LO import stability (fallback to viewBox)
        if ((xml.indexOf("width=") < 0 || xml.indexOf("height=") < 0) && xml.indexOf("viewBox") >= 0) {
            Matcher vm = VIEWBOX.matcher(xml);
            if (vm.find()) {
                String[] parts = vm.group(1).trim().split("\\s+");
                if (parts.length == 4) {
                    String w = parts[2];
                    String h = parts[3];
                    if (xml.indexOf("width=") < 0) xml = xml.replaceFirst("<svg\\b", "<svg width=\"" + w + "\"");
                    if (xml.indexOf("height=") < 0) xml = xml.replaceFirst("<svg\\b", "<svg height=\"" + h + "\"");
                }
            }
        }

        boolean changed = !original.equals(xml);
        if (changed) Files.write(svgPath, xml.getBytes(StandardCharsets.UTF_8));
        return new Result(svgPath, changed, changed ? "normalized" : "ok");
    }

    private static byte[] readAll(Path p) throws IOException {
        InputStream in = null;
        try {
            in = Files.newInputStream(p);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int r;
            while ((r = in.read(buf)) >= 0) bos.write(buf, 0, r);
            return bos.toByteArray();
        } finally {
            if (in != null) try { in.close(); } catch (IOException ignored) { }
        }
    }
}

