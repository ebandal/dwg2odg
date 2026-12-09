// Copyright (c) 2026 Heesu Ban
// SPDX-License-Identifier: LicenseRef-dwg2odg-1.0.0
// See LICENSE and LICENSING.md in the project root.

package ebandal.dwg2odg.uno;

import com.sun.star.awt.MessageBoxButtons;
import com.sun.star.awt.XMessageBox;
import com.sun.star.awt.XMessageBoxFactory;
import com.sun.star.awt.XWindow;
import com.sun.star.awt.XWindowPeer;
import com.sun.star.frame.XFrame;
import com.sun.star.frame.XFramesSupplier;
import com.sun.star.frame.XModel;
import com.sun.star.lang.XComponent;
import com.sun.star.lang.XMultiComponentFactory;
import com.sun.star.uno.UnoRuntime;
import com.sun.star.uno.XComponentContext;

import java.util.logging.Logger;

public final class UnoDialogs {
    private static final Logger LOG = Logger.getLogger("dwg2odg");

    private UnoDialogs() {}

    public static void showStatus(XComponentContext context, XComponent doc, String message) {
        LOG.info(message);
    }

    public static void showError(XComponentContext context, XComponent doc, String message) {
        LOG.warning(message);
        showBox(context, doc, com.sun.star.awt.MessageBoxType.ERRORBOX, "DWG 오류", message);
    }

    /** An information box: the drawing opened, but the user should know something about it. */
    public static void showInfo(XComponentContext context, XComponent doc, String message) {
        LOG.info(message);
        showBox(context, doc, com.sun.star.awt.MessageBoxType.INFOBOX, "DWG 가져오기", message);
    }

    private static void showBox(XComponentContext context, XComponent doc, com.sun.star.awt.MessageBoxType type,
            String title, String message) {
        try {
            XWindowPeer peer = getParentPeer(context, doc);
            if (peer == null || context == null) return;
            XMultiComponentFactory mcf = context.getServiceManager();
            if (mcf == null) return;
            Object toolkitObj = mcf.createInstanceWithContext("com.sun.star.awt.Toolkit", context);
            XMessageBoxFactory mbf = UnoRuntime.queryInterface(XMessageBoxFactory.class, toolkitObj);
            if (mbf == null) return;
            XMessageBox box = mbf.createMessageBox(peer, type, (short) MessageBoxButtons.BUTTONS_OK, title, message);
            if (box != null) box.execute();
        } catch (Throwable t) {
            LOG.warning("Dialog failed: " + t.getMessage());
        }
    }

    private static XWindowPeer getParentPeer(XComponentContext context, XComponent doc) {
        try {
            XModel model = UnoRuntime.queryInterface(XModel.class, doc);
            if (model != null && model.getCurrentController() != null && model.getCurrentController().getFrame() != null) {
                XWindow w = model.getCurrentController().getFrame().getContainerWindow();
                XWindowPeer peer = UnoRuntime.queryInterface(XWindowPeer.class, w);
                if (peer != null) return peer;
            }
        } catch (Throwable ignored) { }
        try {
            XMultiComponentFactory mcf = context.getServiceManager();
            if (mcf == null) return null;
            Object desktopObj = mcf.createInstanceWithContext("com.sun.star.frame.Desktop", context);
            XFramesSupplier fs = UnoRuntime.queryInterface(XFramesSupplier.class, desktopObj);
            if (fs != null && fs.getActiveFrame() != null) {
                XFrame frame = fs.getActiveFrame();
                XWindow w = frame.getContainerWindow();
                return UnoRuntime.queryInterface(XWindowPeer.class, w);
            }
        } catch (Throwable ignored) { }
        return null;
    }
}

