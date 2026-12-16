package com.freesize.app;

/**
 * Corner long-press hotspot recogniser. Pure logic. The caller buffers the raw events of a press
 * that starts in the corner and either replays them (click / drag) or drops them (hotspot fired).
 */
final class HotspotGesture {
    static final int IDLE = 0, WATCH = 1, CONSUMED = 2;
    /** Results for move/up. */
    static final int NONE = 0, REPLAY = 1, SWALLOW = 2;

    int state = IDLE;
    private float downX, downY, tolerance;

    /** Rectangle {left, top, right, bottom} of the hotspot inside the content area. */
    static float[] rect(int corner, float size, float left, float top, float right, float bottom) {
        boolean r = corner == Shortcuts.TOP_RIGHT || corner == Shortcuts.BOTTOM_RIGHT;
        boolean b = corner == Shortcuts.BOTTOM_LEFT || corner == Shortcuts.BOTTOM_RIGHT;
        float l = r ? right - size : left, t = b ? bottom - size : top;
        return new float[]{l, t, l + size, t + size};
    }

    static boolean inside(float[] rc, float x, float y) {
        return x >= rc[0] && x < rc[2] && y >= rc[1] && y < rc[3];
    }

    /** A press began. @return true if it is inside the hotspot and recognition starts. */
    boolean down(float x, float y, float[] rc, float tolerance) {
        state = IDLE;
        if (!inside(rc, x, y)) return false;
        state = WATCH;
        downX = x;
        downY = y;
        this.tolerance = tolerance;
        return true;
    }

    /** Pointer moved while pressed. REPLAY means: stop watching, deliver the buffered events normally. */
    int move(float x, float y) {
        if (state == CONSUMED) return SWALLOW;
        if (state != WATCH) return NONE;
        float dx = x - downX, dy = y - downY;
        if (dx * dx + dy * dy > tolerance * tolerance) {
            state = IDLE;
            return REPLAY;
        }
        return NONE;
    }

    /** Hold time elapsed. @return true if the hotspot fires now. */
    boolean timer() {
        if (state != WATCH) return false;
        state = CONSUMED;
        return true;
    }

    /** Release or cancel. */
    int up() {
        int s = state;
        state = IDLE;
        if (s == WATCH) return REPLAY;   // short click: deliver normally
        if (s == CONSUMED) return SWALLOW;
        return NONE;
    }

    void reset() { state = IDLE; }
}
