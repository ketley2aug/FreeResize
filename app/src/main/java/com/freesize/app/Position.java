package com.freesize.app;

/**
 * Window placement inside the available content area, free of Android classes (unit-tested on a PC).
 * A position is two normalised fractions of the FREE space (available minus window): 0 = left/top edge,
 * 0.5 = centred, 1 = right/bottom edge. Because it is a fraction of free space, a saved position stays
 * valid after any size or ratio change, never leaves the display, and a fully occupied axis simply ignores it.
 */
final class Position {
    static final float CENTER = 0.5f;
    static final String[] PRESET_NAMES = {
            "Top Left", "Top Center", "Top Right",
            "Middle Left", "Center", "Middle Right",
            "Bottom Left", "Bottom Center", "Bottom Right"};

    static float clamp01(float v) { return v < 0f ? 0f : (v > 1f ? 1f : v); }

    /** Preset index 0..8 (row-major) to normalised x. */
    static float presetX(int preset) { return (preset % 3) * 0.5f; }
    static float presetY(int preset) { return (preset / 3) * 0.5f; }

    /** Preset index matching the position, or -1 when it is a custom position. */
    static int presetOf(float nx, float ny) {
        int cx = snap(nx), cy = snap(ny);
        return cx < 0 || cy < 0 ? -1 : cy * 3 + cx;
    }

    private static int snap(float v) {
        for (int i = 0; i < 3; i++) if (Math.abs(v - i * 0.5f) < 0.005f) return i;
        return -1;
    }

    /** Top-left corner of the window inside the content area; always inside [0, avail - size]. */
    static int[] origin(int availW, int availH, int w, int h, float nx, float ny) {
        return new int[]{axis(availW, w, nx), axis(availH, h, ny)};
    }

    private static int axis(int avail, int size, float n) {
        int free = Math.max(0, avail - size);
        int v = Math.round(free * clamp01(n));
        return Math.max(0, Math.min(free, v));
    }

    /** True if the window lies completely inside the available area. */
    static boolean inside(int availW, int availH, int x, int y, int w, int h) {
        return x >= 0 && y >= 0 && x + w <= availW && y + h <= availH;
    }

    /** Content-area point (relative to the area origin) to hosted-window coordinates; NaN outside. */
    static float[] toWindow(float sx, float sy, int x, int y, int w, int h) {
        float wx = sx - x, wy = sy - y;
        if (wx < 0 || wy < 0 || wx >= w || wy >= h) return new float[]{Float.NaN, Float.NaN};
        return new float[]{wx, wy};
    }

    static float[] toScreen(float wx, float wy, int x, int y) { return new float[]{wx + x, wy + y}; }

    /** Normalised position a pointer at (px,py) inside a preview of the display would select for a window of fraction fw x fh. */
    static float[] fromPreview(float px, float py, float previewW, float previewH, float fw, float fh) {
        float freeW = previewW * (1f - fw), freeH = previewH * (1f - fh);
        float cx = freeW <= 0 ? CENTER : clamp01((px - previewW * fw / 2f) / freeW);
        float cy = freeH <= 0 ? CENTER : clamp01((py - previewH * fh / 2f) / freeH);
        return new float[]{cx, cy};
    }
}
