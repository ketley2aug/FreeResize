package com.freesize.app;

import android.content.Context;
import android.content.SharedPreferences;

/** Shared preference file, defaults and the one-time v1.3 migration. */
final class Prefs {
    static final int VERSION = 13;
    static final int DEFAULT_PERCENT = 75;
    static final int DEFAULT_RATIO_W = 16, DEFAULT_RATIO_H = 9;
    static final int OWN_FOCUS_DEFAULT = 1; // 0 auto, 1 on, 2 off

    static SharedPreferences get(Context c) {
        return c.getSharedPreferences("window", Context.MODE_PRIVATE);
    }

    /** Per-app keys look like "<package>/<class>/w"; global keys never contain a slash. */
    static boolean isPerAppKey(String k) {
        return k.endsWith("/w") || k.endsWith("/h") || k.endsWith("/percent")
                || k.endsWith("/scale") || k.contains("/in.");
    }

    /** Runs once: clears old per-app overrides, applies new global defaults. Never touches other apps' data. */
    static void migrate(Context c) {
        SharedPreferences p = get(c);
        if (p.getInt("g.prefsVersion", 0) >= VERSION) return;
        SharedPreferences.Editor e = p.edit();
        for (String k : p.getAll().keySet()) if (isPerAppKey(k)) e.remove(k);
        e.putInt("ownFocusMode", OWN_FOCUS_DEFAULT);
        e.putInt("g.prefsVersion", VERSION);
        e.commit();
    }

    static void resetSize(Context c, String component) {
        get(c).edit().putInt(component + "/percent", DEFAULT_PERCENT).apply();
    }
}
