package com.freesize.app;

import android.content.Context;
import android.content.SharedPreferences;

/** Shared preference file, defaults and the one-time v1.3 migration. */
final class Prefs {
    static final int VERSION = 13; // migration version: v1.4 deliberately does NOT migrate again
    static final int DEFAULT_PERCENT = 75;
    static final int DEFAULT_RATIO_W = 16, DEFAULT_RATIO_H = 9;
    static final int OWN_FOCUS_DEFAULT = 2; // 0 auto, 1 on, 2 off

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
        if (!p.contains("ownFocusMode")) e.putInt("ownFocusMode", OWN_FOCUS_DEFAULT);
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

    // ---- tolerant readers: a wrong-typed or corrupt value falls back to the default instead of crashing ----
    static int safeInt(SharedPreferences p, String key, int def) {
        try { return p.getInt(key, def); } catch (RuntimeException e) { Diag.add("PREF invalid value for " + key + ", using default"); return def; }
    }

    static float safeFloat(SharedPreferences p, String key, float def) {
        try { float v = p.getFloat(key, def); return Float.isNaN(v) ? def : v; }
        catch (RuntimeException e) { Diag.add("PREF invalid value for " + key + ", using default"); return def; }
    }

    static String safeString(SharedPreferences p, String key) {
        try { return p.getString(key, ""); } catch (RuntimeException e) { Diag.add("PREF invalid value for " + key + ", using default"); return ""; }
    }

    // ---- configurable defaults for apps without stored settings (g.def.*) ----
    static final String DEF_PREFIX = "g.def.";

    static int defPercent(SharedPreferences p) {
        return Math.max(Sizing.MIN_PERCENT, Math.min(Sizing.MAX_PERCENT, safeInt(p, DEF_PREFIX + "percent", DEFAULT_PERCENT)));
    }

    /** {w,h}; 0,0 = Standard Screen. Invalid stored values fall back to 16:9. */
    static int[] defRatio(SharedPreferences p) {
        int w = safeInt(p, DEF_PREFIX + "rw", DEFAULT_RATIO_W), h = safeInt(p, DEF_PREFIX + "rh", DEFAULT_RATIO_H);
        if (w == 0 && h == 0) return new int[]{0, 0};
        int[] n = Ratios.normalize(w, h);
        return n != null ? new int[]{w, h} : new int[]{DEFAULT_RATIO_W, DEFAULT_RATIO_H};
    }

    static float defPos(SharedPreferences p, boolean x) {
        return Position.clamp01(safeFloat(p, DEF_PREFIX + (x ? "px" : "py"), Position.CENTER));
    }

    static int defDMode(SharedPreferences p) { return Density.validMode(safeInt(p, DEF_PREFIX + "dmode", Density.AUTO)); }
    static int defDVal(SharedPreferences p) { return Density.clampPct(safeInt(p, DEF_PREFIX + "dval", Density.DEFAULT_PCT)); }
    static int defProfile(SharedPreferences p) {
        int v = safeInt(p, DEF_PREFIX + "profile", InputConfig.TOUCH);
        return v >= InputConfig.NATIVE && v <= InputConfig.TOUCH ? v : InputConfig.TOUCH;
    }
    static int defDpad(SharedPreferences p) {
        int v = safeInt(p, DEF_PREFIX + "dpad", InputConfig.DPAD_MOUSE);
        return v >= InputConfig.DPAD_NATIVE && v <= InputConfig.DPAD_VERTICAL ? v : InputConfig.DPAD_MOUSE;
    }

    /** Names of every g.def.* key (removing them restores the factory defaults; nothing else is touched). */
    static java.util.List<String> defaultKeys(java.util.Collection<String> keys) {
        java.util.List<String> out = new java.util.ArrayList<>();
        for (String k : keys) if (k.startsWith(DEF_PREFIX)) out.add(k);
        return out;
    }

    static void restoreFactoryDefaults(Context c) {
        SharedPreferences p = get(c);
        SharedPreferences.Editor e = p.edit();
        for (String k : defaultKeys(p.getAll().keySet())) e.remove(k);
        e.apply();
    }

    /** Freeze missing settings once, retaining every existing override. Legacy configured apps
     * retain v1.4 implicit defaults; apps with no saved keys use current global defaults. */
    static void initializeApp(SharedPreferences p, String component) {
        String k = component + "/";
        boolean legacy = false;
        for (String key : p.getAll().keySet()) {
            if (key.startsWith(k) && isPerAppKey(key)) { legacy = true; break; }
        }
        int[] r = legacy ? new int[]{DEFAULT_RATIO_W, DEFAULT_RATIO_H} : defRatio(p);
        SharedPreferences.Editor e = p.edit();
        if (!p.contains(k + "w")) e.putInt(k + "w", r[0]);
        if (!p.contains(k + "h")) e.putInt(k + "h", r[1]);
        if (!p.contains(k + "percent")) e.putInt(k + "percent", legacy ? DEFAULT_PERCENT : defPercent(p));
        if (!p.contains(k + "px")) e.putFloat(k + "px", legacy ? Position.CENTER : defPos(p, true));
        if (!p.contains(k + "py")) e.putFloat(k + "py", legacy ? Position.CENTER : defPos(p, false));
        int mode = p.contains(k + "dmode") || p.contains(k + "scale") ? appDMode(p, component) : legacy ? Density.AUTO : defDMode(p);
        if (!p.contains(k + "dmode")) e.putInt(k + "dmode", mode);
        if (!p.contains(k + "dval")) e.putInt(k + "dval", legacy ? Density.DEFAULT_PCT : defDVal(p));
        if (!p.contains(k + "scale")) e.putBoolean(k + "scale", mode != Density.ORIGINAL);
        if (!p.contains(k + "in.profile")) e.putInt(k + "in.profile", legacy ? InputConfig.TOUCH : defProfile(p));
        if (!p.contains(k + "in.dpad")) e.putInt(k + "in.dpad", legacy ? InputConfig.DPAD_MOUSE : defDpad(p));
        e.apply();
    }

    /** Density mode for an app: new key if present, else the v1.4 Scale boolean, else the configured default. */
    static int appDMode(SharedPreferences p, String component) {
        if (p.contains(component + "/dmode")) return Density.validMode(safeInt(p, component + "/dmode", Density.AUTO));
        if (p.contains(component + "/scale")) {
            try { return Density.fromLegacy(p.getBoolean(component + "/scale", true)); } catch (RuntimeException e) { return Density.AUTO; }
        }
        return defDMode(p);
    }

    static int appDVal(SharedPreferences p, String component) {
        return p.contains(component + "/dval") ? Density.clampPct(safeInt(p, component + "/dval", Density.DEFAULT_PCT)) : defDVal(p);
    }

    static float getPos(SharedPreferences p, String component, boolean x) {
        return Position.clamp01(safeFloat(p, component + (x ? "/px" : "/py"), defPos(p, x)));
    }

    static void setPos(SharedPreferences p, String component, float nx, float ny) {
        p.edit().putFloat(component + "/px", Position.clamp01(nx)).putFloat(component + "/py", Position.clamp01(ny)).apply();
    }

    static void resetSize(Context c, String component) {
        get(c).edit().putInt(component + "/percent", DEFAULT_PERCENT).apply();
    }
}
