// Copyright (c) 2026 Heesu Ban
// SPDX-License-Identifier: LicenseRef-dwg2odg-1.0.0
// See LICENSE and LICENSING.md in the project root.

package ebandal.dwg2odg.util;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.logging.SimpleFormatter;

public final class AppConfig {
    private static final Logger LOG = Logger.getLogger("dwg2odg");

    private final long timeoutSeconds;
    private final long maxMemoryMb;

    private AppConfig(long timeoutSeconds, long maxMemoryMb) {
        this.timeoutSeconds = timeoutSeconds;
        this.maxMemoryMb = maxMemoryMb;
    }

    /**
     * Reads the optional settings file. Nothing in it is required: jDwgParser is part of the extension.
     * <ul>
     * <li>{@code timeout.seconds}: limit for converting one file (default 300)</li>
     * <li>{@code max.memory.mb}: memory jDwgParser may use for one file's sections
     *     (default 0: half of LibreOffice's Java heap)</li>
     * </ul>
     */
    public static AppConfig load() {
        Properties p = new Properties();
        File cfg = configFile();
        if (cfg.isFile()) {
            FileInputStream in = null;
            try {
                in = new FileInputStream(cfg);
                p.load(in);
            } catch (IOException e) {
                LOG.log(Level.WARNING, "Failed to read config: " + cfg, e);
            } finally {
                closeQuietly(in);
            }
        }
        long timeout = parseLong(p.getProperty("timeout.seconds"), 300);
        long maxMemoryMb = parseLong(p.getProperty("max.memory.mb"), 0);
        return new AppConfig(timeout, maxMemoryMb);
    }

    public static Path getAppCachePath() {
        String osName = System.getProperty("os.name").toLowerCase();
        if (osName.contains("linux")) {
            String cacheHomeDir = System.getenv("XDG_CACHE_HOME");
            if (cacheHomeDir == null || cacheHomeDir.isEmpty())
                return Paths.get(System.getProperty("user.home"), ".cache", "dwg2odg");
            else
                return Paths.get(cacheHomeDir, "dwg2odg");
        } else if (osName.contains("mac")) {
            return Paths.get(System.getProperty("user.home"), "Library", "Caches", "dwg2odg");
        } else {
            return Paths.get(System.getProperty("user.home"), ".dwg2odg");
        }
    }

    public static File configFile() {
        return new File(getAppCachePath().toFile(), "dwg2odg.properties");
    }

    public static synchronized void initLogging() {
        try {
            Logger root = LOG;
            if (root.getHandlers().length > 0) return;
            Path baseDir = getAppCachePath();
            Files.createDirectories(baseDir);
            FileHandler fh = new FileHandler(baseDir.resolve("import_%g.log").toString(), 4194304, 10, true);
            fh.setFormatter(new SimpleFormatter());
            root.addHandler(fh);
            root.setLevel(Level.INFO);
            LOG.info("dwg2odg logging initialized at " + baseDir.toAbsolutePath());
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Failed to initialize logging", e);
        }
    }

    public static Logger logger() { return LOG; }

    public long getTimeoutSeconds() { return timeoutSeconds; }
    /** 0 means the default (half of the JVM's maximum heap). */
    public long getMaxMemoryBytes() { return maxMemoryMb <= 0 ? 0 : maxMemoryMb * 1024L * 1024L; }

    private static long parseLong(String v, long def) {
        if (v == null) return def;
        try { return Long.parseLong(v.trim()); } catch (Exception e) { return def; }
    }

    private static void closeQuietly(InputStream in) {
        if (in != null) try { in.close(); } catch (IOException ignored) { }
    }
}
