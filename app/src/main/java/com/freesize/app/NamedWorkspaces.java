package com.freesize.app;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Small, versioned workspace snapshots. No Android APIs, screenshots or app content. */
final class NamedWorkspaces {
    static final String KEY = "ws.named.v1";
    static final int MAX = 20, NAME_MAX = 24, MAX_WINDOWS = 3;
    private static final int MAX_COMPONENT = 512, MAX_STORE = 65536;
    private static final float MAX_OFFSET = 32f;

    static final class Window {
        final String id;
        final int pct, rw, rh;
        final float px, py, x, y;

        Window(String id, int pct, int rw, int rh, float px, float py, float x, float y) {
            if (!validComponent(id) || (!(rw == 0 && rh == 0) && Ratios.validate(rw, rh) != null))
                throw new IllegalArgumentException("Invalid window");
            this.id = id;
            this.pct = Math.max(Sizing.MIN_PERCENT, Math.min(Sizing.MAX_PERCENT, pct));
            this.rw = rw; this.rh = rh;
            this.px = clamp(px, 1); this.py = clamp(py, 1);
            // Freeform canvas positions are in viewport widths/heights, not physical pixels.
            this.x = clamp(x, MAX_OFFSET); this.y = clamp(y, MAX_OFFSET);
        }

        int xAt(int width) { return Math.round(x * Math.max(0, width)); }
        int yAt(int height) { return Math.round(y * Math.max(0, height)); }
    }

    static final class Snapshot {
        final String name, selected;
        final int mode, gap, margin;
        final float panX, panY, aspect;
        final boolean center, fit;
        final List<Window> windows;

        Snapshot(String name, String selected, int mode, int gap, int margin, float panX,
                 float panY, float aspect, boolean center, boolean fit, List<Window> windows) {
            if (mode < 0 || mode >= Workspace.MODES.length || windows == null
                    || windows.isEmpty() || windows.size() > MAX_WINDOWS)
                throw new IllegalArgumentException("Invalid workspace");
            this.name = cleanName(name);
            this.mode = mode;
            this.gap = Math.max(0, Math.min(80, gap));
            this.margin = Math.max(0, Math.min(80, margin));
            this.panX = clamp(panX, 1); this.panY = clamp(panY, 1);
            this.aspect = Math.max(.2f, clamp(aspect, 8));
            this.center = center;
            this.fit = fit;
            Set<String> packages = new HashSet<>();
            String selectedId = windows.get(0).id;
            for (Window window : windows) {
                if (!packages.add(packageOf(window.id))) throw new IllegalArgumentException("Duplicate app");
                if (window.id.equals(selected)) selectedId = window.id;
            }
            this.selected = selectedId;
            this.windows = Collections.unmodifiableList(new ArrayList<>(windows));
        }

        Snapshot withName(String newName) {
            return new Snapshot(newName, selected, mode, gap, margin, panX, panY, aspect, center, fit, windows);
        }

        Window window(String id) {
            for (Window item : windows) if (item.id.equals(id)) return item;
            return null;
        }
    }

    private static float clamp(float v, float max) {
        if (Float.isNaN(v) || Float.isInfinite(v)) throw new IllegalArgumentException("Invalid coordinate");
        return Math.max(0f, Math.min(max, v));
    }

    static float offsetFraction(int px, int viewport) {
        return viewport <= 0 ? 0f : clamp(px / (float) viewport, MAX_OFFSET);
    }

    static float panFraction(int offset, int canvasSize, int viewport) {
        return canvasSize <= viewport ? 0f : clamp(offset / (float) (canvasSize - viewport), 1);
    }

    static int restorePan(float fraction, int canvasSize, int viewport) {
        return Math.round(clamp(fraction, 1) * Math.max(0, canvasSize - viewport));
    }

    private static boolean validComponent(String id) {
        if (id == null || id.length() > MAX_COMPONENT) return false;
        int slash = id.indexOf('/');
        if (slash < 1 || slash >= id.length() - 1 || id.indexOf('/', slash + 1) >= 0) return false;
        for (int i = 0; i < id.length(); i++) {
            char ch = id.charAt(i);
            if (Character.isWhitespace(ch) || Character.isISOControl(ch) || "|,;".indexOf(ch) >= 0) return false;
        }
        return true;
    }

    private static String packageOf(String id) { return id.substring(0, id.indexOf('/')); }

