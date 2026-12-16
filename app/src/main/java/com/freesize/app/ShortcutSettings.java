package com.freesize.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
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
    private final TextView assigned, learnMsg, sizeLabel, holdLabel;
    private final View assign, test, clear, save, again, cancel, preview;
    private final Ui.Toggle remoteToggle, hotToggle;
    private final CornerPicker picker;
    private final SeekBar size, hold;
    private final LinearLayout idleButtons, learnButtons, detectedButtons;

    ShortcutSettings(Context c, Callbacks cb) {
        ctx = c;
        callbacks = cb;
        root = new LinearLayout(c);
        root.setOrientation(LinearLayout.VERTICAL);

        TextView scope = Ui.note(c, "These settings are global and apply to every app. Long-pressing the black area around a window always opens the panel too.");
        root.addView(scope, Ui.fill());

        root.addView(Ui.section(c, "Remote button"));
        assigned = Ui.body(c, "");
        assigned.setPadding(Ui.dp(c, 4), 0, 0, Ui.dp(c, 8));
        root.addView(assigned, Ui.fill());
        learnMsg = Ui.body(c, "");
        learnMsg.setTextColor(Ui.ACCENT);
        learnMsg.setPadding(Ui.dp(c, 4), 0, 0, Ui.dp(c, 8));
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
        idleButtons.addView(assign, Ui.weight(c, 2f, 4));
        idleButtons.addView(test, Ui.weight(c, 1f, 4));
        idleButtons.addView(clear, Ui.weight(c, 1f, 4));
        root.addView(idleButtons, Ui.fill());

        learnButtons = new LinearLayout(c);
        cancel = Ui.button(c, "Cancel", 0, false);
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { ShortcutLearn.cancel(); }
        });
        learnButtons.addView(cancel, Ui.weight(c, 1f, 4));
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
        detectedButtons.addView(save, Ui.weight(c, 1f, 4));
        detectedButtons.addView(again, Ui.weight(c, 1f, 4));
        detectedButtons.addView(cancel2, Ui.weight(c, 1f, 4));
        root.addView(detectedButtons, Ui.fill());

        Ui.gap(root, 8);
        remoteToggle = new Ui.Toggle(c, "Remote button shortcut", "Press once to open the panel, again to close it.");
        remoteToggle.setListener(new Ui.Toggle.OnChange() {
            @Override public void onChange(boolean on) {
                Shortcuts.remoteEnabled = on;
                Shortcuts.saveRemote(ctx);
                refresh();
            }
        });
        root.addView(remoteToggle, Ui.fill());
        root.addView(Ui.note(ctx, "Not guaranteed: Android or the headset firmware may handle some buttons before FreeSize sees them. Use Test to check."),
                Ui.fill());

        root.addView(Ui.section(c, "Invisible corner hotspot"));
        hotToggle = new Ui.Toggle(c, "Corner long-press", "Hold the primary button in the chosen corner. Nothing is drawn on screen.");
        hotToggle.setListener(new Ui.Toggle.OnChange() {
            @Override public void onChange(boolean on) {
                Shortcuts.hotspotOn = on;
                Shortcuts.saveHotspot(ctx);
                refresh();
            }
        });
        root.addView(hotToggle, Ui.fill());
        Ui.gap(root, 10);
        TextView cornerLabel = Ui.body(c, "Corner");
        cornerLabel.setPadding(Ui.dp(c, 4), 0, 0, Ui.dp(c, 6));
        root.addView(cornerLabel);
        picker = new CornerPicker(c);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(Ui.dp(c, 240), Ui.dp(c, 140));
        plp.gravity = android.view.Gravity.CENTER_HORIZONTAL;
        root.addView(picker, plp);
        root.addView(Ui.note(c, "Tap a corner, or use Left and Right."), Ui.fill());

        sizeLabel = Ui.body(c, "");
        sizeLabel.setPadding(Ui.dp(c, 4), Ui.dp(c, 12), 0, 0);
        root.addView(sizeLabel);
        size = Ui.slider(c);
        size.setMax(96); // 24..120 dp
        size.setOnSeekBarChangeListener(new Seek() {
            @Override void set(int p) { Shortcuts.sizeDp = p + 24; }
        });
        root.addView(size, Ui.fill());
        holdLabel = Ui.body(c, "");
        holdLabel.setPadding(Ui.dp(c, 4), Ui.dp(c, 4), 0, 0);
        root.addView(holdLabel);
        hold = Ui.slider(c);
        hold.setMax(1100); // 400..1500 ms
        hold.setOnSeekBarChangeListener(new Seek() {
            @Override void set(int p) { Shortcuts.holdMs = p + 400; }
        });
        root.addView(hold, Ui.fill());
        preview = Ui.button(c, "Preview hotspot", 0, false);
        preview.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { if (callbacks != null) callbacks.previewHotspot(); }
        });
        root.addView(preview, Ui.fill());
        root.addView(Ui.note(c, "A short click in the corner still reaches the app, delayed by up to the hold time. Hovering alone never triggers it."),
                Ui.fill());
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
        size.setProgress(Shortcuts.sizeDp - 24);
        hold.setProgress(Shortcuts.holdMs - 400);
        labels();
        preview.setVisibility(callbacks == null ? View.GONE : View.VISIBLE);
    }

    private void labels() {
        sizeLabel.setText("Hotspot size  " + Shortcuts.sizeDp + " dp");
        holdLabel.setText("Hold time  " + Shortcuts.holdMs + " ms");
    }

    private abstract class Seek implements SeekBar.OnSeekBarChangeListener {
        abstract void set(int progress);
        @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
            if (!fromUser) return;
            set(progress);
            Shortcuts.saveHotspot(ctx);
            labels();
        }
        @Override public void onStartTrackingTouch(SeekBar bar) { }
        @Override public void onStopTrackingTouch(SeekBar bar) { }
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
            float d = getResources().getDisplayMetrics().density, pad = 14 * d;
            screen.set(pad, pad, getWidth() - pad, getHeight() - pad);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(2 * d);
            paint.setColor(0xFFB9BFCA);
            canvas.drawRoundRect(screen, 8 * d, 8 * d, paint);
            float s = Math.min(screen.width(), screen.height()) * 0.34f;
            paint.setStyle(Paint.Style.FILL);
            for (int corner : ORDER) {
                boolean r = corner == Shortcuts.TOP_RIGHT || corner == Shortcuts.BOTTOM_RIGHT;
                boolean b = corner == Shortcuts.BOTTOM_LEFT || corner == Shortcuts.BOTTOM_RIGHT;
                float l = r ? screen.right - s : screen.left, t = b ? screen.bottom - s : screen.top;
                cell.set(l + 3 * d, t + 3 * d, l + s - 3 * d, t + s - 3 * d);
                paint.setColor(corner == Shortcuts.corner ? Ui.ACCENT : 0x33FFFFFF);
                canvas.drawRoundRect(cell, 6 * d, 6 * d, paint);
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
