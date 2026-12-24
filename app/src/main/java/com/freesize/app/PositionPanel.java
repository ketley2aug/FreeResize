package com.freesize.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Window Position: 3x3 preset pad with a live miniature, fine sliders for custom positions, and Reset. */
final class PositionPanel extends Overlay {
    private final HostActivity host;
    private final Pad pad;
    private final LinearLayout actions;
    private final TextView name, note;
    private final Ui.SliderRow sx, sy;

    PositionPanel(final HostActivity host) {
        super(host, 500);
        this.host = host;
        Context c = host;
        subHeader("Window Position", "Position the selected app. Drag windows in Edit layout.", new View.OnClickListener() {
            @Override public void onClick(View v) { host.backToPanel(); }
        });

        LinearLayout top = new LinearLayout(c);
        top.setGravity(Gravity.CENTER_VERTICAL);
        pad = new Pad(c);
        top.addView(pad, new LinearLayout.LayoutParams(Ui.dp(c, 250), Ui.dp(c, 141)));
        LinearLayout side = new LinearLayout(c);
        side.setOrientation(LinearLayout.VERTICAL);
        side.setPadding(Ui.dp(c, 14), 0, 0, 0);
        name = Ui.title(c, "");
        side.addView(name);
        note = Ui.note(c, "");
        note.setPadding(0, Ui.dp(c, 4), 0, Ui.dp(c, 8));
        side.addView(note);
        View reset = Ui.button(c, "Reset position", R.drawable.ic_restart, false);
        reset.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { host.setPosition(Position.CENTER, Position.CENTER, true); refresh(); }
        });
        side.addView(reset, Ui.fill());
        top.addView(side, new LinearLayout.LayoutParams(0, -2, 1f));
        content.addView(top, Ui.fill());

        sx = new Ui.SliderRow(c, "Horizontal", 0, 100).unit("%");
        sx.listen(new Ui.Slider.Listener() {
            @Override public void onChange(int v, boolean user) { host.setPosition(v / 100f, host.posY(), false); sync(false); }
            @Override public void onStop(int v) { host.setPosition(v / 100f, host.posY(), true); sync(true); }
        });
        sy = new Ui.SliderRow(c, "Vertical", 0, 100).unit("%");
        sy.listen(new Ui.Slider.Listener() {
            @Override public void onChange(int v, boolean user) { host.setPosition(host.posX(), v / 100f, false); sync(false); }
            @Override public void onStop(int v) { host.setPosition(host.posX(), v / 100f, true); sync(true); }
        });
        LinearLayout.LayoutParams lp = Ui.fill();
        lp.topMargin = Ui.dp(c, 8);
        content.addView(sx, lp);
        content.addView(sy, Ui.fill());
        actions=new LinearLayout(c);
        content.addView(actions,Ui.fillGap(c));
    }

    @Override protected void onShow() {
        actions.removeAllViews();
        View edit=Ui.button(ctx,host.editingLayout()?"Finish editing":"Edit layout",R.drawable.ic_position,false);
        edit.setOnClickListener(v->host.toggleEdit());
        actions.addView(edit,Ui.weight(ctx,1,3));
        View maximize=Ui.button(ctx,host.isMaximized()?"Restore size":"Maximize",R.drawable.ic_scale,false);
        maximize.setOnClickListener(v->host.toggleMaximize());
        actions.addView(maximize,Ui.weight(ctx,1,3));
        refresh();
    }
    @Override void hide(){super.hide();host.invalidateOutline();}

    void refresh() {
        sx.setValue(Math.round(host.posX() * 100));
        sy.setValue(Math.round(host.posY() * 100));
        sync(false);
    }

    private void sync(boolean fromSliderStop) {
        if(fromSliderStop){refresh();return;}
        name.setText(host.positionName());
        note.setText(host.positionNote());
        pad.invalidate();
    }

    /** Miniature display showing the real window rectangle at its current position; click a third to choose a preset. */
    private final class Pad extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF screen = new RectF(), win = new RectF();
        private int focusPreset = 4;

        Pad(Context c) {
            super(c);
            setFocusable(true);
            setClickable(true);
            setBackground(Ui.control(c, Ui.R_CONTROL, false, 0));
        }

        @Override protected void drawableStateChanged() { super.drawableStateChanged(); invalidate(); }

        @Override protected void onDraw(Canvas canvas) {
            float d = getResources().getDisplayMetrics().density, pad = 8 * d;
            screen.set(pad, pad, getWidth() - pad, getHeight() - pad);
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(0xFF000000);
            canvas.drawRoundRect(screen, 6 * d, 6 * d, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.5f * d);
            paint.setColor(0x88FFFFFF);
            canvas.drawRoundRect(screen, 6 * d, 6 * d, paint);
            // nine preset dots
            paint.setStyle(Paint.Style.FILL);
            int cur = host.positionPreset();
            for (int p = 0; p < 9; p++) {
                float cx = screen.left + screen.width() * (p % 3 * 2 + 1) / 6f, cy = screen.top + screen.height() * (p / 3 * 2 + 1) / 6f;
                paint.setColor(p == cur ? Ui.ACCENT : (isFocused() && p == focusPreset ? 0xFFFFFFFF : 0x44FFFFFF));
                canvas.drawCircle(cx, cy, (p == cur ? 3.2f : 2.4f) * d, paint);
            }
            // the actual window
            float[] f = host.windowFraction();
            float ww = screen.width() * f[0], wh = screen.height() * f[1];
            float x = screen.left + (screen.width() - ww) * host.posX(), y = screen.top + (screen.height() - wh) * host.posY();
            win.set(x, y, x + ww, y + wh);
            paint.setColor(0x558DB8F2);
            canvas.drawRoundRect(win, 3 * d, 3 * d, paint);
            paint.setStyle(Paint.Style.STROKE);
            paint.setStrokeWidth(1.5f * d);
            paint.setColor(Ui.ACCENT);
            canvas.drawRoundRect(win, 3 * d, 3 * d, paint);
        }

        @Override public boolean onTouchEvent(MotionEvent e) {
            if (e.getActionMasked() == MotionEvent.ACTION_UP && screen.width() > 0) {
                int col = (int) Math.max(0, Math.min(2, (e.getX() - screen.left) / (screen.width() / 3f)));
                int row = (int) Math.max(0, Math.min(2, (e.getY() - screen.top) / (screen.height() / 3f)));
                choose(row * 3 + col);
                performClick();
            }
            return true;
        }

        private void choose(int preset) {
            focusPreset = preset;
            host.setPosition(Position.presetX(preset), Position.presetY(preset), true);
            refresh();
        }

        @Override public boolean onKeyDown(int code, KeyEvent e) {
            int p = host.positionPreset() < 0 ? focusPreset : host.positionPreset(), col = p % 3, row = p / 3;
            switch (code) {
                case KeyEvent.KEYCODE_DPAD_LEFT: if (col == 0) return super.onKeyDown(code, e); col--; break;
                case KeyEvent.KEYCODE_DPAD_RIGHT: if (col == 2) return super.onKeyDown(code, e); col++; break;
                case KeyEvent.KEYCODE_DPAD_UP: if (row == 0) return super.onKeyDown(code, e); row--; break;
                case KeyEvent.KEYCODE_DPAD_DOWN: if (row == 2) return super.onKeyDown(code, e); row++; break;
                default: return super.onKeyDown(code, e);
            }
            choose(row * 3 + col);
            return true;
        }
    }
}
