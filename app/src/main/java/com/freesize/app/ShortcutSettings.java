package com.freesize.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Global menu-shortcut settings: remote button learning and the invisible corner hotspot. */
final class ShortcutSettings implements ShortcutLearn.Listener {
    interface Callbacks {
        void previewHotspot();
        void captureFocus(String tag);
    }

    final LinearLayout root;
    private final Context ctx;
    private final Callbacks callbacks;
    private final TextView assigned, learnMsg;
    private final View assign, test, clear, save, again, cancel, preview;
    private final Ui.Toggle remoteToggle, hotToggle;
    private final CornerPicker picker;
    private final Ui.SliderRow size, hold;
    private final LinearLayout idleButtons, learnButtons, detectedButtons;

    ShortcutSettings(Context c, Callbacks cb) {
        ctx = c;
        callbacks = cb;
        root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);

        // ---- remote button ----
        root.addView(Ui.section(c, "Remote button"));
        assigned = Ui.body(c, "");
        assigned.setPadding(Ui.dp(c, 4), 0, 0, Ui.dp(c, 6));
        root.addView(assigned, Ui.fill());
        learnMsg = Ui.body(c, "");
        learnMsg.setTextColor(Ui.ACCENT);
        learnMsg.setPadding(Ui.dp(c, 4), 0, 0, Ui.dp(c, 6));
        root.addView(learnMsg, Ui.fill());

