package com.freesize.app;

import java.util.*;

/** Pure-logic tests: presets, clamping, aspect ratios, coordinate mapping, size-only reset, key classification. */
public class PositionTest {
    static int fails = 0;
    static void check(boolean ok, String what) { if (!ok) { fails++; System.out.println("FAIL: " + what); } }

    public static void main(String[] a) {
        int AW = 1920, AH = 1080;
        int[][] ratios = {{0, 0}, {1, 1}, {9, 21}, {9, 18}, {9, 16}, {2, 3}, {3, 4}, {21, 9}, {18, 9}, {16, 9}, {3, 2}, {4, 3}};
        // Fullscreen: 100% of 16:9 on a 16:9 display fills everything; others keep ratio and never exceed bounds.
        int[] full = Sizing.window(AW, AH, 16, 9, 100);
        check(full[0] == AW && full[1] == AH, "16:9 at 100% fills 1920x1080: " + full[0] + "x" + full[1]);
        int[] std = Sizing.window(AW, AH, 0, 0, 100);
        check(std[0] == AW && std[1] == AH, "standard at 100% fills");
        int[] sq = Sizing.window(AW, AH, 1, 1, 100);
        check(sq[0] == sq[1] && sq[1] == AH, "1:1 at 100% is square, height-limited");
        // Centre preset on a full-size window is origin 0,0 (no margin to move into).
        int[] o = Position.origin(AW, AH, full[0], full[1], 0.5f, 0.5f);
        check(o[0] == 0 && o[1] == 0, "full window origin 0,0");
        o = Position.origin(AW, AH, full[0], full[1], 1f, 1f);
        check(o[0] == 0 && o[1] == 0, "full window cannot move even at bottom right");

        // All presets, sizes and ratios stay fully inside the display and keep the window size.
        for (int[] r : ratios) for (int pct = 30; pct <= 100; pct += 5) for (int p = 0; p < 9; p++) {
            int[] w = Sizing.window(AW, AH, r[0], r[1], pct);
            int[] org = Position.origin(AW, AH, w[0], w[1], Position.presetX(p), Position.presetY(p));
            check(Position.inside(AW, AH, org[0], org[1], w[0], w[1]), "inside " + Arrays.toString(r) + " " + pct + " preset " + p);
            int free = AW - w[0], freeH = AH - w[1];
            int ex = p % 3 == 0 ? 0 : p % 3 == 1 ? Math.round(free * .5f) : free;
            int ey = p / 3 == 0 ? 0 : p / 3 == 1 ? Math.round(freeH * .5f) : freeH;
            check(org[0] == ex && org[1] == ey, "preset origin " + p + " " + Arrays.toString(r) + " " + pct);
        }
        // Out-of-range saved values are clamped; saved fraction is not altered by a tiny window.
        int[] w = Sizing.window(AW, AH, 16, 9, 50);
        int[] org = Position.origin(AW, AH, w[0], w[1], 7f, -3f);
        check(org[0] == AW - w[0] && org[1] == 0, "clamps out-of-range fractions");
        // Window bigger than area (system bars appearing): origin never negative.
        org = Position.origin(800, 600, 900, 700, 0.5f, 0.5f);
        check(org[0] == 0 && org[1] == 0, "oversize window origin 0");
        // Inset change: same saved fraction on a smaller area stays valid and proportional.
        int[] w2 = Sizing.window(1920, 1080 - 48, 16, 9, 75);
        int[] o2 = Position.origin(1920, 1080 - 48, w2[0], w2[1], 0.25f, 1f);
        check(Position.inside(1920, 1080 - 48, o2[0], o2[1], w2[0], w2[1]), "inset area inside");
        check(o2[1] + w2[1] == 1080 - 48, "bottom aligned after inset change");

        // Saved position restores after shrinking from fullscreen (fraction never overwritten by clamping).
        float sx = 1f, sy = 0f; // top right saved
        int[] big = Sizing.window(AW, AH, 16, 9, 100), small = Sizing.window(AW, AH, 16, 9, 50);
        int[] ob = Position.origin(AW, AH, big[0], big[1], sx, sy), os = Position.origin(AW, AH, small[0], small[1], sx, sy);
        check(ob[0] == 0 && os[0] == AW - small[0] && os[1] == 0, "position restores after reducing fullscreen");

        // Preset detection.
        for (int p = 0; p < 9; p++) check(Position.presetOf(Position.presetX(p), Position.presetY(p)) == p, "presetOf " + p);
        check(Position.presetOf(0.3f, 0.5f) == -1, "custom is not a preset");

        // Coordinate mapping: for any position, window coords round-trip and the window edge maps exactly.
        Random rnd = new Random(7);
        for (int i = 0; i < 2000; i++) {
            int[] r = ratios[rnd.nextInt(ratios.length)];
            int[] ww = Sizing.window(AW, AH, r[0], r[1], 30 + rnd.nextInt(71));
            float nx = rnd.nextFloat(), ny = rnd.nextFloat();
            int[] og = Position.origin(AW, AH, ww[0], ww[1], nx, ny);
            float wx = rnd.nextFloat() * (ww[0] - 1), wy = rnd.nextFloat() * (ww[1] - 1);
            float[] sc = Position.toScreen(wx, wy, og[0], og[1]);
            float[] back = Position.toWindow(sc[0], sc[1], og[0], og[1], ww[0], ww[1]);
            check(Math.abs(back[0] - wx) < 1e-3 && Math.abs(back[1] - wy) < 1e-3, "round trip");
            check(Float.isNaN(Position.toWindow(og[0] - 1, og[1] + 1, og[0], og[1], ww[0], ww[1])[0]), "left of window is outside");
            check(Float.isNaN(Position.toWindow(og[0] + ww[0], og[1], og[0], og[1], ww[0], ww[1])[0]), "right edge is outside");
        }
        // Click at the centre of a window moved to the bottom-right corner hits window centre.
        int[] ww = Sizing.window(AW, AH, 16, 9, 50);
        int[] og = Position.origin(AW, AH, ww[0], ww[1], 1f, 1f);
        float[] hit = Position.toWindow(og[0] + ww[0] / 2f, og[1] + ww[1] / 2f, og[0], og[1], ww[0], ww[1]);
        check(Math.abs(hit[0] - ww[0] / 2f) < 1e-3 && Math.abs(hit[1] - ww[1] / 2f) < 1e-3, "bottom-right centre click");

        // Preview picker: dragging a miniature to the corners selects 0/1 and centre selects 0.5.
        float[] pv = Position.fromPreview(0, 0, 200, 112, 0.5f, 0.5f);
        check(pv[0] == 0f && pv[1] == 0f, "preview top-left");
        pv = Position.fromPreview(200, 112, 200, 112, 0.5f, 0.5f);
        check(pv[0] == 1f && pv[1] == 1f, "preview bottom-right");
        pv = Position.fromPreview(100, 56, 200, 112, 0.5f, 0.5f);
        check(Math.abs(pv[0] - .5f) < 1e-4 && Math.abs(pv[1] - .5f) < 1e-4, "preview centre");
        pv = Position.fromPreview(10, 10, 200, 112, 1f, 1f);
        check(pv[0] == .5f && pv[1] == .5f, "preview full window is centred");

        // Global size-only reset only selects the size keys.
        List<String> keys = Arrays.asList("a/b/percent", "a/b/w", "a/b/h", "a/b/scale", "a/b/px", "a/b/py",
                "a/b/in.profile", "c/d/percent", "ownFocusMode", "g.prefsVersion", "g.hs.corner");
        List<String> sel = Prefs.sizeKeys(keys);
        check(sel.size() == 2 && sel.contains("a/b/percent") && sel.contains("c/d/percent"), "size-only reset keys: " + sel);
        check(Prefs.isPerAppKey("a/b/px") && Prefs.isPerAppKey("a/b/py") && !Prefs.isPerAppKey("ownFocusMode"), "key classes");

        check(Prefs.VERSION == 13, "v1.4 must not introduce a new preference migration");
        if (fails > 0) { System.out.println(fails + " failures"); System.exit(1); }
        System.out.println("position tests passed");
    }
}
