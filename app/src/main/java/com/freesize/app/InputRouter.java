package com.freesize.app;

import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.SparseBooleanArray;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;

/**
 * Optional input translation (Smart Mouse / Touch Compatibility / D-pad scrolling).
 * Event-driven: no polling, timers only exist during a press or a swipe.
 * In the Native profile with Native D-pad nothing here runs and v1.1 forwarding is untouched.
 */
final class InputRouter implements GestureEngine.Sink, SwipeAnimator.Out {
    private final HostActivity host;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final GestureEngine engine = new GestureEngine(this);
    private final SwipeAnimator swipe = new SwipeAnimator(this);
    private final DupFilter dup = new DupFilter();
    private final SparseBooleanArray suppressedKeys = new SparseBooleanArray();
    private final SparseBooleanArray translatedKeys = new SparseBooleanArray();
    // Reused for every synthetic event to avoid allocation in the input path.
    private final MotionEvent.PointerProperties[] props = {new MotionEvent.PointerProperties()};
    private final MotionEvent.PointerCoords[] coords = {new MotionEvent.PointerCoords()};

    private boolean gestureActive;  // engine owns the current mouse press
    private boolean passthrough;    // current press goes to the app unchanged (secondary button etc.)
    private boolean dropped;        // current press was a duplicate of a key press
    private int mouseDevice;
    private float pointerX = -1, pointerY = -1;
    private long lastScrollT;

    private final Runnable holdTimer = new Runnable() {
        @Override public void run() { engine.timer(SystemClock.uptimeMillis()); }
    };
    private final Runnable frame = new Runnable() {
        @Override public void run() {
            swipe.setBounds(host.displayWidth(), host.displayHeight());
            if (swipe.step(SystemClock.uptimeMillis())) handler.postDelayed(this, 16);
        }
    };

    InputRouter(HostActivity host) { this.host = host; }

    private InputConfig cfg() { return host.config(); }

