package com.freesize.app;

/**
 * Turns "scroll by this much" requests into one bounded touch swipe, advanced frame by frame.
 * Requests that arrive during a swipe extend it (capped), so swipes never overlap and the
 * queue cannot grow. Touch points always stay inside the display. Android-free for testing.
 */
final class SwipeAnimator {
    interface Out { void touch(int action, float x, float y, long downTime, long t); }

    private static final float SPEED = 2.2f; // finger travel in px per ms
    private final Out out;
    private float w = 1080, h = 1920;
    private float pendX, pendY, x, y, anchorX, anchorY;
    private boolean active;
    private long downT, lastT;

    SwipeAnimator(Out out) { this.out = out; }

    void setBounds(float w, float h) { this.w = Math.max(w, 1); this.h = Math.max(h, 1); }

    boolean active() { return active; }

    /** dx, dy: how far the finger should travel. cx, cy: where the swipe is centred. */
    void add(float dx, float dy, float cx, float cy) {
        pendX = clamp(pendX + dx, -w * 1.5f, w * 1.5f);
        pendY = clamp(pendY + dy, -h * 1.5f, h * 1.5f);
        if (!active) { anchorX = cx; anchorY = cy; }
    }

    /** Advances one frame; returns true while more frames are needed. */
    boolean step(long now) {
        float mx = w * 0.08f, my = h * 0.08f;
        if (!active) {
            if (Math.abs(pendX) < 1 && Math.abs(pendY) < 1) { pendX = pendY = 0; return false; }
            x = clamp(anchorX - pendX / 2, mx, w - mx);
            y = clamp(anchorY - pendY / 2, my, h - my);
            active = true;
            downT = lastT = now;
            out.touch(GestureEngine.DOWN, x, y, downT, now);
            return true;
        }
        float dt = clamp(now - lastT, 8, 32);
        lastT = now;
        float len = (float) Math.hypot(pendX, pendY);
        if (len < 0.5f) {
            out.touch(GestureEngine.UP, x, y, downT, now);
            active = false;
            pendX = pendY = 0;
            return false;
        }
        float k = Math.min(1f, SPEED * dt / len);
        float nx = x + pendX * k, ny = y + pendY * k;
        float cx = clamp(nx, mx, w - mx), cy = clamp(ny, my, h - my);
        pendX -= cx - x;
        pendY -= cy - y;
        x = cx;
        y = cy;
        out.touch(GestureEngine.MOVE, x, y, downT, now);
        if (cx != nx || cy != ny) { // reached the edge: lift, then continue from the anchor
            out.touch(GestureEngine.UP, x, y, downT, now);
            active = false;
            if (Math.hypot(pendX, pendY) < 1) { pendX = pendY = 0; return false; }
        }
        return true;
    }

    void cancel(long now) {
        if (active) out.touch(GestureEngine.CANCEL, x, y, downT, now);
        active = false;
        pendX = pendY = 0;
    }

    private static float clamp(float v, float lo, float hi) { return Math.max(lo, Math.min(hi, v)); }
}
