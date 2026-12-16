package com.freesize.app;

/** Drops the second of a mouse-button press and a centre-key press that arrive together. */
final class DupFilter {
    static final long WINDOW_MS = 250;
    private long lastMouse = -1000000, lastKey = -1000000;

    /** True if this key press duplicates a recent mouse press (and should be ignored). */
    boolean keyDown(long t) {
        if (t - lastMouse >= 0 && t - lastMouse <= WINDOW_MS) return true;
        lastKey = t;
        return false;
    }

    /** True if this mouse press duplicates a recent key press. */
    boolean mouseDown(long t) {
        if (t - lastKey >= 0 && t - lastKey <= WINDOW_MS) return true;
        lastMouse = t;
        return false;
    }
}