    /** @return true if the event was handled here and must not be forwarded natively. */
    boolean handlePointer(MotionEvent e) {
        InputConfig c = cfg();
        if (c.profile == InputConfig.NATIVE || !e.isFromSource(InputDevice.SOURCE_MOUSE)) return false;
        boolean touch = c.profile == InputConfig.TOUCH;
        float x = e.getX(), y = e.getY();
        long t = e.getEventTime();
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_HOVER_ENTER:
            case MotionEvent.ACTION_HOVER_MOVE:
            case MotionEvent.ACTION_HOVER_EXIT:
                pointerX = x; pointerY = y; mouseDevice = e.getDeviceId();
                return touch || gestureActive || dropped; // touch apps have no hover
            case MotionEvent.ACTION_SCROLL:
                pointerX = x; pointerY = y;
                if (touch && c.wheelToTouch) {
                    float dist = 0.12f * Math.min(host.displayWidth(), host.displayHeight()) * c.sensPct / 100f;
                    startSwipe(-e.getAxisValue(MotionEvent.AXIS_HSCROLL) * dist,
                            e.getAxisValue(MotionEvent.AXIS_VSCROLL) * dist, x, y);
                    return true;
                }
                return false;
            case MotionEvent.ACTION_DOWN:
                mouseDevice = e.getDeviceId();
                pointerX = x; pointerY = y;
                int b = e.getButtonState();
                if ((b & MotionEvent.BUTTON_PRIMARY) == 0
                        || (b & (MotionEvent.BUTTON_SECONDARY | MotionEvent.BUTTON_TERTIARY)) != 0) {
                    passthrough = true; // real right/middle button: native
                    return false;
                }
                if (dup.mouseDown(t)) {
                    dropped = true;
                    Diag.add("INP  duplicate mouse press ignored (centre key just handled)");
                    return true;
                }
                swipe.cancel(t);
                float d = host.density();
                engine.configure(touch, 12 * d, 24 * d, c.sensPct / 100f);
                engine.press(x, y, t);
                gestureActive = true;
                handler.postDelayed(holdTimer, c.holdMs);
                return true;
            case MotionEvent.ACTION_MOVE:
                if (passthrough) return false;
                if (gestureActive) engine.move(x, y, t);
                return gestureActive || dropped;
            case MotionEvent.ACTION_BUTTON_PRESS:
            case MotionEvent.ACTION_BUTTON_RELEASE:
                return !passthrough;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                handler.removeCallbacks(holdTimer);
                if (passthrough) { passthrough = false; return false; }
                if (dropped) { dropped = false; return true; }
                if (gestureActive) {
                    gestureActive = false;
                    if (e.getActionMasked() == MotionEvent.ACTION_UP) engine.release(x, y, t);
                    else engine.cancel(t);
                    return true;
                }
                return false;
            default:
                return false;
        }
    }

    /** @return true if the key was consumed (translated or suppressed). */
    boolean handleKey(KeyEvent e) {
        InputConfig c = cfg();
        int code = e.getKeyCode();
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        if (suppressedKeys.get(code)) {
            if (!down) suppressedKeys.delete(code);
            return true;
        }
        if (translatedKeys.indexOfKey(code) >= 0) {
            if (!down) { translatedKeys.delete(code); return true; }
            scrollStep(code, translatedKeys.get(code), e.getEventTime());
            return true;
        }
        if (!down) return false;
        if (c.profile != InputConfig.NATIVE && e.getRepeatCount() == 0 && isCentre(e)
                && dup.keyDown(e.getEventTime())) {
            suppressedKeys.put(code, true);
            Diag.add("INP  duplicate centre key ignored (mouse press just handled)");
            return true;
        }
        boolean vertical = code == KeyEvent.KEYCODE_DPAD_UP || code == KeyEvent.KEYCODE_DPAD_DOWN;
        boolean horizontal = code == KeyEvent.KEYCODE_DPAD_LEFT || code == KeyEvent.KEYCODE_DPAD_RIGHT;
        if (!vertical && !horizontal) return false;
        boolean viaTouch;
        if (c.dpad == InputConfig.DPAD_MOUSE) viaTouch = false;
        else if (c.dpad == InputConfig.DPAD_TOUCH) viaTouch = true;
        else if (c.dpad == InputConfig.DPAD_VERTICAL && vertical) viaTouch = c.verticalTouch;
        else return false;
        if (gestureActive) return false;
        translatedKeys.put(code, viaTouch);
        scrollStep(code, viaTouch, e.getEventTime());
        return true;
    }

    private boolean isCentre(KeyEvent e) {
        int k = e.getKeyCode();
        return k == KeyEvent.KEYCODE_DPAD_CENTER
                || (k == KeyEvent.KEYCODE_ENTER && (e.getSource() & InputDevice.SOURCE_DPAD) != 0);
    }

    /** One D-pad press (or repeat): content scrolls in the direction of the arrow. */
    private void scrollStep(int code, boolean viaTouch, long t) {
        float sens = cfg().sensPct / 100f;
        int dirV = code == KeyEvent.KEYCODE_DPAD_UP ? 1 : code == KeyEvent.KEYCODE_DPAD_DOWN ? -1 : 0;
        int dirH = code == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : code == KeyEvent.KEYCODE_DPAD_LEFT ? -1 : 0;
        float cx = host.displayWidth() / 2f, cy = host.displayHeight() / 2f;
        if (viaTouch) {
            float dist = 0.25f * Math.min(host.displayWidth(), host.displayHeight()) * sens;
            // Scroll down = finger moves up.
            startSwipe(-dirH * dist, dirV * dist, cx, cy);
        } else {
            long now = SystemClock.uptimeMillis();
            if (now - lastScrollT < 30) return; // limit repeat rate
            lastScrollT = now;
            boolean known = pointerX >= 0;
            sendScroll(known ? pointerX : cx, known ? pointerY : cy, dirV * 1.5f * sens, dirH * 1.5f * sens, now);
        }
    }

    private void startSwipe(float dx, float dy, float cx, float cy) {
        if (gestureActive) return; // never overlap a real press
        swipe.setBounds(host.displayWidth(), host.displayHeight());
        swipe.add(dx, dy, cx, cy);
        handler.removeCallbacks(frame);
        frame.run();
    }

    /** Ends everything in flight: used on focus loss, menus, display changes and exit. */
    void cancelAll() {
        handler.removeCallbacks(holdTimer);
        handler.removeCallbacks(frame);
        long now = SystemClock.uptimeMillis();
        if (gestureActive) engine.cancel(now);
        swipe.cancel(now);
        gestureActive = passthrough = dropped = false;
        suppressedKeys.clear();
        translatedKeys.clear();
    }

    // ---- GestureEngine.Sink / SwipeAnimator.Out: build and inject events ----

    @Override public void primaryDown(float x, float y, long downTime, long t) {
        mouse(MotionEvent.ACTION_DOWN, x, y, downTime, t, MotionEvent.BUTTON_PRIMARY, 0);
        mouse(MotionEvent.ACTION_BUTTON_PRESS, x, y, downTime, t, MotionEvent.BUTTON_PRIMARY, MotionEvent.BUTTON_PRIMARY);
    }

    @Override public void primaryDrag(float x, float y, long downTime, long t) {
        mouse(MotionEvent.ACTION_MOVE, x, y, downTime, t, MotionEvent.BUTTON_PRIMARY, 0);
    }

    @Override public void primaryUp(float x, float y, long downTime, long t) {
        mouse(MotionEvent.ACTION_BUTTON_RELEASE, x, y, downTime, t, 0, MotionEvent.BUTTON_PRIMARY);
        mouse(MotionEvent.ACTION_UP, x, y, downTime, t, 0, 0);
    }

    @Override public void secondaryClick(float x, float y, long t) {
        mouse(MotionEvent.ACTION_DOWN, x, y, t, t, MotionEvent.BUTTON_SECONDARY, 0);
        mouse(MotionEvent.ACTION_BUTTON_PRESS, x, y, t, t, MotionEvent.BUTTON_SECONDARY, MotionEvent.BUTTON_SECONDARY);
        mouse(MotionEvent.ACTION_BUTTON_RELEASE, x, y, t, t, 0, MotionEvent.BUTTON_SECONDARY);
        mouse(MotionEvent.ACTION_UP, x, y, t, t, 0, 0);
    }

    @Override public void scroll(float x, float y, float v, float h, long t) {
        sendScroll(x, y, v, h, t);
    }

    private void sendScroll(float x, float y, float v, float h, long t) {
        props[0].clear();
        props[0].id = 0;
        props[0].toolType = MotionEvent.TOOL_TYPE_MOUSE;
        coords[0].clear();
        coords[0].x = x;
        coords[0].y = y;
        coords[0].setAxisValue(MotionEvent.AXIS_VSCROLL, v);
        coords[0].setAxisValue(MotionEvent.AXIS_HSCROLL, h);
        send(MotionEvent.ACTION_SCROLL, t, t, 0, mouseDevice, InputDevice.SOURCE_MOUSE, 0);
    }

    private void mouse(int action, float x, float y, long downTime, long t, int buttons, int actionButton) {
        props[0].clear();
        props[0].id = 0;
        props[0].toolType = MotionEvent.TOOL_TYPE_MOUSE;
        coords[0].clear();
        coords[0].x = x;
        coords[0].y = y;
        coords[0].pressure = buttons != 0 ? 1f : 0f;
        send(action, downTime, t, buttons, mouseDevice, InputDevice.SOURCE_MOUSE, actionButton);
    }

    @Override public void touch(int action, float x, float y, long downTime, long t) {
        props[0].clear();
        props[0].id = 0;
        props[0].toolType = MotionEvent.TOOL_TYPE_FINGER;
        coords[0].clear();
        coords[0].x = x;
        coords[0].y = y;
        coords[0].pressure = action == GestureEngine.UP || action == GestureEngine.CANCEL ? 0f : 1f;
        coords[0].size = 1f;
        send(action, downTime, t, 0, 0, InputDevice.SOURCE_TOUCHSCREEN, 0);
    }

    private void send(int action, long downTime, long t, int buttons, int device, int source, int actionButton) {
        MotionEvent ev = MotionEvent.obtain(downTime, t, action, 1, props, coords, 0, buttons,
                1f, 1f, device, 0, source, 0);
        host.inject(ev, actionButton);
        ev.recycle();
    }
}
