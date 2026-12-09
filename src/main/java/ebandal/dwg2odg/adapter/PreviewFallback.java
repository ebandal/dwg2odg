// Copyright (c) 2026 Heesu Ban
// SPDX-License-Identifier: LicenseRef-dwg2odg-1.0.0
// See LICENSE and LICENSING.md in the project root.

package ebandal.dwg2odg.adapter;

import io.dwg.sections.appdata.PreviewImages;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Base64;

/**
 * When nothing of a drawing can be drawn, the preview image that AutoCAD saved in the DWG
 * (a BMP, or a PNG from R2013) is shown instead, as an SVG holding the image and a note under it.
 */
public final class PreviewFallback {
    static final int CODE_BMP = 2;
    static final int CODE_PNG = 6;

    private PreviewFallback() {
    }

    /** The largest BMP or PNG preview as a decoded image, or null when the file has none. */
    public static BufferedImage image(PreviewImages preview) {
        if (preview == null) return null;
        BufferedImage best = null;
        for (PreviewImages.Image im : preview.images()) {
            BufferedImage b = null;
            try {
                if (im.code == CODE_PNG) {
                    b = ImageIO.read(new ByteArrayInputStream(im.data()));
                } else if (im.code == CODE_BMP) {
                    b = ImageIO.read(new ByteArrayInputStream(bmpFile(im.data())));
                }
            } catch (IOException | RuntimeException e) {
                b = null;
            }
            if (b != null && (best == null || b.getWidth() * b.getHeight() > best.getWidth() * best.getHeight())) {
                best = b;
            }
        }
        return best;
    }

    /** The DWG keeps a BMP without its 14-byte file header (a device independent bitmap); add one. */
    static byte[] bmpFile(byte[] dib) {
        ByteBuffer d = ByteBuffer.wrap(dib).order(ByteOrder.LITTLE_ENDIAN);
        int headerSize = d.getInt(0);
        int bitCount = d.getShort(14) & 0xFFFF;
        int colorsUsed = headerSize >= 36 ? d.getInt(32) : 0;
        int palette = bitCount <= 8 ? (colorsUsed > 0 ? colorsUsed : 1 << bitCount) * 4 : 0;
        ByteBuffer out = ByteBuffer.allocate(14 + dib.length).order(ByteOrder.LITTLE_ENDIAN);
        out.put((byte) 'B').put((byte) 'M').putInt(14 + dib.length).putInt(0).putInt(14 + headerSize + palette);
        out.put(dib);
        return out.array();
    }

    /**
     * An SVG with the image at a readable size and the lines of {@code note} under it.
     * Units are pixels of the (enlarged) image.
     */
    public static String svg(BufferedImage image, String[] note) throws IOException {
        ByteArrayOutputStream png = new ByteArrayOutputStream();
        ImageIO.write(image, "png", png);
        // previews are small (often 256 px wide); show them at least 1000 units wide
        double scale = Math.max(1, 1000.0 / image.getWidth());
        double w = image.getWidth() * scale;
        double h = image.getHeight() * scale;
        double font = w / 45;
        double textH = note.length * font * 1.5 + font;
        StringBuilder sb = new StringBuilder();
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        sb.append(String.format(java.util.Locale.ROOT,
                "<svg xmlns=\"http://www.w3.org/2000/svg\" xmlns:xlink=\"http://www.w3.org/1999/xlink\" "
                        + "width=\"%.0f\" height=\"%.0f\" viewBox=\"0 0 %.0f %.0f\">\n", w, h + textH, w, h + textH));
        sb.append(String.format(java.util.Locale.ROOT,
                "<rect x=\"0\" y=\"0\" width=\"%.0f\" height=\"%.0f\" fill=\"white\"/>\n", w, h + textH));
        sb.append(String.format(java.util.Locale.ROOT,
                "<image x=\"0\" y=\"0\" width=\"%.0f\" height=\"%.0f\" preserveAspectRatio=\"none\" xlink:href=\"data:image/png;base64,",
                w, h));
        sb.append(Base64.getEncoder().encodeToString(png.toByteArray())).append("\"/>\n");
        for (int i = 0; i < note.length; i++) {
            sb.append(String.format(java.util.Locale.ROOT,
                    "<text x=\"%.1f\" y=\"%.1f\" font-family=\"sans-serif\" font-size=\"%.1f\" fill=\"#444444\">",
                    font * 0.5, h + font * 1.5 * (i + 1), font));
            sb.append(escape(note[i])).append("</text>\n");
        }
        sb.append("</svg>\n");
        return sb.toString();
    }

    static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
