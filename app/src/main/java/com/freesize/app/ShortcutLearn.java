package com.freesize.app;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;

/**
 * Temporary learning / test session for the remote-button shortcut. Only active between
 * "Assign" or "Test" and its end (timeout, cancel, result); there is no background monitoring.
 */
final class ShortcutLearn {
    static final int IDLE = 0, LEARNING = 1, DETECTED = 2, REJECTED = 3, TESTING = 4, TEST_OK = 5, TEST_FAIL = 6;
    static final int LEARN_MS = 15000, TEST_MS = 10000;

    interface Listener { void onLearnState(); }

    static int state = IDLE;
    static String message = "";
    private static Listener listener;
    private static Runnable onTestTimeout;
    private static final Handler HANDLER = new Handler(Looper.getMainLooper());
    private static final Runnable TIMEOUT = new Runnable() {
        @Override public void run() { timedOut(); }
    };
    // Detected-but-unsaved assignment
    private static String pKind = Shortcuts.NONE, pDesc = "", pDevName = "", pDescriptor = "";
    private static int pCode, pScan, pVendor, pProduct, pMask;

    static boolean active() { return state == LEARNING || state == TESTING; }

    static void startLearn(Listener l) {
        begin(LEARNING, l, LEARN_MS);
        message = "Press the remote button you want to use (15 s).";
        Diag.add("SC   learn started");
        changed();
    }

    static void startTest(Listener l, Runnable failure) {
        begin(TESTING, l, TEST_MS);
        onTestTimeout = failure;
        message = "Press the assigned button now (10 s).";
        Diag.add("SC   test started");
        changed();
    }

    private static void begin(int s, Listener l, int ms) {
        HANDLER.removeCallbacks(TIMEOUT);
        listener = l;
        state = s;
        HANDLER.postDelayed(TIMEOUT, ms);
    }

    static void cancel() {
        HANDLER.removeCallbacks(TIMEOUT);
        if (state != IDLE) Diag.add("SC   session cancelled");
        state = IDLE;
        message = "";
        changed();
    }

    private static void timedOut() {
        if (state == LEARNING) {
            state = IDLE;
            message = "Timed out. Nothing was detected. Android or the firmware may handle that button itself; try another.";
            Diag.add("SC   learn timed out, no event received");
        } else if (state == TESTING) {
            state = TEST_FAIL;
            message = "Not received by FreeSize. Android or the firmware may route this button elsewhere. Try another button.";
            Diag.add("SC   test failed: assigned button not received");
            if (onTestTimeout != null) onTestTimeout.run(); // host captures focus state for diagnosis
        }
        changed();
    }

    /** Called first for every key event. @return true if the event was consumed by a session. */
    static boolean onKey(KeyEvent e) {
        if (state != LEARNING && state != TESTING) return false;
        boolean down = e.getAction() == KeyEvent.ACTION_DOWN;
        InputDevice d = e.getDevice();
        if (state == TESTING) {
            if (!Shortcuts.matchesKey(e)) return false;
            if (down && e.getRepeatCount() == 0) {
                HANDLER.removeCallbacks(TIMEOUT);
                state = TEST_OK;
                message = "Received: " + Shortcuts.describeKey(e) + ". The shortcut works here.";
                Diag.add("SC   test ok " + Shortcuts.describeKey(e));
                changed();
            }
            return true;
        }
        if (down && e.getRepeatCount() == 0) {
            Diag.add("SC   learn key " + Shortcuts.describeKey(e) + " dev=" + (d == null ? "unavailable" : d.getName())
                    + " src=0x" + Integer.toHexString(e.getSource()));
            String reason = Shortcuts.reservedReason(e);
            HANDLER.removeCallbacks(TIMEOUT);
            if (reason != null) {
                state = REJECTED;
                message = reason + " Choose another button.";
            } else {
                pKind = Shortcuts.KEY;
                pCode = e.getKeyCode();
                pScan = e.getScanCode();
                pDesc = Shortcuts.describeKey(e);
                pMask = 0;
                try {
                    pDevName = d == null ? "" : d.getName();
                    pDescriptor = d == null ? "" : d.getDescriptor();
                    pVendor = d == null ? 0 : d.getVendorId();
                    pProduct = d == null ? 0 : d.getProductId();
                } catch (Throwable t) {
                    pDevName = pDescriptor = "";
                    pVendor = pProduct = 0;
                }
                state = DETECTED;
                message = "Detected " + pDesc + (pDevName.isEmpty() ? "" : " from " + pDevName) + ".";
            }
            changed();
        }
        return true; // swallow the whole press while learning
    }

    /** Mouse buttons other than primary/secondary may be assigned. */
    static void onMotion(MotionEvent e) {
        int a = e.getActionMasked();
        if (a != MotionEvent.ACTION_DOWN && a != MotionEvent.ACTION_BUTTON_PRESS) return;
        int extra = e.getButtonState() & ~(MotionEvent.BUTTON_PRIMARY | MotionEvent.BUTTON_SECONDARY);
        if (extra == 0) return;
        int mask = Integer.lowestOneBit(extra);
        if (state == TESTING && Shortcuts.mouseAssigned() && mask == Shortcuts.mouseMask) {
            HANDLER.removeCallbacks(TIMEOUT);
            state = TEST_OK;
            message = "Received: " + Shortcuts.describeMouse(mask) + ". The shortcut works here.";
            Diag.add("SC   test ok mouse mask=0x" + Integer.toHexString(mask));
            changed();
        } else if (state == LEARNING) {
            HANDLER.removeCallbacks(TIMEOUT);
            InputDevice d = e.getDevice();
            pKind = Shortcuts.MOUSE;
            pMask = mask;
            pCode = pScan = pVendor = pProduct = 0;
            pDesc = Shortcuts.describeMouse(mask);
            pDevName = d == null ? "" : d.getName();
            pDescriptor = "";
            state = DETECTED;
            message = "Detected " + pDesc + ".";
            Diag.add("SC   learn mouse button mask=0x" + Integer.toHexString(mask));
            changed();
        }
    }

    static void confirm(Context c) {
        if (state != DETECTED) return;
        Shortcuts.kind = pKind;
        Shortcuts.keyCode = pCode;
        Shortcuts.scanCode = pScan;
        Shortcuts.description = pDesc;
        Shortcuts.deviceName = pDevName;
        Shortcuts.descriptor = pDescriptor;
        Shortcuts.vendor = pVendor;
        Shortcuts.product = pProduct;
        Shortcuts.mouseMask = pMask;
        Shortcuts.remoteEnabled = true;
        Shortcuts.saveRemote(c);
        Diag.add("SC   saved " + pDesc);
        state = IDLE;
        message = "Saved: " + pDesc + ". Not hardware-verified until you press Test.";
        changed();
    }

    private static void changed() {
        if (listener != null) listener.onLearnState();
    }

    static void detach(Listener l) {
        if (listener == l) {
            HANDLER.removeCallbacks(TIMEOUT);
            if (active()) state = IDLE;
            listener = null;
        }
    }
}
