package com.freesize.app;

/**
 * Classifies one pointer press into click / drag / right-click / scroll (Smart Mouse) or
 * tap / long-press / drag / swipe (Touch Compatibility). No Android classes, so it is
 * unit-tested on a PC. All times are milliseconds on one clock.
 */
final class GestureEngine {
    static final int DOWN = 0, UP = 1, MOVE = 2, CANCEL = 3; // same values as MotionEvent actions
    private static final int IDLE = 0, PRESSED = 1, DRAG = 2, HELD = 3, SCROLL = 4;

    interface Sink {
        void primaryDown(float x, float y, long downTime, long t);
        void primaryDrag(float x, float y, long downTime, long t);
        void primaryUp(float x, float y, long downTime, long t);
        void secondaryClick(float x, float y, long t);
        void scroll(float x, float y, float v, float h, long t);
        void touch(int action, float x, float y, long downTime, long t);
    }

    private final Sink sink;
    private boolean touchMode;
    private float slop = 24, pxPerNotch = 48, sens = 1f;
    private int state = IDLE;
    private float downX, downY, lastX, lastY, accX, accY;
    private long downT, touchDownT;

    GestureEngine(Sink sink) { this.sink = sink; }

    void configure(boolean touchMode, float slop, float pxPerNotch, float sens) {
        this.touchMode = touchMode;
        this.slop = slop;
        this.pxPerNotch = pxPerNotch;
        this.sens = sens;
    }

    boolean active() { return state != IDLE; }

    void press(float x, float y, long t) {
        if (state != IDLE) cancel(t);
        state = PRESSED;
        downX = lastX = x;
        downY = lastY = y;
        downT = touchDownT = t;
        // Touch: contact starts immediately so taps and the app's own long-press work normally.
        if (touchMode) sink.touch(DOWN, x, y, t, t);
        // Mouse: nothing is sent yet; the press may turn out to be hold-to-scroll.
    }

    void move(float x, float y, long t) {
        lastX = x;
        lastY = y;
        switch (state) {
            case PRESSED:
                if (far(x, y)) {
                    state = DRAG;
                    if (touchMode) {
                        sink.touch(MOVE, x, y, touchDownT, t);
                    } else {
                        // Drag starts at the original press position.
                        sink.primaryDown(downX, downY, downT, downT);
                        sink.primaryDrag(x, y, downT, t);
                    }
                }
                break;
            case DRAG:
                if (touchMode) sink.touch(MOVE, x, y, touchDownT, t);
                else sink.primaryDrag(x, y, downT, t);
                break;
            case HELD:
                if (far(x, y)) {
                    state = SCROLL;
                    accX = accY = 0;
                    if (touchMode) {
                        // End the long-press and start a fresh swipe from the press position.
                        sink.touch(CANCEL, downX, downY, touchDownT, t);
                        touchDownT = t;
                        sink.touch(DOWN, downX, downY, t, t);
                        sink.touch(MOVE, x, y, t, t);
                    } else {
                        lastX = downX;
                        lastY = downY;
                        scrollStep(x, y, t);
                    }
                }
                break;
            case SCROLL:
                if (touchMode) sink.touch(MOVE, x, y, touchDownT, t);
                else scrollStep(x, y, t);
                break;
            default:
                break;
        }
    }

    /** Called when the hold threshold elapses. */
    void timer(long t) {
        if (state == PRESSED) state = HELD;
    }

    void release(float x, float y, long t) {
        switch (state) {
            case PRESSED:
                if (touchMode) {
                    sink.touch(UP, downX, downY, touchDownT, t);
                } else {
                    sink.primaryDown(downX, downY, downT, downT);
                    sink.primaryUp(downX, downY, downT, t);
                }
                break;
            case DRAG:
                if (touchMode) sink.touch(UP, x, y, touchDownT, t);
                else sink.primaryUp(x, y, downT, t);
                break;
            case HELD:
                if (touchMode) sink.touch(UP, downX, downY, touchDownT, t);
                else sink.secondaryClick(downX, downY, t);
                break;
            case SCROLL:
                if (touchMode) sink.touch(UP, x, y, touchDownT, t);
                break;
            default:
                break;
        }
        state = IDLE;
    }

    /** Ends any gesture without a user action; never leaves a button or pointer down. */
    void cancel(long t) {
        switch (state) {
            case PRESSED:
            case HELD:
            case SCROLL:
                if (touchMode) sink.touch(CANCEL, lastX, lastY, touchDownT, t);
                break;
            case DRAG:
                if (touchMode) sink.touch(CANCEL, lastX, lastY, touchDownT, t);
                else sink.primaryUp(lastX, lastY, downT, t);
                break;
            default:
                break;
        }
        state = IDLE;
    }

    private boolean far(float x, float y) {
        float dx = x - downX, dy = y - downY;
        return dx * dx + dy * dy > slop * slop;
    }

    /** Pointer moving up scrolls content down, like dragging a page. */
    private void scrollStep(float x, float y, long t) {
        accX += x - lastX;
        accY += y - lastY;
        lastX = x;
        lastY = y;
        if (Math.max(Math.abs(accX), Math.abs(accY)) < 4) return;
        if (Math.abs(accY) >= Math.abs(accX)) {
            sink.scroll(x, y, accY / pxPerNotch * sens, 0, t);
        } else {
            sink.scroll(x, y, 0, -accX / pxPerNotch * sens, t);
        }
        accX = accY = 0;
    }
}
