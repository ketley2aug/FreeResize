package com.freesize.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Main floating control panel: window size, aspect ratio, scaling, settings entries, app actions. */
final class ControlPanel extends Overlay {
    // Exact grouping and order requested; 0:0 = Standard Screen (shape of the display).
    private static final String[] GROUPS = {"General", "Portrait", "Landscape"};
    private static final int[][][] RATIOS = {
            {{0, 0}, {1, 1}},
            {{9, 21}, {9, 18}, {9, 16}, {2, 3}, {3, 4}},
            {{21, 9}, {18, 9}, {16, 9}, {3, 2}, {4, 3}}};

    private final HostActivity host;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final TextView subtitle, sizeValue;
    private final SeekBar slider;
    private final Ui.Toggle scaleToggle;
    private final List<Tile> tiles = new ArrayList<>();
    private int pendingPct;
    private final Runnable apply = new Runnable() {
        @Override public void run() {
            host.requestWindow(host.ratioW(), host.ratioH(), pendingPct, host.scaleContent());
        }
    };

    ControlPanel(final HostActivity host) {
        super(host, 600);
        this.host = host;
        Context c = host;

        LinearLayout header = new LinearLayout(c);
        header.setGravity(Gravity.CENTER_VERTICAL);
        ImageView appIcon = new ImageView(c);
        if (host.appIcon() != null) appIcon.setImageDrawable(host.appIcon());
        header.addView(appIcon, new LinearLayout.LayoutParams(Ui.dp(c, 48), Ui.dp(c, 48)));
        LinearLayout titles = new LinearLayout(c);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(Ui.dp(c, 14), 0, 0, 0);
        TextView name = Ui.text(c, Ui.T_HEAD, Ui.TEXT, true);
        name.setText(host.appLabel());
        name.setSingleLine();
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        subtitle = Ui.text(c, Ui.T_SMALL, Ui.TEXT2, false);
        subtitle.setPadding(0, Ui.dp(c, 4), 0, 0);
        titles.addView(name);
        titles.addView(subtitle);
        header.addView(titles, new LinearLayout.LayoutParams(0, -2, 1f));
        View close = Ui.iconButton(c, R.drawable.ic_close);
        close.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { hide(); }
        });
        header.addView(close);
        content.addView(header, Ui.fill());

        content.addView(Ui.section(c, "Window size"));
        LinearLayout sizeRow = new LinearLayout(c);
        sizeRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView sizeLabel = Ui.body(c, "Size");
        sizeRow.addView(sizeLabel, new LinearLayout.LayoutParams(0, -2, 1f));
        sizeValue = Ui.text(c, Ui.T_BODY, Ui.ACCENT, true);
        sizeRow.addView(sizeValue);
        sizeRow.setPadding(Ui.dp(c, 4), 0, Ui.dp(c, 4), 0);
        content.addView(sizeRow, Ui.fill());
        slider = Ui.slider(c);
        slider.setMax(Sizing.MAX_PERCENT - Sizing.MIN_PERCENT);
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (!fromUser) return;
                pendingPct = progress + Sizing.MIN_PERCENT;
                sizeValue.setText(pendingPct + "%");
                handler.removeCallbacks(apply);
                handler.postDelayed(apply, 250); // keyboard / D-pad steps apply after a short pause
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) {
                handler.removeCallbacks(apply);
                pendingPct = bar.getProgress() + Sizing.MIN_PERCENT;
                apply.run();
            }
        });
        content.addView(slider, Ui.fill());

        content.addView(Ui.section(c, "Aspect ratio"));
        for (int g = 0; g < GROUPS.length; g++) {
            TextView gl = Ui.note(c, GROUPS[g]);
            gl.setPadding(Ui.dp(c, 4), Ui.dp(c, 6), 0, Ui.dp(c, 6));
            content.addView(gl);
            LinearLayout row = new LinearLayout(c);
            for (int i = 0; i < 5; i++) {
                if (i < RATIOS[g].length) {
                    final int rw = RATIOS[g][i][0], rh = RATIOS[g][i][1];
                    Tile t = new Tile(c, rw, rh);
                    t.setOnClickListener(new View.OnClickListener() {
                        @Override public void onClick(View v) {
                            host.requestWindow(rw, rh, host.percent(), host.scaleContent());
                        }
                    });
                    tiles.add(t);
                    row.addView(t, Ui.weight(c, 1f, 3));
                } else {
                    row.addView(new View(c), Ui.weight(c, 1f, 3));
                }
            }
            content.addView(row, Ui.fill());
        }

        content.addView(Ui.section(c, "Text and icons"));
        scaleToggle = new Ui.Toggle(c, "Scale with window", "Smaller windows show proportionally smaller text and icons.");
        scaleToggle.setListener(new Ui.Toggle.OnChange() {
            @Override public void onChange(boolean on) {
                host.requestWindow(host.ratioW(), host.ratioH(), host.percent(), on);
            }
        });
        content.addView(scaleToggle, Ui.fill());

        content.addView(Ui.section(c, "Settings"));
        LinearLayout settings = new LinearLayout(c);
        View input = Ui.button(c, "Input settings", R.drawable.ic_tune, false);
        input.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { host.openInputMenu(); }
        });
        View shortcuts = Ui.button(c, "Menu shortcuts", R.drawable.ic_remote, false);
        shortcuts.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { host.openShortcutPanel(); }
        });
        settings.addView(input, Ui.weight(c, 1f, 4));
        settings.addView(shortcuts, Ui.weight(c, 1f, 4));
        content.addView(settings, Ui.fill());

        content.addView(Ui.section(c, "Application"));
        LinearLayout a1 = new LinearLayout(c), a2 = new LinearLayout(c);
        View back = Ui.button(c, "Back", R.drawable.ic_back, false);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { hide(); host.sendBack(); }
        });
        View home = Ui.button(c, "Home", R.drawable.ic_home, false);
        home.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { hide(); host.goHome(); }
        });
        View restart = Ui.button(c, "Restart app", R.drawable.ic_restart, false);
        restart.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { hide(); host.restartApp(); }
        });
        View exit = Ui.button(c, "Exit", R.drawable.ic_power, true);
        exit.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { host.finish(); }
        });
        a1.addView(back, Ui.weight(c, 1f, 4));
        a1.addView(home, Ui.weight(c, 1f, 4));
        a2.addView(restart, Ui.weight(c, 1f, 4));
        a2.addView(exit, Ui.weight(c, 1f, 4));
        content.addView(a1, Ui.fill());
        Ui.gap(content, 8);
        content.addView(a2, Ui.fill());
    }

    @Override protected void onShow() { refresh(); }

    static String ratioName(int w, int h) { return w == 0 ? "Standard Screen" : w + ":" + h; }

    void refresh() {
        int p = host.percent();
        slider.setProgress(p - Sizing.MIN_PERCENT);
        sizeValue.setText(p + "%");
        subtitle.setText(p + "% · " + ratioName(host.ratioW(), host.ratioH()));
        for (Tile t : tiles) t.setSelected(t.rw == host.ratioW() && t.rh == host.ratioH());
        scaleToggle.set(host.scaleContent());
        float aspect = host.displayAspect();
        for (Tile t : tiles) if (t.rw == 0) t.shape.setAspect(aspect);
    }

    /** One aspect option: proportional miniature + label. */
    private static final class Tile extends LinearLayout {
        final int rw, rh;
        final Shape shape;

        Tile(Context c, int rw, int rh) {
            super(c);
            this.rw = rw;
            this.rh = rh;
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER_HORIZONTAL);
            setPadding(Ui.dp(c, 4), Ui.dp(c, 10), Ui.dp(c, 4), Ui.dp(c, 8));
            setMinimumHeight(Ui.dp(c, 96));
            setBackground(Ui.control(c, Ui.R_CONTROL, false, 0x14FFFFFF));
            setFocusable(true);
            setClickable(true);
            shape = new Shape(c, rw == 0 ? 1.78f : (float) rw / rh);
            addView(shape, new LayoutParams(Ui.dp(c, 52), Ui.dp(c, 52)));
            TextView label = Ui.text(c, Ui.T_SMALL, Ui.TEXT, true);
            label.setText(rw == 0 ? "Standard Screen" : rw + ":" + rh);
            label.setGravity(Gravity.CENTER);
            label.setPadding(0, Ui.dp(c, 6), 0, 0);
            addView(label, new LayoutParams(-1, -2));
        }

        @Override public void setSelected(boolean s) {
            super.setSelected(s);
            shape.invalidate();
        }

        private final class Shape extends View {
            private float aspect;
            private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
            private final RectF r = new RectF();

            Shape(Context c, float aspect) { super(c); this.aspect = aspect; }

            void setAspect(float a) { aspect = a; invalidate(); }

            @Override protected void onDraw(Canvas canvas) {
                float box = Math.min(getWidth(), getHeight()) * 0.92f;
                float w = aspect >= 1 ? box : box * aspect, h = aspect >= 1 ? box / aspect : box;
                float cx = getWidth() / 2f, cy = getHeight() / 2f;
                r.set(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2);
                paint.setColor(Tile.this.isSelected() ? Ui.ACCENT : 0xFFB9BFCA);
                canvas.drawRoundRect(r, 4 * getResources().getDisplayMetrics().density,
                        4 * getResources().getDisplayMetrics().density, paint);
            }
        }
    }
}
