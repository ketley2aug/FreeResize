package com.freesize.app;

import android.content.SharedPreferences;

/** Per-app input settings. Defaults keep the hardware-validated v1.1 behaviour. */
final class InputConfig {
    static final int NATIVE = 0, SMART = 1, TOUCH = 2;
    static final int DPAD_NATIVE = 0, DPAD_MOUSE = 1, DPAD_TOUCH = 2, DPAD_VERTICAL = 3;

    int profile = NATIVE;
    int dpad = DPAD_NATIVE;
    boolean verticalTouch;   // vertical-only mode: false = mouse scroll, true = touch swipe
    boolean wheelToTouch = true;
    int sensPct = 100;       // 25..300
    int holdMs = 450;        // Smart Mouse / Touch hold threshold, 250..1000
    int backMs = 500;        // Back long-press threshold, 300..1500

    void reset() {
        profile = NATIVE; dpad = DPAD_NATIVE; verticalTouch = false; wheelToTouch = true;
        sensPct = 100; holdMs = 450; backMs = 500;
    }

    void load(SharedPreferences p, String app) {
        String k = app + "/in.";
        profile = p.getInt(k + "profile", NATIVE);
        dpad = p.getInt(k + "dpad", DPAD_NATIVE);
        verticalTouch = p.getBoolean(k + "vtouch", false);
        wheelToTouch = p.getBoolean(k + "wheel", true);
        sensPct = p.getInt(k + "sens", 100);
        holdMs = p.getInt(k + "hold", 450);
        backMs = p.getInt(k + "back", 500);
    }

    void save(SharedPreferences p, String app) {
        String k = app + "/in.";
        p.edit().putInt(k + "profile", profile).putInt(k + "dpad", dpad)
                .putBoolean(k + "vtouch", verticalTouch).putBoolean(k + "wheel", wheelToTouch)
                .putInt(k + "sens", sensPct).putInt(k + "hold", holdMs).putInt(k + "back", backMs)
                .apply();
    }
}
