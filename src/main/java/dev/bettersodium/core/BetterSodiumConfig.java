package dev.bettersodium.core;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

/** Versioned, validated config stored as a plain .properties file (no extra dependencies). */
public final class BetterSodiumConfig {

    public static final int CURRENT_VERSION = 1;

    public enum LowEndSetting { AUTO, ON, OFF }

    public int configVersion = CURRENT_VERSION;
    public LowEndSetting lowEndMode = LowEndSetting.AUTO;
    /** 0 = automatic. */
    public int meshingThreadsOverride = 0;
    public boolean writeReport = true;
    /** Particle visibility: true = shown (vanilla behavior). */
    public boolean showExplosion = true;
    public boolean showExplosionEmitter = true;

    /** Loads the config; never throws. Invalid or missing values fall back to defaults. */
    public static BetterSodiumConfig load(Path file) {
        BetterSodiumConfig cfg = new BetterSodiumConfig();
        if (file == null || !Files.isRegularFile(file)) return cfg;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            p.load(in);
        } catch (IOException | IllegalArgumentException e) {
            return cfg;
        }
        String mode = p.getProperty("lowEndMode", "AUTO").trim().toUpperCase(Locale.ROOT);
        try {
            cfg.lowEndMode = LowEndSetting.valueOf(mode);
        } catch (IllegalArgumentException e) {
            cfg.lowEndMode = LowEndSetting.AUTO;
        }
        cfg.meshingThreadsOverride = clamp(parseInt(p.getProperty("meshingThreadsOverride"), 0), 0, 64);
        cfg.writeReport = !"false".equalsIgnoreCase(p.getProperty("writeReport", "true").trim());
        cfg.showExplosion = !"false".equalsIgnoreCase(p.getProperty("showExplosion", "true").trim());
        cfg.showExplosionEmitter = !"false".equalsIgnoreCase(p.getProperty("showExplosionEmitter", "true").trim());
        return cfg;
    }

    public void save(Path file) throws IOException {
        Properties p = new Properties();
        p.setProperty("configVersion", Integer.toString(CURRENT_VERSION));
        p.setProperty("lowEndMode", lowEndMode.name());
        p.setProperty("meshingThreadsOverride", Integer.toString(meshingThreadsOverride));
        p.setProperty("writeReport", Boolean.toString(writeReport));
        p.setProperty("showExplosion", Boolean.toString(showExplosion));
        p.setProperty("showExplosionEmitter", Boolean.toString(showExplosionEmitter));
        if (file.getParent() != null) Files.createDirectories(file.getParent());
        try (OutputStream out = Files.newOutputStream(file)) {
            p.store(out, "Better Sodium config. lowEndMode: AUTO|ON|OFF. meshingThreadsOverride: 0 = automatic.");
        }
    }

    private static int parseInt(String s, int def) {
        if (s == null) return def;
        try { return Integer.parseInt(s.trim()); } catch (NumberFormatException e) { return def; }
    }

    private static int clamp(int v, int lo, int hi) { return Math.max(lo, Math.min(hi, v)); }
}
