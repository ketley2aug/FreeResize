package com.freesize.app;

import android.content.Context;
import android.content.SharedPreferences;

/** Global appearance: panel opacity and accent colour. Validation is pure; load/save use the shared prefs. */
final class Appearance {
    static final int MIN_OPACITY = 85, MAX_OPACITY = 100, DEFAULT_OPACITY = 97;
    static final String KEY_OPACITY = "g.ap.opacity", KEY_ACCENT = "g.ap.accent";
    static final String[] ACCENT_NAMES = {"Blue", "Silver", "Lavender", "Green", "Amber", "Rose"};
    // Restrained, all readable on the dark glass. Index 0 is the original muted blue (default).
    static final int[] ACCENTS = {0xFF8DB8F2, 0xFFD3D8E0, 0xFFB9A6F0, 0xFF8FCFA3, 0xFFE6B565, 0xFFE79AB3};

    static int opacity = DEFAULT_OPACITY;
    static int accentIndex = 0;

    static int clampOpacity(int v) { return Math.max(MIN_OPACITY, Math.min(MAX_OPACITY, v)); }
    static int validAccent(int i) { return i >= 0 && i < ACCENTS.length ? i : 0; }
    static int alpha(int opacityPct) { return Math.round(clampOpacity(opacityPct) * 255f / 100f); }
    static int accent() { return ACCENTS[validAccent(accentIndex)]; }

    /** Applies the alpha to an opaque RGB colour. */
    static int withOpacity(int rgb, int opacityPct) { return (alpha(opacityPct) << 24) | (rgb & 0x00FFFFFF); }

    static void load(Context c) {
        SharedPreferences p = Prefs.get(c);
        opacity = clampOpacity(Prefs.safeInt(p, KEY_OPACITY, DEFAULT_OPACITY));
        accentIndex = validAccent(Prefs.safeInt(p, KEY_ACCENT, 0));
    }

    static void save(Context c) {
        Prefs.get(c).edit().putInt(KEY_OPACITY, opacity).putInt(KEY_ACCENT, accentIndex).apply();
    }

    static void reset(Context c) {
        opacity = DEFAULT_OPACITY;
        accentIndex = 0;
        Prefs.get(c).edit().remove(KEY_OPACITY).remove(KEY_ACCENT).apply();
    }
}
