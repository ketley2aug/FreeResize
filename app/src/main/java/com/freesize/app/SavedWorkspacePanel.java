package com.freesize.app;

import android.app.Activity;
import android.app.Dialog;
import android.content.ComponentName;
import android.content.pm.ActivityInfo;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Toast;

import java.util.List;

/** Native, on-demand workspace list. Previews draw only app-window rectangles, never app content. */
final class SavedWorkspacePanel {
    interface Capture { NamedWorkspaces.Snapshot capture(String name); }
    interface Open { void open(NamedWorkspaces.Snapshot snapshot); }

    static List<NamedWorkspaces.Snapshot> load(Activity a) {
        return NamedWorkspaces.parse(Prefs.safeString(Prefs.get(a), NamedWorkspaces.KEY));
    }

    private static void save(Activity a, List<NamedWorkspaces.Snapshot> list) {
        Prefs.get(a).edit().putString(NamedWorkspaces.KEY, NamedWorkspaces.serialize(list)).apply();
    }

    static boolean available(Activity a, String id) {
        try {
            ComponentName component = ComponentName.unflattenFromString(id);
            if (component == null || component.getPackageName().equals(a.getPackageName())
                    || AppLists.isFreeSizePackage(component.getPackageName())) return false;
            ActivityInfo info = a.getPackageManager().getActivityInfo(component, 0);
            return info.exported && info.enabled && info.applicationInfo.enabled;
        } catch (Exception ignored) { return false; }
    }

    static String firstAvailable(Activity a, NamedWorkspaces.Snapshot snapshot) {
        if (available(a, snapshot.selected)) return snapshot.selected;
        for (NamedWorkspaces.Window window : snapshot.windows) if (available(a, window.id)) return window.id;
        return null;
    }

    static void restoreWithMenuAccess(Activity a, NamedWorkspaces.Snapshot snapshot, Runnable restore) {
        // Even if a 100% ratio leaves black space today, a display-mode change can remove it.
        boolean fills = false;
        for (NamedWorkspaces.Window window : snapshot.windows)
            if (available(a, window.id) && window.pct == 100) fills = true;
        if (Shortcuts.anyEnabled() || !fills) { restore.run(); return; }
        Ui.dialog(a, "Keep menu access?", "A saved window may fill your screen. Enable the corner menu shortcut to reopen controls without black space.",
                new String[]{"Enable shortcut & restore", "Restore anyway", "Cancel"},
                new Runnable[]{() -> { Shortcuts.hotspotOn = true; Shortcuts.saveHotspot(a); restore.run(); }, restore, null}, -1);
    }