        idleButtons = new LinearLayout(c);
        assign = Ui.button(c, "Assign remote button", R.drawable.ic_remote, false);
        assign.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { ShortcutLearn.startLearn(ShortcutSettings.this); }
        });
        test = Ui.button(c, "Test", 0, false);
        test.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                ShortcutLearn.startTest(ShortcutSettings.this, new Runnable() {
                    @Override public void run() {
                        if (callbacks != null) callbacks.captureFocus("assigned shortcut not received");
                    }
                });
            }
        });
        clear = Ui.button(c, "Clear", 0, true);
        clear.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Shortcuts.clearRemote(ctx);
                Diag.add("SC   assignment cleared");
                refresh();
            }
        });
        idleButtons.addView(assign, Ui.weight(c, 2f, 3));
        idleButtons.addView(test, Ui.weight(c, 1f, 3));
        idleButtons.addView(clear, Ui.weight(c, 1f, 3));
        root.addView(idleButtons, Ui.fill());

        learnButtons = new LinearLayout(c);
        cancel = Ui.button(c, "Cancel", 0, false);
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { ShortcutLearn.cancel(); }
        });
        learnButtons.addView(cancel, Ui.weight(c, 1f, 3));
        root.addView(learnButtons, Ui.fill());

        detectedButtons = new LinearLayout(c);
        save = Ui.button(c, "Save", 0, false);
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { ShortcutLearn.confirm(ctx); }
        });
        again = Ui.button(c, "Try again", 0, false);
        again.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { ShortcutLearn.startLearn(ShortcutSettings.this); }
        });
        View cancel2 = Ui.button(c, "Cancel", 0, false);
        cancel2.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { ShortcutLearn.cancel(); }
        });
        detectedButtons.addView(save, Ui.weight(c, 1f, 3));
        detectedButtons.addView(again, Ui.weight(c, 1f, 3));
        detectedButtons.addView(cancel2, Ui.weight(c, 1f, 3));
        root.addView(detectedButtons, Ui.fill());

        remoteToggle = new Ui.Toggle(c, "Remote button shortcut", "Press once to open the panel, again to close it.");
        remoteToggle.setListener(new Ui.Toggle.OnChange() {
            @Override public void onChange(boolean on) {
                Shortcuts.remoteEnabled = on;
                Shortcuts.saveRemote(ctx);
                refresh();
            }
        });
        LinearLayout.LayoutParams rl = Ui.fill();
        rl.topMargin = Ui.dp(c, 6);
        root.addView(remoteToggle, rl);
        TextView warn = Ui.note(ctx, "Not guaranteed: Android or the headset firmware may handle some buttons before FreeSize sees them. Use Test to check.");
        warn.setPadding(Ui.dp(c, 4), Ui.dp(c, 4), 0, 0);
        root.addView(warn, Ui.fill());

        // ---- invisible corner hotspot ----
        root.addView(Ui.section(c, "Invisible corner hotspot"));
        hotToggle = new Ui.Toggle(c, "Corner long-press", "Hold the primary button in the chosen corner. Invisible during normal use.");
        hotToggle.setListener(new Ui.Toggle.OnChange() {
            @Override public void onChange(boolean on) {
                Shortcuts.hotspotOn = on;
                Shortcuts.saveHotspot(ctx);
                refresh();
            }
        });
        root.addView(hotToggle, Ui.fillGap(c));

        LinearLayout hot = new LinearLayout(c);
        hot.setGravity(android.view.Gravity.CENTER_VERTICAL);
        picker = new CornerPicker(c);
        hot.addView(picker, new LinearLayout.LayoutParams(Ui.dp(c, 150), Ui.dp(c, 94)));
        LinearLayout sl = new LinearLayout(c);
        sl.setOrientation(LinearLayout.VERTICAL);
        sl.setPadding(Ui.dp(c, 12), 0, 0, 0);
        size = new Ui.SliderRow(c, "Hotspot size", 24, 120).unit(" dp");
        size.listen(new Ui.Slider.Listener() {
            @Override public void onChange(int v, boolean user) { Shortcuts.sizeDp = v; Shortcuts.saveHotspot(ctx); }
            @Override public void onStop(int v) { }
        });
        hold = new Ui.SliderRow(c, "Hold time", 400, 1500).unit(" ms");
        hold.listen(new Ui.Slider.Listener() {
            @Override public void onChange(int v, boolean user) { Shortcuts.holdMs = v; Shortcuts.saveHotspot(ctx); }
            @Override public void onStop(int v) { }
        });
        sl.addView(size, Ui.fill());
        sl.addView(hold, Ui.fill());
        hot.addView(sl, new LinearLayout.LayoutParams(0, -2, 1f));
        root.addView(hot, Ui.fill());

        preview = Ui.button(c, "Preview hotspot", 0, false);
        preview.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (callbacks != null) callbacks.previewHotspot(); }
        });
        LinearLayout.LayoutParams pl = Ui.fill();
        pl.topMargin = Ui.dp(c, 6);
        root.addView(preview, pl);
        TextView note = Ui.note(c, "Tap a corner or use Left/Right. A short click in the corner still reaches the app, delayed by up to the hold time. Hovering alone never triggers it. Long-pressing the black area around a window always opens the panel too.");
        note.setPadding(Ui.dp(c, 4), Ui.dp(c, 6), 0, 0);
        root.addView(note, Ui.fill());
        refresh();
    }

    @Override public void onLearnState() { refresh(); }

    void detach() { ShortcutLearn.detach(this); }

    void refresh() {
        int st = ShortcutLearn.state;
        boolean learning = st == ShortcutLearn.LEARNING || st == ShortcutLearn.TESTING;
        boolean detected = st == ShortcutLearn.DETECTED;
        boolean has = !Shortcuts.NONE.equals(Shortcuts.kind);
        assigned.setText("Assigned: " + Shortcuts.assignedSummary());
        learnMsg.setText(ShortcutLearn.message);
        learnMsg.setVisibility(ShortcutLearn.message.isEmpty() ? View.GONE : View.VISIBLE);
        Ui.setLabel(assign, has ? "Reassign" : "Assign remote button");
        test.setVisibility(has ? View.VISIBLE : View.GONE);
        clear.setVisibility(has ? View.VISIBLE : View.GONE);
        idleButtons.setVisibility(learning || detected || st == ShortcutLearn.REJECTED ? View.GONE : View.VISIBLE);
        learnButtons.setVisibility(learning ? View.VISIBLE : View.GONE);
        detectedButtons.setVisibility(detected || st == ShortcutLearn.REJECTED ? View.VISIBLE : View.GONE);
        save.setVisibility(detected ? View.VISIBLE : View.GONE);
        remoteToggle.setVisibility(has ? View.VISIBLE : View.GONE);
        remoteToggle.set(Shortcuts.remoteEnabled);
        hotToggle.set(Shortcuts.hotspotOn);
        picker.invalidate();
        size.setValue(Shortcuts.sizeDp);
        hold.setValue(Shortcuts.holdMs);
        preview.setVisibility(callbacks == null ? View.GONE : View.VISIBLE);
    }

    private static final int[] ORDER = {Shortcuts.TOP_LEFT, Shortcuts.TOP_RIGHT, Shortcuts.BOTTOM_RIGHT, Shortcuts.BOTTOM_LEFT};

    /** Miniature screen with four selectable corners. */
    private final class CornerPicker extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF screen = new RectF(), cell = new RectF();

        CornerPicker(Context c) {
            super(c);
            setFocusable(true);
            setClickable(true);
            setBackground(Ui.control(c, Ui.R_CONTROL, false, 0));
        }

        @Override protected void onDraw(Canvas canvas) {
            float d = getResources().getDisplayMetrics().density, pad = 9 * d;
            screen.set(pad, pad, getWidth() - pad, getHeight() - pad);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.5f * d);
            paint.setColor(0x99FFFFFF);
            canvas.drawRoundRect(screen, 6 * d, 6 * d, paint);
            float s = Math.min(screen.width(), screen.height()) * 0.34f;
            paint.setStyle(Paint.Style.FILL);
            for (int corner : ORDER) {
                boolean r = corner == Shortcuts.TOP_RIGHT || corner == Shortcuts.BOTTOM_RIGHT;
                boolean b = corner == Shortcuts.BOTTOM_LEFT || corner == Shortcuts.BOTTOM_RIGHT;
                float l = r ? screen.right - s : screen.left, t = b ? screen.bottom - s : screen.top;
                cell.set(l + 2.5f * d, t + 2.5f * d, l + s - 2.5f * d, t + s - 2.5f * d);
                paint.setColor(corner == Shortcuts.corner ? Ui.ACCENT : 0x33FFFFFF);
                canvas.drawRoundRect(cell, 4 * d, 4 * d, paint);
            }
        }

        private void choose(int corner) {
            Shortcuts.corner = corner;
            Shortcuts.saveHotspot(ctx);
            invalidate();
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_UP) {
                boolean right = e.getX() > getWidth() / 2f, bottom = e.getY() > getHeight() / 2f;
                choose(right ? (bottom ? Shortcuts.BOTTOM_RIGHT : Shortcuts.TOP_RIGHT)
                        : (bottom ? Shortcuts.BOTTOM_LEFT : Shortcuts.TOP_LEFT));
                performClick();
            }
            return true;
        }

        @Override public boolean onKeyDown(int code, KeyEvent e) {
            if (code != KeyEvent.KEYCODE_DPAD_LEFT && code != KeyEvent.KEYCODE_DPAD_RIGHT) return super.onKeyDown(code, e);
            int i = 0;
            for (int k = 0; k < ORDER.length; k++) if (ORDER[k] == Shortcuts.corner) i = k;
            i = (i + (code == KeyEvent.KEYCODE_DPAD_RIGHT ? 1 : ORDER.length - 1)) % ORDER.length;
            choose(ORDER[i]);
            return true;
        }
    }
}
