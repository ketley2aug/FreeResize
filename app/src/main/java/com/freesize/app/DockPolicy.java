package com.freesize.app;

/** Pure geometry for the workspace dock. All coordinates are content-local pixels. */
final class DockPolicy {
    private DockPolicy() {}

    /** Reveal only around bottom centre: leave the corners and ordinary app area alone. */
    static boolean reveal(float x, float y, int w, int h, int edge, int half) {
        if (w <= 0 || h <= 0 || edge <= 0 || half <= 0) return false;
        return x >= 0 && x < w && y >= Math.max(0, h - edge) && y < h
                && Math.abs(x - w / 2f) <= Math.min(half, w / 3f);
    }

    /** Keep a revealed dock visible while moving from its reveal zone onto the buttons. */
    static boolean inside(float x, float y, int left, int top, int right, int bottom, int slop) {
        return right > left && bottom > top &&
                x >= left - slop && x < right + slop && y >= top - slop && y < bottom + slop;
    }

    static int cycle(int count, int current, int step) {
        if (count <= 0) return -1;
        if (current < 0 || current >= count) return 0;
        return (int) Math.floorMod((long) current + step, (long) count);
    }
}
