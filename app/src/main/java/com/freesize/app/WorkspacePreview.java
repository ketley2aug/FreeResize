package com.freesize.app;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.app.Activity;
import android.app.Dialog;

/** Draws static window rectangles. No screenshots, bitmap allocation, or live app rendering. */
final class WorkspacePreview extends View {
    private final Workspace.Box[] boxes;
    private final int width, height, active;
    private final RectF viewport;
    private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();

    WorkspacePreview(Context c, Workspace.Box[] boxes, int w, int h, int active, RectF viewport) {
        super(c);
        this.boxes = boxes;
        width = Math.max(1, w);
        height = Math.max(1, h);
        this.active = active;
        this.viewport = viewport;
        setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    @Override protected void onDraw(Canvas c) {
        float pad = Ui.dp(getContext(), 5);
        float availW = Math.max(1, getWidth() - 2 * pad), availH = Math.max(1, getHeight() - 2 * pad);
        float s = Math.min(availW / width, availH / height);
        float left = (getWidth() - width * s) / 2, top = (getHeight() - height * s) / 2;
        float radius = Ui.dp(getContext(), 2);
        ink.setStyle(Paint.Style.FILL);
        ink.setColor(0xCC08090A);
        c.drawRoundRect(left, top, left + width * s, top + height * s, radius, radius, ink);
        for (int i = 0; i < boxes.length; i++) {
            Workspace.Box b = boxes[i];
            r.set(left + b.x * s, top + b.y * s, left + (b.x + b.w) * s, top + (b.y + b.h) * s);
            ink.setColor(i == active ? Ui.ACCENT : 0xFF555D69);
            c.drawRoundRect(r, radius, radius, ink);
            if (viewport != null && r.width() > Ui.dp(getContext(), 12) && r.height() > Ui.dp(getContext(), 12)) {
                ink.setColor(0xFF12161C);
                ink.setTextAlign(Paint.Align.CENTER);
                ink.setTextSize(Ui.dp(getContext(), 10));
                c.drawText(Integer.toString(i + 1), r.centerX(), r.centerY() - (ink.ascent() + ink.descent()) / 2f, ink);
            }
        }
        if (viewport != null) {
            ink.setColor(Ui.TEXT);
            ink.setStyle(Paint.Style.STROKE);
            ink.setStrokeWidth(Ui.dp(getContext(), 1.5f));
            c.drawRect(left + viewport.left * s, top + viewport.top * s,
                    left + viewport.right * s, top + viewport.bottom * s, ink);
            ink.setStyle(Paint.Style.FILL);
        }
    }

    static Workspace.Box[] copy(Workspace.Box[] src) {
        Workspace.Box[] copy = new Workspace.Box[src.length];
        for (int i = 0; i < src.length; ++i) {
            Workspace.Box b = src[i];
            copy[i] = new Workspace.Box(b.w, b.h);
            copy[i].x = b.x;
            copy[i].y = b.y;
        }
        return copy;
    }

    static void layouts(Activity a, Workspace.Box[] boxes, int w, int h, int gap, int margin,
                        boolean center, int selected, float singleX, float singleY,
                        WorkspaceDialog.Choice choice) {
        Dialog dialog = new Dialog(a, R.style.FreeSizeDialog);
        LinearLayout root = root(a, "Choose a layout");
        ScrollView scroll = new ScrollView(a);
        LinearLayout list = new LinearLayout(a);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        root.addView(scroll);
        String[] descriptions = {"Adapts to the display", "Windows side by side",
                "Windows above and below", "Combines rows and columns", "Place windows yourself"};
        for (int mode = 0; mode < Workspace.MODES.length; mode++) {
            final int option = mode;
            Workspace.Box[] trial = copy(boxes);
            Workspace canvas = new Workspace();
            canvas.layout(trial, Math.max(1, w), Math.max(1, h), gap, margin, mode, center);
            if (trial.length == 1 && mode != Workspace.FREEFORM) {
                int[] pos = Position.origin(Math.max(1, w), Math.max(1, h), trial[0].w, trial[0].h, singleX, singleY);
                trial[0].x = pos[0]; trial[0].y = pos[1];
                canvas.width = Math.max(1, w); canvas.height = Math.max(1, h);
            }
            LinearLayout row = new LinearLayout(a);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(Ui.dp(a, 6), Ui.dp(a, 4), Ui.dp(a, 6), Ui.dp(a, 4));
            row.setBackground(Ui.control(a, Ui.R_CARD, false, Ui.FILL));
            row.setSelected(mode == selected);
            row.setFocusable(true);
            String desc = mode == 3 && boxes.length < 3 ? "Combines rows and columns for 3 apps" : descriptions[mode];
            row.setContentDescription(Workspace.MODES[mode] + ". " + desc);
            row.addView(new WorkspacePreview(a, trial, canvas.width, canvas.height, -1, null),
                    new LinearLayout.LayoutParams(Ui.dp(a, 86), Ui.dp(a, 48)));
            LinearLayout labels = new LinearLayout(a);
            labels.setOrientation(LinearLayout.VERTICAL);
            labels.addView(Ui.title(a, Workspace.MODES[mode]));
            labels.addView(Ui.note(a, desc));
            row.addView(labels, Ui.weight(a, 1, 3));
            row.setOnClickListener(v -> { dialog.dismiss(); choice.pick(option); });
            list.addView(row, Ui.fillGap(a));
        }
        show(a, dialog, root, 390);
    }

    static void overview(Activity a, Workspace.Box[] boxes, int w, int h, int active,
                         RectF viewport, String[] names, WorkspaceDialog.Choice choice) {
        Dialog dialog = new Dialog(a, R.style.FreeSizeDialog);
        LinearLayout root = root(a, "Workspace overview");
        ScrollView scroll = new ScrollView(a);
        LinearLayout body = new LinearLayout(a);
        body.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(body);
        root.addView(scroll);
        body.addView(Ui.note(a, "The outline shows the visible area. Select an app to centre it."));
        WorkspacePreview preview = new WorkspacePreview(a, boxes, w, h, active, viewport);
        body.addView(preview, new LinearLayout.LayoutParams(-1, Ui.dp(a, 115)));
        for (int i = 0; i < names.length; i++) {
            final int n = i;
            View b = Ui.button(a, (i + 1) + ". " + names[i], 0, false);
            b.setOnClickListener(v -> { dialog.dismiss(); choice.pick(n); });
            body.addView(b, Ui.fillGap(a));
        }
        show(a, dialog, root, 440);
    }

    private static LinearLayout root(Activity a, String title) {
        LinearLayout root = new LinearLayout(a);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackground(Ui.glass(a, Ui.R_PANEL));
        int p = Ui.dp(a, 12);
        root.setPadding(p, p, p, p);
        root.addView(Ui.title(a, title), Ui.fillGap(a));
        return root;
    }

    private static void show(Activity a, Dialog d, LinearLayout root, int maxDp) {
        d.setContentView(root);
        int width = a.getWindowManager().getCurrentWindowMetrics().getBounds().width();
        d.getWindow().setLayout(Math.min(Ui.dp(a, maxDp), Math.max(1, width - Ui.dp(a, 24))), -2);
        Ui.showDialog(a, d);
    }
}
