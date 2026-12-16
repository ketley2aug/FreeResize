package com.freesize.app;

import android.content.Context;
import android.content.SharedPreferences;

/** Shared preference file, defaults and the one-time v1.3 migration. */
final class Prefs {
    static final int VERSION = 13; // migration version: v1.4 deliberately does NOT migrate again
    static final int DEFAULT_PERCENT = 75;
    static final int DEFAULT_RATIO_W = 16, DEFAULT_RATIO_H = 9;
    static final int OWN_FOCUS_DEFAULT = 1; // 0 auto, 1 on, 2 off

    static SharedPreferences get(Context c) {
        return c.getSharedPreferences("window", Context.MODE_PRIVATE);
    }

    /** Per-app keys look like "<package>/<class>/w"; global keys never contain a slash. */
    static boolean isPerAppKey(String k) {
        return k.endsWith("/w") || k.endsWith("/h") || k.endsWith("/percent")
                || k.endsWith("/scale") || k.contains("/in.") || k.endsWith("/px") || k.endsWith("/py");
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

    /** Keys holding a saved window size (percent). Aspect ratio, scale, input and position keys are never included. */
    static java.util.List<String> sizeKeys(java.util.Collection<String> keys) {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String k : keys) if (k.endsWith("/percent")) out.add(k);
        return out;
    }

    /** Window-size-only reset for every configured app. Returns how many apps were reset. */
    static int resetAllSizes(Context c) {
        SharedPreferences p = get(c);
        SharedPreferences.Editor e = p.edit();
        java.util.List<String> keys = sizeKeys(p.getAll().keySet());
        for (String k : keys) e.putInt(k, DEFAULT_PERCENT);
        e.commit();
        return keys.size();
    }

    static float getPos(SharedPreferences p, String component, boolean x) {
        return Position.clamp01(p.getFloat(component + (x ? "/px" : "/py"), Position.CENTER));
    }

    static void setPos(SharedPreferences p, String component, float nx, float ny) {
        p.edit().putFloat(component + "/px", Position.clamp01(nx)).putFloat(component + "/py", Position.clamp01(ny)).apply();
    }

    static void resetSize(Context c, String component) {
        get(c).edit().putInt(component + "/percent", DEFAULT_PERCENT).apply();
    }
}
