package com.freesize.app;

/** Logical placement independent of SurfaceView dimensions and Android input. */
final class WindowPlacement {
    static final int OFF = 0, POSITIONING = 1, ALWAYS = 2;
    static final String[] BORDERS = {"Off", "While positioning", "Always visible"};

    static boolean outlined(int preference, boolean selected, boolean positioning) {
        return preference == ALWAYS || preference == POSITIONING && selected && positioning;
    }

    static float fraction(int origin, int pan, int display, int size) {
        return display <= size ? Position.CENTER :
                Position.clamp01((origin - pan) / (float)(display - size));
    }

    // The nearest clear spot is either the requested coordinate or an obstacle edge
    // on each axis. Search at most 25 pairs, leaving all other windows untouched.
    static void place(Workspace.Box target, Workspace.Box[] boxes, int x, int y, int gap, int margin) {
        int[] xs = new int[2 * boxes.length + 1], ys = new int[xs.length];
        xs[0] = Math.max(x, margin);
        ys[0] = Math.max(y, margin);
        int n = 1;
        for (Workspace.Box other : boxes) {
            if (target == other) continue;
            xs[n] = other.x - gap - target.w;
            ys[n++] = other.y - gap - target.h;
            xs[n] = other.x + other.w + gap;
            ys[n++] = other.y + other.h + gap;
        }
        long best = Long.MAX_VALUE;
        Workspace.Box trial = new Workspace.Box(target.w, target.h);
        for (int i = 0; i < n; i++) {
            candidate: for (int j = 0; j < n; j++) {
                trial.x = xs[i];
                trial.y = ys[j];
                if (trial.x < margin || trial.y < margin) continue;
                for (Workspace.Box other : boxes)
                    if (other != target && trial.near(other, gap)) continue candidate;
                long dx = trial.x - x, dy = trial.y - y;
                long distance = dx * dx + dy * dy;
                if (distance < best) {
                    target.x = trial.x;
                    target.y = trial.y;
                    best = distance;
                }
            }
        }
    }
}
