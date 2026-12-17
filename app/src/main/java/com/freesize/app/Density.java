package com.freesize.app;

/**
 * Virtual-display density. Reference: 100% = the physical display's own density (what the system uses for
 * normal apps). Larger density makes the hosted app's text and controls larger; smaller makes them smaller.
 * Pure Java.
 */
final class Density {
    static final int AUTO = 0;      // v1.4 "Scale text and icons" ON: density follows the window size
    static final int ORIGINAL = 1;  // v1.4 "Scale text and icons" OFF: density = display density
    static final int CUSTOM = 2;    // user value, 50..150% of the display density
    static final int MIN_PCT = 50, MAX_PCT = 150, DEFAULT_PCT = 100;
    static final int MIN_DPI = 72, MAX_DPI = 640;

    static int clampPct(int v) { return Math.max(MIN_PCT, Math.min(MAX_PCT, v)); }
    static int validMode(int m) { return m == ORIGINAL || m == CUSTOM ? m : AUTO; }

    /** v1.4 compatibility: Scale ON -> Automatic, OFF -> Original. */
    static int fromLegacy(boolean scaleContent) { return scaleContent ? AUTO : ORIGINAL; }

    static int dpi(int screenDpi, int windowPercent, int mode, int customPct) {
        int base = Math.max(1, screenDpi);
        switch (validMode(mode)) {
            case ORIGINAL:
                return Sizing.density(base, windowPercent, false);
            case CUSTOM: {
                long d = Math.round(base * (double) clampPct(customPct) / 100.0);
                return (int) Math.max(MIN_DPI, Math.min(MAX_DPI, d));
            }
            default:
                return Sizing.density(base, windowPercent, true);
        }
    }

    static String modeName(int mode) {
        switch (validMode(mode)) {
            case ORIGINAL: return "Original";
            case CUSTOM: return "Custom";
            default: return "Automatic";
        }
    }
}
