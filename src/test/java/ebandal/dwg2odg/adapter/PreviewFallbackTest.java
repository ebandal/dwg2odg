// Copyright (c) 2026 Heesu Ban
// SPDX-License-Identifier: LicenseRef-dwg2odg-1.0.0
// See LICENSE and LICENSING.md in the project root.

package ebandal.dwg2odg.adapter;

import io.dwg.sections.appdata.PreviewImages;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class PreviewFallbackTest {

    private static byte[] encode(BufferedImage img, String format) throws Exception {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        assertTrue(ImageIO.write(img, format, out));
        return out.toByteArray();
    }

    private static BufferedImage image(int w, int h, int type) {
        BufferedImage img = new BufferedImage(w, h, type);
        img.setRGB(1, 1, 0xFF0000);
        return img;
    }

    @Test
    void readsBmpStoredWithoutFileHeader() throws Exception {
        for (int type : new int[] {BufferedImage.TYPE_3BYTE_BGR, BufferedImage.TYPE_BYTE_INDEXED}) {
            byte[] bmp = encode(image(40, 30, type), "bmp");
            byte[] dib = Arrays.copyOfRange(bmp, 14, bmp.length);   // as the DWG keeps it
            PreviewImages p = new PreviewImages();
            p.add(new PreviewImages.Image(PreviewFallback.CODE_BMP, dib));
            BufferedImage back = PreviewFallback.image(p);
            assertNotNull(back, "type " + type);
            assertEquals(40, back.getWidth());
            assertEquals(30, back.getHeight());
            assertEquals(0xFF0000, back.getRGB(1, 1) & 0xFFFFFF, "type " + type);
        }
    }

    @Test
    void picksTheLargestImageAndIgnoresHeaderData() throws Exception {
        PreviewImages p = new PreviewImages();
        p.add(new PreviewImages.Image(1, new byte[80]));      // header data
        p.add(new PreviewImages.Image(PreviewFallback.CODE_PNG, encode(image(20, 10, BufferedImage.TYPE_INT_RGB), "png")));
        p.add(new PreviewImages.Image(PreviewFallback.CODE_PNG, encode(image(200, 100, BufferedImage.TYPE_INT_RGB), "png")));
        assertEquals(200, PreviewFallback.image(p).getWidth());
        assertNull(PreviewFallback.image(new PreviewImages()));
        assertNull(PreviewFallback.image(null));
    }

    @Test
    void svgHoldsImageAndEscapedNote() throws Exception {
        String svg = PreviewFallback.svg(image(256, 128, BufferedImage.TYPE_INT_RGB), new String[] {"3D 솔리드 <15>"});
        assertTrue(svg.contains("data:image/png;base64,"));
        assertTrue(svg.contains("3D 솔리드 &lt;15&gt;"));
        assertTrue(svg.contains("viewBox=\"0 0 1000 "), svg.substring(0, 300));
    }

    @Test
    void describesUnsupportedTypesMostFirst() {
        Map<String, Integer> m = new LinkedHashMap<>();
        m.put("DwgSurface", 1);
        m.put("DwgSolid3d", 15);
        m.put("DwgOle2frame", 2);
        assertEquals("3D 솔리드 15개, OLE 개체 2개, 서피스 1개", UnsupportedTally.describe(m));
    }
}
