// Copyright (c) 2026 Heesu Ban
// SPDX-License-Identifier: LicenseRef-dwg2odg-1.0.0
// See LICENSE and LICENSING.md in the project root.

package ebandal.dwg2odg.uno;

import com.sun.star.awt.Size;
import com.sun.star.beans.PropertyValue;
import com.sun.star.beans.XPropertySet;
import com.sun.star.drawing.XDrawPage;
import com.sun.star.drawing.XDrawPages;
import com.sun.star.drawing.XDrawPagesSupplier;
import com.sun.star.drawing.XShape;
import com.sun.star.frame.XComponentLoader;
import com.sun.star.graphic.XGraphic;
import com.sun.star.graphic.XGraphicProvider;
import com.sun.star.lang.XComponent;
import com.sun.star.lang.XMultiComponentFactory;
import com.sun.star.lang.XMultiServiceFactory;
import com.sun.star.uno.UnoRuntime;
import com.sun.star.uno.XComponentContext;

import java.io.File;
import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class DrawSvgImporter {
    private static final Logger LOG = Logger.getLogger("dwg2odg");

    private DrawSvgImporter() {}

    public static boolean insertSvgIntoDraw(XComponentContext context, XComponent targetDocument, Path svgPath) {
        try {
            if (context == null || targetDocument == null || svgPath == null) return false;
            String svgUrl = toFileUrl(svgPath.toFile());

            XDrawPagesSupplier dps = UnoRuntime.queryInterface(XDrawPagesSupplier.class, targetDocument);
            if (dps == null) {
                LOG.warning("Target is not a Draw/Impress document (no XDrawPagesSupplier)");
                return false;
            }
            XDrawPages pages = dps.getDrawPages();
            if (pages == null || pages.getCount() < 1) return false;
            Object pageObj = pages.getByIndex(0);
            XDrawPage page = UnoRuntime.queryInterface(XDrawPage.class, pageObj);
            if (page == null) return false;

            XMultiComponentFactory mcf = context.getServiceManager();
            if (mcf == null) return false;

            Object providerObj = mcf.createInstanceWithContext("com.sun.star.graphic.GraphicProvider", context);
            XGraphicProvider provider = UnoRuntime.queryInterface(XGraphicProvider.class, providerObj);
            if (provider == null) {
                LOG.warning("GraphicProvider unavailable");
                return false;
            }
            PropertyValue[] mediaProps = new PropertyValue[1];
            mediaProps[0] = new PropertyValue();
            mediaProps[0].Name = "URL";
            mediaProps[0].Value = svgUrl;
            XGraphic graphic = provider.queryGraphic(mediaProps);
            if (graphic == null) {
                LOG.warning("GraphicProvider returned null graphic for " + svgUrl);
                return false;
            }

            XMultiServiceFactory msf = UnoRuntime.queryInterface(XMultiServiceFactory.class, targetDocument);
            if (msf == null) return false;
            Object shapeObj = msf.createInstance("com.sun.star.drawing.GraphicObjectShape");
            XShape shape = UnoRuntime.queryInterface(XShape.class, shapeObj);
            if (shape == null) return false;

            // Determine page size for fitting
            Size pageSize = getPageSize(page);
            Size graphicSize = getGraphicSize100thMm(graphic, pageSize);

            XPropertySet ps = UnoRuntime.queryInterface(XPropertySet.class, shape);
            if (ps != null) {
                ps.setPropertyValue("Graphic", graphic);
                // anchor/position
            }

            shape.setSize(graphicSize);
            shape.setPosition(new com.sun.star.awt.Point(
                    Math.max(0, (pageSize.Width - graphicSize.Width) / 2),
                    Math.max(0, (pageSize.Height - graphicSize.Height) / 2)));

            page.add(shape);
            return true;
        } catch (Throwable t) {
            LOG.log(Level.SEVERE, "Failed to insert SVG into Draw", t);
            return false;
        }
    }

    static Size getPageSize(XDrawPage page) {
        Size def = new Size(28000, 21000); // A4 landscape-ish default in 100th mm
        try {
            XPropertySet ps = UnoRuntime.queryInterface(XPropertySet.class, page);
            if (ps != null) {
                Object w = ps.getPropertyValue("Width");
                Object h = ps.getPropertyValue("Height");
                if (w instanceof Integer && h instanceof Integer) {
                    int wi = ((Integer) w).intValue();
                    int hi = ((Integer) h).intValue();
                    if (wi > 0 && hi > 0) return new Size(wi, hi);
                }
            }
        } catch (Throwable ignored) { }
        return def;
    }

    static Size getGraphicSize100thMm(XGraphic graphic, Size pageSize) {
        // fallback: fit to page with margin
        int margin = 1000; // 1cm
        int maxW = Math.max(1000, pageSize.Width - margin * 2);
        int maxH = Math.max(1000, pageSize.Height - margin * 2);
        try {
            XPropertySet gps = UnoRuntime.queryInterface(XPropertySet.class, graphic);
            if (gps != null) {
                Object s = gps.getPropertyValue("Size100thMM");
                if (s instanceof Size) {
                    Size gs = (Size) s;
                    if (gs.Width > 0 && gs.Height > 0) {
                        return fit(gs.Width, gs.Height, maxW, maxH);
                    }
                }
                // Some graphics expose SizePixel; ignore for now.
            }
        } catch (Throwable ignored) { }
        return new Size(maxW, maxH);
    }

    static Size fit(int srcW, int srcH, int maxW, int maxH) {
        double scale = Math.min((double) maxW / (double) srcW, (double) maxH / (double) srcH);
        if (scale <= 0) scale = 1.0;
        int w = Math.max(1, (int) Math.round(srcW * scale));
        int h = Math.max(1, (int) Math.round(srcH * scale));
        return new Size(w, h);
    }

    static String toFileUrl(File f) {
        String p = f.getAbsolutePath().replace('\\', '/');
        if (!p.startsWith("/")) p = "/" + p;
        return "file://" + p;
    }

    public static void setDocumentTitleHint(XComponent targetDocument, String title) {
        // reserved (no-op): avoids noisy UI dependencies
    }
}

