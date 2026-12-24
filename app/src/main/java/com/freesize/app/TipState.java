package com.freesize.app;

/** Stable, compact bit mask. Disabling tips gates every present or future automatic hint. */
final class TipState {
    static final int WINDOW = 1, WORKSPACE = 2;
    private TipState() {}
    static int next(boolean disabled, int shown, int windows) {
        if (disabled || windows < 1) return 0;
        if ((shown & WINDOW) == 0) return WINDOW;
        if (windows > 1 && (shown & WORKSPACE) == 0) return WORKSPACE;
        return 0;
    }
    static int shown(int mask, int tip) { return mask | tip; }
}