    static void show(Activity a, Capture capture, Open open) {
        if (a.isFinishing() || a.isDestroyed()) return;
        List<NamedWorkspaces.Snapshot> list = load(a);
        Dialog d = new Dialog(a, R.style.FreeSizeDialog);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(a, 16);
        box.setPadding(pad, pad, pad, pad);
        box.setBackground(Ui.glass(a, Ui.R_PANEL));
        box.addView(Ui.title(a, "Saved Workspaces"));
        if (capture != null) {
            View add = Ui.button(a, "Save current workspace", R.drawable.ic_presets, false);
            add.setOnClickListener(v -> {
                d.dismiss();
                if (load(a).size() >= NamedWorkspaces.MAX) {
                    toast(a, "You can save up to " + NamedWorkspaces.MAX + " workspaces");
                    return;
                }
                Ui.prompt(a, "Workspace name", "Workspace " + (list.size() + 1), "Name", name -> {
                    NamedWorkspaces.Snapshot current = capture.capture(name);
                    if (current == null) { toast(a, "Open an app before saving a workspace"); return; }
                    List<NamedWorkspaces.Snapshot> latest = load(a);
                    if (latest.size() >= NamedWorkspaces.MAX) { toast(a, "Saved workspace limit reached"); return; }
                    latest.add(current.withName(NamedWorkspaces.uniqueName(latest, name, -1)));
                    save(a, latest);
                    toast(a, "Workspace saved");
                    show(a, capture, open);
                });
            });
            box.addView(add, Ui.fillGap(a));
        }
        if (list.isEmpty()) {
            box.addView(Ui.note(a, capture == null
                    ? "Open and arrange apps, then save a workspace from the Workspace menu."
                    : "Save this workspace to open these apps and their arrangement together next time."), Ui.fillGap(a));
        } else {
            ScrollView scroll = new ScrollView(a);
            scroll.setFillViewport(false);
            LinearLayout rows = new LinearLayout(a);
            rows.setOrientation(LinearLayout.VERTICAL);
            scroll.addView(rows);
            box.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));
            for (NamedWorkspaces.Snapshot snapshot : list) {
                LinearLayout row = new LinearLayout(a);
                row.setGravity(Gravity.CENTER_VERTICAL);
                Preview preview = new Preview(a, snapshot);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Ui.dp(a, 92), Ui.dp(a, 60));
                lp.rightMargin = Ui.dp(a, 8);
                row.addView(preview, lp);
                int unavailable = 0;
                StringBuilder names = new StringBuilder();
                for (NamedWorkspaces.Window window : snapshot.windows) {
                    boolean installed = available(a, window.id);
                    if (!installed) unavailable++;
                    if (names.length() != 0) names.append(", ");
                    names.append(label(a, window.id));
                }
                String description = snapshot.windows.size() + (snapshot.windows.size() == 1 ? " app" : " apps")
                        + " · " + Workspace.MODES[snapshot.mode] + " · " + names;
                if (unavailable != 0) description += " (" + unavailable + " unavailable)";
                View select = Ui.option(a, snapshot.name, description);
                View.OnClickListener click = v -> { d.dismiss(); actions(a, capture, open, snapshot); };
                select.setOnClickListener(click);
                preview.setOnClickListener(click);
                row.addView(select, new LinearLayout.LayoutParams(0, -2, 1f));
                rows.addView(row, Ui.fillGap(a));
            }
        }
        View close = Ui.button(a, "Close", 0, false);
        close.setOnClickListener(v -> d.dismiss());
        box.addView(close, Ui.fill());
        d.setContentView(box);
        int maxWidth = a.getWindowManager().getCurrentWindowMetrics().getBounds().width() - 2 * pad;
        int maxHeight = a.getWindowManager().getCurrentWindowMetrics().getBounds().height() - 2 * pad;
        d.getWindow().setLayout(Math.min(maxWidth, Ui.dp(a, 520)),
                list.isEmpty() ? -2 : Math.min(maxHeight, Ui.dp(a, 420)));
        Ui.showDialog(a, d);
    }

    private static String label(Activity a, String id) {
        ComponentName component = ComponentName.unflattenFromString(id);
        if (component == null) return id;
        try { return a.getPackageManager().getApplicationLabel(
                a.getPackageManager().getApplicationInfo(component.getPackageName(), 0)).toString(); }
        catch (Exception ignored) { return component.getPackageName(); }
    }

    private static void actions(Activity a, Capture capture, Open open, NamedWorkspaces.Snapshot snapshot) {
        Runnable restore = () -> {
            if (firstAvailable(a, snapshot) == null) {
                toast(a, "No saved apps are available. Install them to restore this workspace.");
                show(a, capture, open);
                return;
            }
            Runnable go = () -> restoreWithMenuAccess(a, snapshot, () -> open.open(snapshot));
            if (capture == null) go.run();
            else Ui.dialog(a, "Restore workspace?", "This restores saved app sizes and layout. Apps not in this workspace will close.",
                    new String[]{"Restore", "Cancel"}, new Runnable[]{go, null}, -1);
        };
        Runnable update = () -> Ui.dialog(a, "Update workspace?", "Replace this saved layout with your current workspace?",
                new String[]{"Update", "Cancel"}, new Runnable[]{() -> {
                    List<NamedWorkspaces.Snapshot> latest = load(a);
                    int idx = NamedWorkspaces.indexOf(latest, snapshot.name, -1);
                    NamedWorkspaces.Snapshot current = capture.capture(snapshot.name);
                    if (idx >= 0 && current != null) {
                        latest.set(idx, current.withName(snapshot.name));
                        save(a, latest);
                        toast(a, "Workspace updated");
                    }
                    show(a, capture, open);
                }, null}, -1);
        Runnable rename = () -> Ui.prompt(a, "Rename workspace", snapshot.name, "Name", name -> {
            List<NamedWorkspaces.Snapshot> latest = load(a);
            int idx = NamedWorkspaces.indexOf(latest, snapshot.name, -1);
            if (idx >= 0 && !NamedWorkspaces.cleanName(name).isEmpty()) {
                latest.set(idx, latest.get(idx).withName(NamedWorkspaces.uniqueName(latest, name, idx)));
                save(a, latest);
            }
            show(a, capture, open);
        });
        Runnable delete = () -> Ui.dialog(a, "Delete workspace?", "Only the saved arrangement will be removed. Your apps and current workspace stay as they are.",
                new String[]{"Delete", "Cancel"}, new Runnable[]{() -> {
                    List<NamedWorkspaces.Snapshot> latest = load(a);
                    int idx = NamedWorkspaces.indexOf(latest, snapshot.name, -1);
                    if (idx >= 0) { latest.remove(idx); save(a, latest); }
                    show(a, capture, open);
                }, null}, 0);
        Runnable back = () -> show(a, capture, open);
        if (capture == null)
            Ui.dialog(a, snapshot.name, null, new String[]{"Restore", "Rename", "Delete", "Back"},
                    new Runnable[]{restore, rename, delete, back}, 2);
        else
            Ui.dialog(a, snapshot.name, null, new String[]{"Restore", "Update with current workspace", "Rename", "Delete", "Back"},
                    new Runnable[]{restore, update, rename, delete, back}, 3);
    }

    private static void toast(Activity a, String message) { Toast.makeText(a, message, Toast.LENGTH_SHORT).show(); }

    private static final class Preview extends View {
        private final Workspace.Box[] boxes;
        private final Workspace canvas;
        private final NamedWorkspaces.Snapshot snapshot;
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        Preview(Activity a, NamedWorkspaces.Snapshot snapshot) {
            super(a);
            this.snapshot = snapshot;
            this.boxes = new Workspace.Box[snapshot.windows.size()];
            int w = 900, h = Math.round(w / snapshot.aspect);
            canvas = NamedWorkspaces.preview(snapshot, w, h, boxes);
            setBackground(Ui.card(a));
            setContentDescription("Preview of " + snapshot.name);
        }

        @Override protected void onDraw(Canvas draw) {
            float padding = Ui.dp(getContext(), 4);
            float scale = Math.min((getWidth() - 2 * padding) / Math.max(1f, canvas.width),
                    (getHeight() - 2 * padding) / Math.max(1f, canvas.height));
            if (scale <= 0f) return;
            float offsetX = (getWidth() - canvas.width * scale) / 2f, offsetY = (getHeight() - canvas.height * scale) / 2f;
            for (int i = 0; i < boxes.length; i++) {
                Workspace.Box b = boxes[i];
                paint.setColor(snapshot.windows.get(i).id.equals(snapshot.selected) ? Ui.ACCENT : 0xFF666F80);
                draw.drawRoundRect(offsetX + b.x * scale, offsetY + b.y * scale,
                        offsetX + (b.x + b.w) * scale, offsetY + (b.y + b.h) * scale,
                        Ui.dp(getContext(), 2), Ui.dp(getContext(), 2), paint);
            }
        }
    }
}
