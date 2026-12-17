package com.freesize.app;

import java.util.ArrayList;
import java.util.List;

/**
 * Named window presets, stored per app as one string: name|pct|rw|rh|px|py|dmode|dval per line.
 * Presets hold geometry and density only, never input settings. Pure Java.
 */
final class Presets {
    static final int MAX = 12, NAME_MAX = 24;

    static final class Preset {
        String name;
        int pct, rw, rh, dmode, dval;
        float px, py;

        Preset copy(String newName) {
            Preset p = new Preset();
            p.name = newName; p.pct = pct; p.rw = rw; p.rh = rh; p.px = px; p.py = py; p.dmode = dmode; p.dval = dval;
            return p;
        }

        String summary() {
            String ratio = rw == 0 ? "Standard Screen" : rw + ":" + rh;
            int pos = Position.presetOf(px, py);
            return pct + "% · " + ratio + " · " + (pos < 0 ? "Custom position" : Position.PRESET_NAMES[pos])
                    + " · " + (dmode == Density.CUSTOM ? "Scale " + dval + "%" : Density.modeName(dmode));
        }
    }

    static String cleanName(String s) {
        if (s == null) return "";
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) b.append(c == '|' || c == '\n' || c == '\r' || c == '\t' ? ' ' : c);
        String t = b.toString().trim();
        return t.length() > NAME_MAX ? t.substring(0, NAME_MAX).trim() : t;
    }

    static Preset make(String name, int pct, int rw, int rh, float px, float py, int dmode, int dval) {
        Preset p = new Preset();
        p.name = cleanName(name);
        p.pct = Math.max(Sizing.MIN_PERCENT, Math.min(Sizing.MAX_PERCENT, pct));
        p.rw = rw; p.rh = rh;
        p.px = Position.clamp01(px); p.py = Position.clamp01(py);
        p.dmode = Density.validMode(dmode);
        p.dval = Density.clampPct(dval);
        return p;
    }

    static List<Preset> parse(String s, int[] invalid) {
        List<Preset> out = new ArrayList<>();
        if (s == null || s.isEmpty()) return out;
        for (String line : s.split("\n")) {
            if (line.isEmpty()) continue;
            try {
                String[] f = line.split("\\|", -1);
                if (f.length != 8) throw new IllegalArgumentException();
                int rw = Integer.parseInt(f[2]), rh = Integer.parseInt(f[3]);
                if (!(rw == 0 && rh == 0) && Ratios.normalize(rw, rh) == null) throw new IllegalArgumentException();
                float px = Float.parseFloat(f[4]), py = Float.parseFloat(f[5]);
                if (Float.isNaN(px) || Float.isNaN(py)) throw new IllegalArgumentException();
                String name = cleanName(f[0]);
                if (name.isEmpty() || out.size() >= MAX) throw new IllegalArgumentException();
                out.add(make(name, Integer.parseInt(f[1]), rw, rh, px, py, Integer.parseInt(f[6]), Integer.parseInt(f[7])));
            } catch (RuntimeException e) {
                if (invalid != null && invalid.length > 0) invalid[0]++;
            }
        }
        return out;
    }

    static String serialize(List<Preset> list) {
        StringBuilder b = new StringBuilder();
        for (Preset p : list) {
            b.append(p.name).append('|').append(p.pct).append('|').append(p.rw).append('|').append(p.rh).append('|')
                    .append(String.format(java.util.Locale.US, "%.4f|%.4f", p.px, p.py)).append('|')
                    .append(p.dmode).append('|').append(p.dval).append('\n');
        }
        return b.toString();
    }

    static int indexOfName(List<Preset> list, String name, int except) {
        for (int i = 0; i < list.size(); i++) if (i != except && list.get(i).name.equalsIgnoreCase(name)) return i;
        return -1;
    }

    /** Unique, non-empty name: "Name", then "Name 2", "Name 3"... */
    static String uniqueName(List<Preset> list, String wanted, int except) {
        String base = cleanName(wanted);
        if (base.isEmpty()) base = "Preset";
        String n = base;
        for (int i = 2; indexOfName(list, n, except) >= 0; i++) {
            String suffix = " " + i;
            n = (base.length() + suffix.length() > NAME_MAX ? base.substring(0, NAME_MAX - suffix.length()) : base) + suffix;
        }
        return n;
    }

    /** Returns null on success, or a reason (list full). */
    static String add(List<Preset> list, Preset p) {
        if (list.size() >= MAX) return "You can save up to " + MAX + " presets per app.";
        p.name = uniqueName(list, p.name, -1);
        list.add(p);
        return null;
    }

    /** Overwrite geometry/density of preset i with the current configuration, keeping its name. */
    static void update(List<Preset> list, int i, Preset current) {
        if (i < 0 || i >= list.size()) return;
        list.set(i, current.copy(list.get(i).name));
    }

    static void rename(List<Preset> list, int i, String name) {
        if (i < 0 || i >= list.size()) return;
        list.get(i).name = uniqueName(list, name, i);
    }

    static void delete(List<Preset> list, int i) { if (i >= 0 && i < list.size()) list.remove(i); }
}
