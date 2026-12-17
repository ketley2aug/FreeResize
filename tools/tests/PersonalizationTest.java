package com.freesize.app;

import android.content.SharedPreferences;
import java.util.*;

/** Pure-logic tests for Milestone E: ratios, density, presets, favourites/recents, appearance, defaults, library merge. */
public class PersonalizationTest {
    static int fails = 0;
    static void check(boolean ok, String what) { if (!ok) { fails++; System.out.println("FAIL: " + what); } }

    /** Minimal in-memory SharedPreferences (typed like the real one: wrong-typed reads throw). */
    static final class Fake implements SharedPreferences {
        final Map<String, Object> m = new HashMap<>();
        public Map<String, ?> getAll() { return new HashMap<>(m); }
        public String getString(String k, String d) { return m.containsKey(k) ? (String) m.get(k) : d; }
        public Set<String> getStringSet(String k, Set<String> d) { return d; }
        public int getInt(String k, int d) { return m.containsKey(k) ? (Integer) m.get(k) : d; }
        public long getLong(String k, long d) { return m.containsKey(k) ? (Long) m.get(k) : d; }
        public float getFloat(String k, float d) { return m.containsKey(k) ? (Float) m.get(k) : d; }
        public boolean getBoolean(String k, boolean d) { return m.containsKey(k) ? (Boolean) m.get(k) : d; }
        public boolean contains(String k) { return m.containsKey(k); }
        public Editor edit() {
            return new Editor() {
                public Editor putString(String k, String v) { m.put(k, v); return this; }
                public Editor putStringSet(String k, Set<String> v) { return this; }
                public Editor putInt(String k, int v) { m.put(k, v); return this; }
                public Editor putLong(String k, long v) { m.put(k, v); return this; }
                public Editor putFloat(String k, float v) { m.put(k, v); return this; }
                public Editor putBoolean(String k, boolean v) { m.put(k, v); return this; }
                public Editor remove(String k) { m.remove(k); return this; }
                public Editor clear() { m.clear(); return this; }
                public boolean commit() { return true; }
                public void apply() { }
            };
        }
        public void registerOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) { }
        public void unregisterOnSharedPreferenceChangeListener(OnSharedPreferenceChangeListener l) { }
    }

    public static void main(String[] a) {
        // ---- custom ratio validation / normalisation / duplicates / bounds ----
        check(Ratios.validate(0, 9) != null && Ratios.validate(16, 0) != null, "zero rejected");
        check(Ratios.validate(-3, 4) != null && Ratios.validate(4, -3) != null, "negative rejected");
        check(Ratios.validate(Long.MAX_VALUE, Long.MAX_VALUE) != null, "huge rejected without overflow");
        check(Ratios.validate(Integer.MAX_VALUE, 1) != null, "overflow-sized rejected");
        check(Ratios.validate(1, 5) != null && Ratios.validate(5, 1) != null, "too skewed rejected");
        check(Ratios.validate(1, 4) == null && Ratios.validate(4, 1) == null && Ratios.validate(32, 9) == null, "limits accepted");
        check(Arrays.equals(Ratios.normalize(32, 18), new int[]{16, 9}), "32:18 -> 16:9");
        check(Arrays.equals(Ratios.normalize(5, 5), new int[]{1, 1}), "5:5 -> 1:1");
        check(Ratios.normalize(0, 5) == null, "normalize invalid is null");
        List<Ratios.Entry> list = new ArrayList<>();
        check(Ratios.add(list, 37, 20, "Cinema") == null && list.size() == 1, "save custom");
        check(Ratios.add(list, 74, 40, "Dup") != null && list.size() == 1, "equivalent ratio is a duplicate");
        check(Ratios.add(list, 16, 9, "x") != null, "built-in 16:9 refused");
        check(Ratios.add(list, 64, 36, "x") != null, "built-in equivalent 64:36 refused");
        check(Ratios.add(list, 5, 4, "A|B\nC") == null && list.get(1).name.indexOf('|') < 0 && list.get(1).name.indexOf('\n') < 0, "name sanitised");
        check(Ratios.update(list, 1, 37, 20, "x") != null, "edit into another entry's ratio refused");
        check(Ratios.update(list, 1, 7, 5, "Edited") == null && list.get(1).w == 7 && list.get(1).h == 5, "edit works");
        check(Ratios.update(list, 0, 37, 20, "Renamed") == null && list.get(0).name.equals("Renamed"), "edit keeping own ratio ok");
        String ser = Ratios.serialize(list);
        int[] inv = {0};
        List<Ratios.Entry> back = Ratios.parse(ser + "garbage\n0:5|x\n1:99|x\n", inv);
        check(back.size() == 2 && inv[0] == 3 && back.get(0).w == 37 && back.get(1).h == 5, "round trip + bad lines skipped: " + back.size() + "/" + inv[0]);
        Ratios.delete(list, 0);
        check(list.size() == 1 && list.get(0).w == 7, "delete");
        for (int i = 0; i < 40; i++) Ratios.add(list, 100 + i, 99, "");
        check(list.size() <= Ratios.MAX_SAVED, "saved ratios bounded");
        // geometry of custom ratios: inside the display, correct shape, never stretched
        for (int[] r : new int[][]{{37, 20}, {7, 5}, {4, 1}, {1, 4}, {32, 9}}) for (int pct = 30; pct <= 100; pct += 10) {
            int[] w = Sizing.window(1920, 1080, r[0], r[1], pct);
            check(w[0] <= 1920 && w[1] <= 1080 && w[0] >= 2 && w[1] >= 2, "custom window fits " + Arrays.toString(r));
            double want = r[0] / (double) r[1], got = w[0] / (double) w[1];
            check(Math.abs(want - got) / want < 0.03 || Math.min(w[0], w[1]) < 40, "aspect kept " + Arrays.toString(r) + " " + pct + " " + w[0] + "x" + w[1]);
            int[] o = Position.origin(1920, 1080, w[0], w[1], 0.9f, 0.1f);
            check(Position.inside(1920, 1080, o[0], o[1], w[0], w[1]), "custom ratio position clamped");
        }

        // ---- density ----
        int dpi = 240;
        for (int pct = 30; pct <= 100; pct += 10) {
            check(Density.dpi(dpi, pct, Density.AUTO, 100) == Sizing.density(dpi, pct, true), "Automatic == v1.4 scale ON at " + pct);
            check(Density.dpi(dpi, pct, Density.ORIGINAL, 100) == Sizing.density(dpi, pct, false) && Density.dpi(dpi, pct, Density.ORIGINAL, 100) == dpi, "Original == v1.4 scale OFF");
            check(Density.dpi(dpi, pct, Density.CUSTOM, 100) == dpi, "Custom 100% is the display density at window " + pct);
        }
        check(Density.dpi(dpi, 75, Density.CUSTOM, 150) == 360 && Density.dpi(dpi, 75, Density.CUSTOM, 50) == 120, "custom 50/150");
        check(Density.dpi(dpi, 75, Density.CUSTOM, 9999) == 360 && Density.dpi(dpi, 75, Density.CUSTOM, -5) == 120, "custom clamped");
        check(Density.dpi(100, 75, Density.CUSTOM, 50) == Density.MIN_DPI, "min dpi");
        check(Density.dpi(5000, 75, Density.CUSTOM, 150) == Density.MAX_DPI, "max dpi");
        check(Density.dpi(dpi, 50, Density.CUSTOM, 100) == Density.dpi(dpi, 100, Density.CUSTOM, 100), "custom density independent of window size");
        check(Density.fromLegacy(true) == Density.AUTO && Density.fromLegacy(false) == Density.ORIGINAL, "legacy mapping");
        check(Density.validMode(77) == Density.AUTO, "invalid mode -> Automatic");

        // ---- presets ----
        List<Presets.Preset> ps = new ArrayList<>();
        check(Presets.add(ps, Presets.make("Normal", 75, 16, 9, .5f, .5f, Density.AUTO, 100)) == null, "add preset");
        check(Presets.add(ps, Presets.make("Normal", 85, 3, 4, 0f, 1f, Density.CUSTOM, 120)) == null && ps.get(1).name.equals("Normal 2"), "duplicate name made unique");
        check(Presets.add(ps, Presets.make("Side|window\n", 45, 9, 16, 1f, .5f, Density.ORIGINAL, 100)) == null && ps.get(2).name.indexOf('|') < 0, "name sanitised");
        String s = Presets.serialize(ps);
        List<Presets.Preset> back2 = Presets.parse(s, null);
        check(back2.size() == 3, "round trip count");
        for (int i = 0; i < 3; i++) {
            Presets.Preset x = ps.get(i), y = back2.get(i);
            check(x.name.equals(y.name) && x.pct == y.pct && x.rw == y.rw && x.rh == y.rh && Math.abs(x.px - y.px) < 1e-3 && Math.abs(x.py - y.py) < 1e-3 && x.dmode == y.dmode && x.dval == y.dval, "preset round trip " + i);
        }
        int[] bad = {0};
        List<Presets.Preset> rec = Presets.parse("ok|75|16|9|0.5|0.5|0|100\nbroken\nx|75|0|9|0.5|0.5|0|100\n|75|16|9|.5|.5|0|100\nn|999|16|9|7|-2|9|1\n", bad);
        check(rec.size() == 2 && bad[0] == 3, "malformed lines recovered: " + rec.size() + "/" + bad[0]);
        check(rec.get(1).pct == 100 && rec.get(1).px == 1f && rec.get(1).py == 0f && rec.get(1).dmode == Density.AUTO && rec.get(1).dval == Density.MIN_PCT, "out-of-range values clamped");
        Presets.rename(ps, 0, "Normal 2");
        check(ps.get(0).name.equals("Normal 3") || !ps.get(0).name.equalsIgnoreCase(ps.get(1).name), "rename keeps names unique");
        Presets.Preset cur = Presets.make("ignored", 100, 16, 9, 0f, 0f, Density.CUSTOM, 90);
        Presets.update(ps, 1, cur);
        check(ps.get(1).name.equals("Normal 2") && ps.get(1).pct == 100 && ps.get(1).dval == 90, "update keeps name, replaces values");
        Presets.delete(ps, 0);
        check(ps.size() == 2, "delete");
        for (int i = 0; i < 30; i++) Presets.add(ps, Presets.make("p", 50, 1, 1, .5f, .5f, 0, 100));
        check(ps.size() == Presets.MAX, "preset list bounded");
        // applying presets with different ratios/positions always lands inside the display
        for (Presets.Preset p : ps) {
            int[] w = Sizing.window(1920, 1080, p.rw, p.rh, p.pct);
            int[] o = Position.origin(1920, 1080, w[0], w[1], p.px, p.py);
            check(Position.inside(1920, 1080, o[0], o[1], w[0], w[1]), "preset geometry inside display: " + p.summary());
        }
        // per-app isolation: presets live in per-app keys
        Fake fk = new Fake();
        fk.m.put("a/b/presets", Presets.serialize(ps));
        check(Prefs.safeString(fk, "c/d/presets").isEmpty(), "other app has no presets");
        // global size reset must not touch presets, defaults or other keys
        fk.m.put("a/b/percent", 40); fk.m.put("a/b/w", 9); fk.m.put("c/d/percent", 60); fk.m.put("g.def.percent", 55);
        List<String> sk = Prefs.sizeKeys(fk.m.keySet());
        check(sk.size() == 2 && !sk.contains("a/b/presets") && !sk.contains("g.def.percent"), "size reset excludes presets/defaults: " + sk);

        // ---- favourites / recents ----
        List<String> favs = new ArrayList<>();
        check(AppLists.toggleFavourite(favs, "a/A") && AppLists.toggleFavourite(favs, "b/B") && favs.size() == 2, "add favourites");
        check(!AppLists.toggleFavourite(favs, "a/A") && favs.size() == 1, "remove favourite");
        check(AppLists.parse(AppLists.serialize(favs)).equals(favs), "favourites persist round trip");
        check(AppLists.parse("a/A\n\nnoslash\na/A\n b/B \n").equals(Arrays.asList("a/A", "b/B")), "parse dedupes and skips junk");
        List<String> rc = new ArrayList<>();
        for (int i = 0; i < 30; i++) AppLists.pushRecent(rc, "p" + i + "/X");
        check(rc.size() == AppLists.MAX_RECENT && rc.get(0).equals("p29/X") && rc.get(19).equals("p10/X"), "recent limit/order");
        AppLists.pushRecent(rc, "p15/X");
        check(rc.get(0).equals("p15/X") && rc.size() == 20 && Collections.frequency(rc, "p15/X") == 1, "reopen moves to top, no duplicate");
        List<String> inst = Arrays.asList("p15/X", "p29/X");
        List<String> copy = new ArrayList<>(rc);
        check(AppLists.prune(copy, inst) && copy.size() == 2, "prune");

        // ---- appearance ----
        check(Appearance.clampOpacity(10) == 85 && Appearance.clampOpacity(500) == 100 && Appearance.clampOpacity(97) == 97, "opacity clamp");
        check(Appearance.alpha(97) == 247 && Appearance.alpha(100) == 255 && Appearance.alpha(85) == 217, "alpha values: " + Appearance.alpha(97));
        check(Appearance.withOpacity(0x2B2E34, 97) == 0xF72B2E34, "97% glass top");
        check(Appearance.validAccent(-1) == 0 && Appearance.validAccent(99) == 0 && Appearance.validAccent(5) == 5, "accent validation");
        check(Appearance.ACCENTS[0] == 0xFF8DB8F2 && Appearance.ACCENTS.length == 6, "default accent is the original muted blue");
        Fake ap = new Fake();
        ap.m.put(Appearance.KEY_OPACITY, "oops");
        check(Prefs.safeInt(ap, Appearance.KEY_OPACITY, 97) == 97, "wrong-typed opacity pref recovered");

        // ---- defaults and backward compatibility ----
        Fake p = new Fake();
        check(Prefs.defPercent(p) == 75 && Arrays.equals(Prefs.defRatio(p), new int[]{16, 9}) && Prefs.defPos(p, true) == .5f
                && Prefs.defDMode(p) == Density.AUTO && Prefs.defProfile(p) == InputConfig.TOUCH && Prefs.defDpad(p) == InputConfig.DPAD_MOUSE, "factory defaults");
        p.m.put("g.def.percent", 60); p.m.put("g.def.rw", 9); p.m.put("g.def.rh", 16); p.m.put("g.def.px", 1f); p.m.put("g.def.dmode", 2); p.m.put("g.def.dval", 120);
        check(Prefs.defPercent(p) == 60 && Arrays.equals(Prefs.defRatio(p), new int[]{9, 16}) && Prefs.defPos(p, true) == 1f && Prefs.defDMode(p) == Density.CUSTOM && Prefs.defDVal(p) == 120, "custom defaults read");
        p.m.put("g.def.rw", 1); p.m.put("g.def.rh", 99);
        check(Arrays.equals(Prefs.defRatio(p), new int[]{16, 9}), "invalid default ratio recovered");
        p.m.put("g.def.percent", "x");
        check(Prefs.defPercent(p) == 75, "wrong-typed default recovered");
        // an app with stored settings is unaffected by changed defaults; unconfigured apps follow them
        p.m.put("old/App/percent", 40); p.m.put("old/App/w", 3); p.m.put("old/App/h", 2); p.m.put("old/App/scale", false);
        check(Prefs.appDMode(p, "old/App") == Density.ORIGINAL, "v1.4 Scale OFF -> Original");
        p.m.put("old2/App/scale", true);
        check(Prefs.appDMode(p, "old2/App") == Density.AUTO, "v1.4 Scale ON -> Automatic");
        check(Prefs.appDMode(p, "new/App") == Density.CUSTOM && Prefs.appDVal(p, "new/App") == 120, "new app follows default scaling");
        p.m.put("old/App/dmode", 2); p.m.put("old/App/dval", 130);
        check(Prefs.appDMode(p, "old/App") == Density.CUSTOM && Prefs.appDVal(p, "old/App") == 130, "explicit mode wins over legacy boolean");
        p.m.put("x/Y/px", "bad");
        check(Prefs.getPos(p, "x/Y", true) == 1f, "bad stored position -> default (global default pos)");
        List<String> dk = Prefs.defaultKeys(p.m.keySet());
        check(dk.contains("g.def.percent") && dk.contains("g.def.rw") && !dk.contains("old/App/percent") && !dk.contains("g.ap.accent"), "restore-defaults touches only g.def.*");
        check(Prefs.VERSION == 13, "no new preference migration");

        Fake freeze = new Fake();
        freeze.m.put("g.def.percent", 60);
        freeze.m.put("g.def.px", 1f);
        freeze.m.put("g.def.profile", InputConfig.SMART);
        freeze.m.put("legacy/App/percent", 40);
        Prefs.initializeApp(freeze, "legacy/App");
        check(freeze.getInt("legacy/App/percent", 0) == 40 && Prefs.getPos(freeze, "legacy/App", true) == .5f && freeze.getInt("legacy/App/in.profile", -1) == InputConfig.TOUCH, "legacy overrides and implicit defaults preserved");
        Prefs.initializeApp(freeze, "first/App");
        freeze.m.put("g.def.percent", 90);
        freeze.m.put("g.def.px", 0f);
        freeze.m.put("g.def.profile", InputConfig.NATIVE);
        Prefs.initializeApp(freeze, "first/App");
        Prefs.initializeApp(freeze, "second/App");
        check(freeze.getInt("first/App/percent", 0) == 60 && Prefs.getPos(freeze, "first/App", true) == 1f && freeze.getInt("first/App/in.profile", -1) == InputConfig.SMART, "first app defaults frozen");
        check(freeze.getInt("second/App/percent", 0) == 90 && Prefs.getPos(freeze, "second/App", true) == 0f, "new app follows updated defaults");

        // ---- library merge (install / uninstall / update / refresh) ----
        List<LibraryMerge.Entry> cur2 = new ArrayList<>();
        cur2.add(new LibraryMerge.Entry("a/A", "Alpha", 1, "tagA"));
        cur2.add(new LibraryMerge.Entry("c/C", "charlie", 1, "tagC"));
        List<LibraryMerge.Entry> scan = new ArrayList<>(Arrays.asList(
                new LibraryMerge.Entry("c/C", "charlie", 1, null), new LibraryMerge.Entry("a/A", "Alpha", 1, null)));
        LibraryMerge.Result r = LibraryMerge.merge(cur2, scan);
        check(!r.changed && r.list.get(0) == cur2.get(0) && r.list.get(1) == cur2.get(1), "unchanged scan reuses everything, no UI change");
        scan.add(new LibraryMerge.Entry("b/B", "Bravo", 5, null));
        scan.add(new LibraryMerge.Entry("b/B", "Bravo", 5, null));
        r = LibraryMerge.merge(cur2, scan);
        check(r.changed && r.added == 1 && r.list.size() == 3 && r.list.get(1).component.equals("b/B") && r.list.get(1).tag == null, "install: added once, sorted case-insensitively");
        check(r.list.get(0).tag.equals("tagA") && r.list.get(2).tag.equals("tagC"), "existing entries keep their cached icon/view");
        List<LibraryMerge.Entry> after = r.list;
        List<LibraryMerge.Entry> scan2 = new ArrayList<>(Arrays.asList(new LibraryMerge.Entry("a/A", "Alpha", 1, null), new LibraryMerge.Entry("b/B", "Bravo", 5, null)));
        r = LibraryMerge.merge(after, scan2);
        check(r.changed && r.removed == 1 && r.list.size() == 2, "uninstall: removed");
        List<LibraryMerge.Entry> scan3 = new ArrayList<>(Arrays.asList(new LibraryMerge.Entry("a/A", "Alpha 2", 9, null), new LibraryMerge.Entry("b/B", "Bravo", 5, null)));
        r = LibraryMerge.merge(r.list, scan3);
        check(r.changed && r.updated == 1 && r.list.get(0).tag == null && r.list.get(0).label.equals("Alpha 2"), "update: label/icon refreshed, entry replaced once");
        check(r.list.get(1).component.equals("b/B"), "update keeps one entry per component");
        // favourites/recent shown only while installed, stored lists untouched
        List<String> stored = Arrays.asList("z/Gone", "b/B", "a/A");
        List<LibraryMerge.Entry> shown = LibraryMerge.select(stored, r.list);
        check(shown.size() == 2 && shown.get(0).component.equals("b/B") && shown.get(1).component.equals("a/A") && stored.size() == 3, "selection follows stored order, hides uninstalled, keeps saved entry");

        if (fails > 0) { System.out.println(fails + " failures"); System.exit(1); }
        System.out.println("personalization tests passed");
    }
}