    static String cleanName(String name) {
        if (name == null) return "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char ch = name.charAt(i);
            b.append(ch == '|' || Character.isISOControl(ch) ? ' ' : ch);
        }
        String out = b.toString().trim();
        if (out.length() > NAME_MAX) out = out.substring(0, NAME_MAX).trim();
        if (!out.isEmpty() && Character.isHighSurrogate(out.charAt(out.length() - 1)))
            out = out.substring(0, out.length() - 1);
        return out;
    }

    static List<Snapshot> parse(String stored) {
        List<Snapshot> out = new ArrayList<>();
        if (stored == null || stored.length() > MAX_STORE) return out;
        for (String line : stored.split("\n")) {
            if (out.size() >= MAX) break;
            try {
                String[] f = line.split("\\|", -1);
                if (f.length != 12 || !f[0].equals("1")) continue;
                List<Window> windows = new ArrayList<>();
                for (String item : f[11].split(";", -1)) {
                    String[] g = item.split(",", -1);
                    if (g.length != 8 || windows.size() >= MAX_WINDOWS) throw new IllegalArgumentException();
                    windows.add(new Window(g[0], Integer.parseInt(g[1]), Integer.parseInt(g[2]), Integer.parseInt(g[3]),
                            Float.parseFloat(g[4]), Float.parseFloat(g[5]), Float.parseFloat(g[6]), Float.parseFloat(g[7])));
                }
                Snapshot s = new Snapshot(f[1], f[2], Integer.parseInt(f[3]), Integer.parseInt(f[4]),
                        Integer.parseInt(f[5]), Float.parseFloat(f[6]), Float.parseFloat(f[7]), Float.parseFloat(f[8]),
                        bit(f[9]), bit(f[10]), windows);
                if (!s.name.isEmpty() && indexOf(out, s.name, -1) < 0) out.add(s);
            } catch (RuntimeException ignored) {
                // An invalid/unknown record never prevents the other workspaces loading.
            }
        }
        return out;
    }

    private static boolean bit(String val) {
        if (val.equals("1")) return true;
        if (val.equals("0")) return false;
        throw new IllegalArgumentException("Invalid flag");
    }

    static String serialize(List<Snapshot> snapshots) {
        StringBuilder b = new StringBuilder();
        for (Snapshot snap : snapshots) {
            b.append("1|").append(snap.name).append('|').append(snap.selected).append('|')
                .append(snap.mode).append('|').append(snap.gap).append('|').append(snap.margin).append('|')
                .append(snap.panX).append('|').append(snap.panY).append('|').append(snap.aspect).append('|')
                .append(snap.center ? 1 : 0).append('|').append(snap.fit ? 1 : 0).append('|');
            for (int i = 0; i < snap.windows.size(); i++) {
                if (i != 0) b.append(';');
                Window w = snap.windows.get(i);
                b.append(w.id).append(',').append(w.pct).append(',').append(w.rw).append(',').append(w.rh).append(',')
                    .append(w.px).append(',').append(w.py).append(',').append(w.x).append(',').append(w.y);
            }
            b.append('\n');
        }
        return b.toString();
    }

    static int indexOf(List<Snapshot> snapshots, String name, int except) {
        for (int i = 0; i < snapshots.size(); i++)
            if (i != except && snapshots.get(i).name.equalsIgnoreCase(name)) return i;
        return -1;
    }

    static String uniqueName(List<Snapshot> snapshots, String rawName, int except) {
        String base = cleanName(rawName);
        if (base.isEmpty()) base = "Workspace";
        String name = base;
        for (int i = 2; indexOf(snapshots, name, except) >= 0; i++) {
            String suffix = " " + i;
            name = cleanName(base.substring(0, Math.min(base.length(), NAME_MAX - suffix.length()))) + suffix;
        }
        return name;
    }

    /** Only used for tiny, content-free geometry previews; the live Host computes actual sizes. */
    static Workspace preview(Snapshot snapshot, int width, int height, Workspace.Box[] boxes) {
        Workspace canvas = new Workspace();
        for (int i = 0; i < boxes.length; i++) {
            Window window = snapshot.windows.get(i);
            int[] size = Sizing.window(width, height, window.rw, window.rh, window.pct);
            boxes[i] = new Workspace.Box(size[0], size[1]);
            boxes[i].x = window.xAt(width);
            boxes[i].y = window.yAt(height);
        }
        // Geometry representative of original viewport, scaled to a drawing later.
        canvas.layout(boxes, width, height, snapshot.gap, snapshot.margin, snapshot.mode, snapshot.center);
        if (boxes.length == 1 && snapshot.mode != 4) {
            Window w = snapshot.windows.get(0);
            int[] origin = Position.origin(width, height, boxes[0].w, boxes[0].h, w.px, w.py);
            boxes[0].x = origin[0]; boxes[0].y = origin[1];
            canvas.width = width; canvas.height = height;
        }
        return canvas;
    }
}
