// Copyright (c) 2026 Heesu Ban
// SPDX-License-Identifier: LicenseRef-dwg2odg-1.0.0
// See LICENSE and LICENSING.md in the project root.

package ebandal.dwg2odg.uno;

import ebandal.dwg2odg.adapter.DwgClassifier;
import ebandal.dwg2odg.adapter.DwgProfile;
import ebandal.dwg2odg.adapter.DwgSignature;
import ebandal.dwg2odg.adapter.DwgSvgConverter;
import ebandal.dwg2odg.adapter.SvgPostProcessor;
import ebandal.dwg2odg.util.AppConfig;
import com.sun.star.beans.PropertyValue;
import com.sun.star.document.XExtendedFilterDetection;
import com.sun.star.document.XFilter;
import com.sun.star.document.XImporter;
import com.sun.star.io.XInputStream;
import com.sun.star.io.XSeekable;
import com.sun.star.lang.IllegalArgumentException;
import com.sun.star.lang.XComponent;
import com.sun.star.lang.XInitialization;
import com.sun.star.lang.XServiceInfo;
import com.sun.star.lib.uno.helper.WeakBase;
import com.sun.star.uno.UnoRuntime;
import com.sun.star.uno.XComponentContext;

import java.io.File;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.logging.Level;
import java.util.logging.Logger;

public class DwgImportFilter extends WeakBase implements XFilter, XImporter, XInitialization, XServiceInfo, XExtendedFilterDetection {
    public static final String IMPLEMENTATION_NAME = "ebandal.dwg2odg.uno.DwgImportFilter";
    public static final String[] SERVICE_NAMES = {
            "com.sun.star.document.ImportFilter",
            "ebandal.dwg2odg.DwgImportFilter"
    };

    private static final Logger LOG = AppConfig.logger();

    private final XComponentContext context;
    private XComponent targetDocument;

    public DwgImportFilter(XComponentContext context) {
        this.context = context;
        AppConfig.initLogging();
    }

    @Override
    public void initialize(Object[] args) throws com.sun.star.uno.Exception {
        // nothing to configure: jDwgParser is part of this extension
    }

    @Override
    public void setTargetDocument(XComponent document) throws IllegalArgumentException {
        if (document == null) throw new IllegalArgumentException("Target document is null");
        this.targetDocument = document;
    }

    @Override
    public String detect(PropertyValue[][] args) {
        LOG.fine("detect called");
        String url = null;
        Object inputStream = null;
        if (args != null) {
            for (int i = 0; i < args.length; i++) {
                if (args[i] == null) continue;
                for (int j = 0; j < args[i].length; j++) {
                    PropertyValue pv = args[i][j];
                    if (pv == null || pv.Name == null) continue;
                    if ("URL".equals(pv.Name) && pv.Value != null) {
                        url = pv.Value.toString();
                    } else if ("InputStream".equals(pv.Name)) {
                        inputStream = pv.Value;
                    }
                }
            }
        }
        // Only claim files that start with a DWG version string: LibreOffice may offer any file
        // to this detector, and claiming it would open e.g. a .java or .json file as a broken DWG.
        if (url != null && !url.trim().isEmpty()) {
            try {
                Path path = toPath(url);
                if (path != null && Files.isRegularFile(path)) {
                    if (DwgSignature.matches(path)) {
                        LOG.info("DWG detected via URL: " + path);
                        return "drawing_dwg";
                    }
                    LOG.fine("not a DWG (signature): " + path);
                    return "";
                }
            } catch (Throwable ignored) { }
        }
        if (inputStream != null && streamHasDwgSignature(inputStream)) {
            LOG.info("DWG detected via InputStream");
            return "drawing_dwg";
        }
        return "";
    }

    /** Reads the first bytes of a UNO input stream and rewinds it, so later readers see the whole file. */
    private static boolean streamHasDwgSignature(Object stream) {
        XInputStream in = UnoRuntime.queryInterface(XInputStream.class, stream);
        if (in == null) return false;
        XSeekable seek = UnoRuntime.queryInterface(XSeekable.class, stream);
        try {
            long start = seek != null ? seek.getPosition() : 0;
            byte[][] buf = new byte[1][];
            int n = in.readBytes(buf, DwgSignature.LENGTH);
            if (seek != null) {
                seek.seek(start);
            }
            return DwgSignature.matches(buf[0], n);
        } catch (Throwable t) {
            LOG.log(Level.FINE, "DWG signature check on InputStream failed", t);
            return false;
        }
    }

