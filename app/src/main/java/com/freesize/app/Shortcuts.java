package com.freesize.app;

import android.content.Context;
import android.content.SharedPreferences;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;

/** Global menu shortcut settings: one assignable remote button and the corner hotspot. Cached in memory. */
final class Shortcuts {
    static final int TOP_LEFT = 0, TOP_RIGHT = 1, BOTTOM_LEFT = 2, BOTTOM_RIGHT = 3;
    static final String NONE = "none", KEY = "key", MOUSE = "mouse";

    static boolean remoteEnabled;
    static String kind = NONE, description = "", deviceName = "", descriptor = "";
    static int keyCode, scanCode, vendor, product, mouseMask;
    static final boolean DEFAULT_HOTSPOT = true;
    static final int DEFAULT_CORNER = BOTTOM_LEFT;
    static boolean hotspotOn = DEFAULT_HOTSPOT;
    static int corner = DEFAULT_CORNER, sizeDp = 48, holdMs = 800;

    static void load(Context c) {
        SharedPreferences p = Prefs.get(c);
        remoteEnabled = p.getBoolean("g.sc.enabled", true);
        kind = p.getString("g.sc.kind", NONE);
        keyCode = p.getInt("g.sc.code", 0);
        scanCode = p.getInt("g.sc.scan", 0);
        description = p.getString("g.sc.desc", "");
        deviceName = p.getString("g.sc.devname", "");
        descriptor = p.getString("g.sc.descriptor", "");
        vendor = p.getInt("g.sc.vendor", 0);
        product = p.getInt("g.sc.product", 0);
        mouseMask = p.getInt("g.sc.mask", 0);
        hotspotOn = p.getBoolean("g.hs.on", DEFAULT_HOTSPOT);
        corner = p.getInt("g.hs.corner", DEFAULT_CORNER);
        sizeDp = p.getInt("g.hs.dp", 48);
        holdMs = p.getInt("g.hs.ms", 800);
    }

    static void saveHotspot(Context c) {
        Prefs.get(c).edit().putBoolean("g.hs.on", hotspotOn).putInt("g.hs.corner", corner)
                .putInt("g.hs.dp", sizeDp).putInt("g.hs.ms", holdMs).apply();
    }

    static void saveRemote(Context c) {
        Prefs.get(c).edit().putBoolean("g.sc.enabled", remoteEnabled).putString("g.sc.kind", kind)
                .putInt("g.sc.code", keyCode).putInt("g.sc.scan", scanCode).putString("g.sc.desc", description)
                .putString("g.sc.devname", deviceName).putString("g.sc.descriptor", descriptor)
                .putInt("g.sc.vendor", vendor).putInt("g.sc.product", product).putInt("g.sc.mask", mouseMask)
                .apply();
    }

    static void clearRemote(Context c) {
        kind = NONE; keyCode = scanCode = vendor = product = mouseMask = 0;
        description = deviceName = descriptor = "";
        saveRemote(c);
    }

    /** True if some shortcut other than the black-area long press is switched on. */
    static boolean anyEnabled() { return hotspotOn || (remoteEnabled && !NONE.equals(kind)); }

    static boolean keyAssigned() { return remoteEnabled && KEY.equals(kind); }

    static boolean mouseAssigned() { return remoteEnabled && MOUSE.equals(kind); }

    static boolean matchesKey(KeyEvent e) {
        if (!keyAssigned() || e.getKeyCode() != keyCode) return false;
        if (scanCode != 0 && e.getScanCode() != scanCode) return false;
        try {
            if (descriptor.isEmpty()) return true;
            InputDevice d = e.getDevice();
            if (d == null) return true; // cannot verify; keycode and scancode already match
            return descriptor.equals(d.getDescriptor())
                    || (vendor != 0 && d.getVendorId() == vendor && d.getProductId() == product
                    && deviceName.equals(d.getName()));
        } catch (Throwable t) {
            return true;
        }
    }

    /** Why a key cannot be assigned, or null if it can. */
    static String reservedReason(KeyEvent e) {
        switch (e.getKeyCode()) {
            case KeyEvent.KEYCODE_BACK: case KeyEvent.KEYCODE_HOME: case KeyEvent.KEYCODE_APP_SWITCH:
            case KeyEvent.KEYCODE_POWER: case KeyEvent.KEYCODE_DPAD_UP: case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_DPAD_LEFT: case KeyEvent.KEYCODE_DPAD_RIGHT: case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER: case KeyEvent.KEYCODE_NUMPAD_ENTER:
                return KeyEvent.keyCodeToString(e.getKeyCode()) + " is a protected button.";
            default:
                return e.isPrintingKey() ? "Typing keys cannot be used." : null;
        }
    }

    static String describeKey(KeyEvent e) {
        return KeyEvent.keyCodeToString(e.getKeyCode()) + " (code " + e.getKeyCode() + ", scan " + e.getScanCode() + ")";
    }

    static String describeMouse(int mask) {
        switch (mask) {
            case MotionEvent.BUTTON_TERTIARY: return "Mouse middle button";
            case MotionEvent.BUTTON_BACK: return "Mouse back button";
            case MotionEvent.BUTTON_FORWARD: return "Mouse forward button";
            default: return "Mouse button 0x" + Integer.toHexString(mask);
        }
    }

    static String assignedSummary() {
        if (NONE.equals(kind)) return "No button assigned";
        String dev = deviceName.isEmpty() ? "" : " from " + deviceName;
        return description + dev + (remoteEnabled ? "" : " (disabled)");
    }
}
