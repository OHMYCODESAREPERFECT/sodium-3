package dev.bettersodium.core;

import java.util.Locale;

/** GPU strings as reported by the OpenGL driver. Pure data, no Minecraft/GL dependency. */
public record GpuInfo(String vendor, String renderer, String version) {

    public static final GpuInfo UNKNOWN = new GpuInfo("unknown", "unknown", "unknown");

    public GpuInfo {
        vendor = vendor == null ? "unknown" : vendor;
        renderer = renderer == null ? "unknown" : renderer;
        version = version == null ? "unknown" : version;
    }

    public boolean isIntel() {
        return vendor.toLowerCase(Locale.ROOT).contains("intel")
                || renderer.toLowerCase(Locale.ROOT).contains("intel");
    }

    /**
     * Heuristic: Intel UHD / HD / Iris(R) Xe graphics are integrated. Intel Arc is discrete
     * and excluded. Strings vary by driver, so this is a best-effort guess, never a guarantee.
     */
    public boolean isLikelyIntegrated() {
        String r = renderer.toLowerCase(Locale.ROOT);
        if (r.contains("arc")) {
            return false;
        }
        if (isIntel()) {
            return r.contains("uhd") || r.contains("hd graphics") || r.contains("iris") || r.contains("intel(r) graphics");
        }
        return r.contains("radeon(tm) graphics") || r.contains("radeon graphics") || r.contains("vega");
    }
}