    @Override
    public boolean filter(PropertyValue[] descriptor) {
        File svgTemp = null;
        try {
            String url = getProperty(descriptor, "URL");
            if (url == null || url.trim().isEmpty()) {
                LOG.warning("DWG import: missing URL");
                return false;
            }
            Path dwgPath = toPath(url);
            if (dwgPath == null || !Files.exists(dwgPath)) {
                LOG.warning("DWG import: file not found: " + url);
                showError("DWG 파일을 찾을 수 없습니다:\n" + url);
                return false;
            }

            DwgProfile profile = DwgClassifier.classify(dwgPath);
            LOG.info("DWG detected: " + profile.toDisplayString() + " reason=" + profile.getReason());
            showStatus(profile.toDisplayString());

            AppConfig cfg = AppConfig.load();

            showStatus(profile.toDisplayString() + "  (1/3) DWG->SVG 변환 중...");
            svgTemp = File.createTempFile("dwg2odg-", ".svg");
            Path svgPath = svgTemp.toPath();

            DwgSvgConverter converter = new DwgSvgConverter(cfg.getTimeoutSeconds(), cfg.getMaxMemoryBytes());
            DwgSvgConverter.Result conv = converter.convertToSvg(dwgPath, svgPath);
            LOG.info("jDwgParser " + io.dwg.api.Version.number() + ": ok=" + conv.ok + " ms=" + conv.elapsedMs
                    + " entities=" + conv.entities + " decoded=" + conv.decoded + " failed=" + conv.failedToDecode);
            if (!conv.ok) {
                String detail = conv.error == null ? "unknown error" : conv.error;
                LOG.warning("DWG->SVG failed: " + detail);
                showError("DWG->SVG 변환에 실패했습니다.\n\n" + detail);
                return false;
            }

            showStatus(profile.toDisplayString() + "  (2/3) SVG 보정 중...");
            SvgPostProcessor.normalize(svgPath);

            showStatus(profile.toDisplayString() + "  (3/3) Draw 문서 생성 중...");
            boolean inserted = DrawSvgImporter.insertSvgIntoDraw(context, targetDocument, svgPath);
            if (!inserted) {
                showError("SVG를 LibreOffice Draw 문서로 임포트하는 데 실패했습니다.\nSVG: " + svgPath);
                return false;
            }

            if (conv.notice != null) {
                if (conv.previewOnly) {
                    UnoDialogs.showInfo(context, targetDocument, conv.notice);
                } else {
                    LOG.info("partly drawn: " + conv.notice);
                }
            }
            showStatus("완료: " + dwgPath.getFileName() + " (" + profile.getMode() + ", " + conv.elapsedMs + "ms)"
                    + (conv.previewOnly ? " - 미리보기 이미지" : ""));
            LOG.info("DWG import completed: " + dwgPath);
            return true;
        } catch (Throwable t) {
            LOG.log(Level.SEVERE, "DWG import failed", t);
            showError("DWG 가져오기 중 예기치 않은 오류가 발생했습니다.\n" + t.getClass().getName() + ": " + t.getMessage());
            return false;
        } finally {
            if (svgTemp != null && svgTemp.exists()) {
                try { svgTemp.delete(); } catch (Exception ignored) { }
            }
        }
    }

    @Override
    public void cancel() {
        LOG.info("DWG import cancel requested (best-effort)");
    }

    private void showStatus(String message) {
        try {
            UnoDialogs.showStatus(context, targetDocument, message);
        } catch (Throwable ignored) { }
    }

    private void showError(String message) {
        try {
            UnoDialogs.showError(context, targetDocument, message);
        } catch (Throwable t) {
            LOG.warning("Failed to show error dialog: " + t.getMessage());
        }
    }

    private static String getProperty(PropertyValue[] props, String name) {
        if (props == null || name == null) return null;
        for (int i = 0; i < props.length; i++) {
            PropertyValue p = props[i];
            if (p != null && name.equalsIgnoreCase(p.Name)) {
                Object v = p.Value;
                return v == null ? null : String.valueOf(v);
            }
        }
        return null;
    }

    static Path toPath(String urlOrPath) {
        if (urlOrPath == null) return null;
        String s = urlOrPath.trim();
        if (s.startsWith("file:")) {
            try {
                URI uri = URI.create(s.replace(" ", "%20"));
                return Paths.get(uri);
            } catch (Exception e) {
                // fall through
            }
        }
        if (s.startsWith("file:///")) {
            String p = s.substring("file:///".length());
            p = p.replace('/', File.separatorChar);
            return Paths.get(p);
        }
        return Paths.get(s);
    }

    @Override
    public String getImplementationName() { return IMPLEMENTATION_NAME; }

    @Override
    public boolean supportsService(String serviceName) {
        for (int i = 0; i < SERVICE_NAMES.length; i++) {
            if (SERVICE_NAMES[i].equals(serviceName)) return true;
        }
        return false;
    }

    @Override
    public String[] getSupportedServiceNames() { return SERVICE_NAMES.clone(); }
}
