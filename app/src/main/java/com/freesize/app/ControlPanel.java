package com.freesize.app;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.BitmapDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * Main floating control panel. Everything fits on one compact panel without scrolling on the target 1920x1080
 * display: header, window size, three aspect-ratio rows, text/icon scaling, position / input / shortcuts, and
 * the four application actions.
 */
final class ControlPanel extends Overlay {
    // Exact grouping and order requested; 0:0 = Standard Screen (shape of the display).
    private static final String[] GROUPS = {"General", "Portrait", "Landscape"};
    private static final int[][][] RATIOS = {
            {{0, 0}, {1, 1}},
            {{9, 21}, {9, 18}, {9, 16}, {2, 3}, {3, 4}},
            {{21, 9}, {18, 9}, {16, 9}, {3, 2}, {4, 3}}};

    private final HostActivity host;
    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final TextView name,subtitle;
    private final ImageView appIcon;
    void cancelPending(){handler.removeCallbacks(apply);}
    private final Ui.SliderRow size;
    private Tile customTile;
    private final List<Tile> tiles = new ArrayList<>();
    private int pendingPct;
    private final Runnable apply = new Runnable() {
        @Override public void run() {
            host.requestWindow(host.ratioW(), host.ratioH(), pendingPct);
        }
    };

    ControlPanel(final HostActivity host) {
        super(host, 560);
        this.host = host;
        Context c = host;

        // ---- header: app icon, name, "75% · 16:9 · Center", close panel ----
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        appIcon = new ImageView(c);
        if (host.appIcon() != null) {
            int px = Ui.dp(c, 34);
            appIcon.setImageDrawable(new BitmapDrawable(c.getResources(), AppIcons.circle(host.appIcon(), px * 2)));
        }
        row.addView(appIcon, new LinearLayout.LayoutParams(Ui.dp(c, 34), Ui.dp(c, 34)));
        LinearLayout titles = new LinearLayout(c);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(Ui.dp(c, 10), 0, 0, 0);
        name = Ui.title(c, host.appLabel());
        name.setSingleLine();
        name.setEllipsize(android.text.TextUtils.TruncateAt.END);
        subtitle = Ui.note(c, "");
        subtitle.setPadding(0, Ui.dp(c, 2), 0, 0);
        titles.addView(name);
        titles.addView(subtitle);
        row.addView(titles, new LinearLayout.LayoutParams(0, -2, 1f));
        View close = Ui.iconButton(c, R.drawable.ic_close);
        close.setContentDescription("Close panel");
        close.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { hide(); }
        });
        row.addView(close);
        header.addView(row, Ui.fill());

        // ---- window size ----
        size = new Ui.SliderRow(c, "Window size", Sizing.MIN_PERCENT, Sizing.MAX_PERCENT).unit("%");
        size.listen(new Ui.Slider.Listener() {
            @Override public void onChange(int v, boolean fromUser) {
                pendingPct = v;
                handler.removeCallbacks(apply);
                handler.postDelayed(apply, 250); // keyboard / D-pad steps apply after a short pause
            }
            @Override public void onStop(int v) {
                handler.removeCallbacks(apply);
                pendingPct = v;
                apply.run();
            }
        });
        content.addView(size, Ui.fill());

        // ---- aspect ratio: one compact row per group ----
        android.graphics.Paint mp = new android.graphics.Paint();
        mp.setTextSize(Ui.T_LABEL * c.getResources().getDisplayMetrics().scaledDensity);
        float widest = 0;
        for (String gname : GROUPS) widest = Math.max(widest, mp.measureText(gname));
        final int labelW = (int) Math.ceil(widest) + Ui.dp(c, 8); // fits the longest label on one line
        for (int g = 0; g < GROUPS.length; g++) {
            LinearLayout line = new LinearLayout(c);
            line.setGravity(Gravity.CENTER_VERTICAL);
            TextView gl = Ui.note(c, GROUPS[g]);
            gl.setSingleLine();
            line.addView(gl, new LinearLayout.LayoutParams(labelW, -2));
            LinearLayout tilesRow = new LinearLayout(c);
            int slots = 0;
            for (int i = 0; i < RATIOS[g].length; i++) {
                final int rw = RATIOS[g][i][0], rh = RATIOS[g][i][1];
                Tile t = new Tile(c, rw, rh);
                t.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) {
                        host.requestWindow(rw, rh, host.percent());
                    }
                });
                tiles.add(t);
                float wgt = rw == 0 ? 2f : 1f; // "Standard Screen" gets two slots
                tilesRow.addView(t, tileLp(c, wgt));
                slots += (int) wgt;
            }
            if (g == 0) {
                customTile = new Tile(c, -1, -1);
                customTile.setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { host.openRatioPanel(); }
                });
                tilesRow.addView(customTile, tileLp(c, 1f));
                slots += 1;
            }
            if (slots < 5) tilesRow.addView(new View(c), tileLp(c, 5 - slots));
            line.addView(tilesRow, new LinearLayout.LayoutParams(0, -2, 1f));
            LinearLayout.LayoutParams lp = Ui.fill();
            lp.topMargin = Ui.dp(c, 4);
            content.addView(line, lp);
        }

        // ---- position / input / shortcuts ----
        LinearLayout settings = new LinearLayout(c);
        settings.addView(button(c, "Window position", R.drawable.ic_position, false, new Runnable() {
            @Override public void run() { host.openPositionPanel(); } }), Ui.weight(c, 1f, 3));
        settings.addView(button(c, "Input settings", R.drawable.ic_tune, false, new Runnable() {
            @Override public void run() { host.openInputMenu(); } }), Ui.weight(c, 1f, 3));
        settings.addView(button(c, "Menu shortcuts", R.drawable.ic_remote, false, new Runnable() {
            @Override public void run() { host.openShortcutPanel(); } }), Ui.weight(c, 1f, 3));
        LinearLayout.LayoutParams slp = Ui.fill();
        slp.topMargin = Ui.dp(c, 8);
        content.addView(settings, slp);

        // ---- scaling / presets ----
        LinearLayout more = new LinearLayout(c);
        more.addView(button(c, "Display scaling", R.drawable.ic_scale, false, new Runnable() {
            @Override public void run() { host.openScalingPanel(); } }), Ui.weight(c, 1f, 3));
        more.addView(button(c, "Window presets", R.drawable.ic_presets, false, new Runnable() {
            @Override public void run() { host.openPresetPanel(); } }), Ui.weight(c, 1f, 3));
        LinearLayout.LayoutParams mlp = Ui.fill();
        mlp.topMargin = Ui.dp(c, 6);
        more.addView(button(c,"Workspace",R.drawable.ic_position,false,host::workspace),Ui.weight(c,1f,3));
        content.addView(more, mlp);
        name.setOnClickListener(v->host.choose());
        appIcon.setOnClickListener(v->host.choose());
        View add=Ui.button(c,"Add app",R.drawable.ic_presets,false);
        add.setOnClickListener(v->host.library());
        row.addView(add,row.getChildCount()-1);

        // ---- application actions ----
        LinearLayout actions = new LinearLayout(c);
        actions.addView(button(c, "Back", R.drawable.ic_back, false, new Runnable() {
            @Override public void run() { hide(); host.sendBack(); } }), Ui.weight(c, 1f, 3));
        actions.addView(button(c, "Workspace Dock", R.drawable.ic_position, false, new Runnable() {
            @Override public void run() { host.openWorkspaceDock(); } }), Ui.weight(c, 1f, 3));
        actions.addView(button(c, "Restart", R.drawable.ic_restart, false, new Runnable() {
            @Override public void run() { hide(); host.restartApp(); } }), Ui.weight(c, 1f, 3));
        View closeApp = button(c, "Close App", R.drawable.ic_power, true, new Runnable() {
            @Override public void run() { host.closeSelected(); } });
        closeApp.setContentDescription("Close selected app");
        actions.addView(closeApp, Ui.weight(c, 1f, 3));
        LinearLayout.LayoutParams alp = Ui.fill();
        alp.topMargin = Ui.dp(c, 6);
        content.addView(actions, alp);
    }

    private static LinearLayout.LayoutParams tileLp(Context c, float weight) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, Ui.dp(c, Ui.H_TILE), weight);
        lp.setMargins(Ui.dp(c, 2), 0, Ui.dp(c, 2), 0);
        return lp;
    }

    private static View button(Context c, String label, int icon, boolean danger, final Runnable r) {
        View b = Ui.button(c, label, icon, danger);
        b.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { r.run(); }
        });
        return b;
    }

    @Override protected void onShow() { refresh(); }

    static boolean isBuiltIn(int w, int h) { return Ratios.isBuiltIn(w, h); }

    static String ratioName(int w, int h) { return w == 0 ? "Standard Screen" : w + ":" + h; }

    void refresh() {
        name.setText(host.appLabel()+"  ▾");
        if(host.appIcon()!=null)appIcon.setImageDrawable(new BitmapDrawable(ctx.getResources(),
                AppIcons.circle(host.appIcon(),Ui.dp(ctx,68))));
        else appIcon.setImageDrawable(null);
        int p = host.percent();
        size.setValue(p);
        subtitle.setText(p + "% · " + ratioName(host.ratioW(), host.ratioH()) + " · " + host.positionName());
        for (Tile t : tiles) t.setSelected(t.rw == host.ratioW() && t.rh == host.ratioH());
        boolean custom = !isBuiltIn(host.ratioW(), host.ratioH());
        customTile.setSelected(custom);
        if (custom && host.ratioW() > 0) customTile.shape.setAspect((float) host.ratioW() / host.ratioH());
        customTile.setLabelText(custom ? host.ratioW() + ":" + host.ratioH() : "Custom");
        float aspect = host.displayAspect();
        for (Tile t : tiles) if (t.rw == 0) t.shape.setAspect(aspect);
    }

    /** One aspect option: proportional miniature above its label. */
    private static final class Tile extends LinearLayout {
        final int rw, rh;
        final Shape shape;
        TextView label;
        void setLabelText(String t) { label.setText(t); }

        Tile(Context c, int rw, int rh) {
            super(c);
            this.rw = rw;
            this.rh = rh;
            setOrientation(VERTICAL);
            setGravity(Gravity.CENTER);
            setPadding(Ui.dp(c, 2), Ui.dp(c, 5), Ui.dp(c, 2), Ui.dp(c, 4));
            setBackground(Ui.control(c, Ui.R_TILE, false, Ui.FILL));
            setFocusable(true);
            setClickable(true);
            shape = new Shape(c, rw <= 0 ? 1.78f : (float) rw / rh);
            addView(shape, new LayoutParams(-1, Ui.dp(c, 24)));
            label = Ui.text(c, Ui.T_SMALL, Ui.TEXT, true);
            label.setText(rw < 0 ? "Custom" : rw == 0 ? "Standard Screen" : rw + ":" + rh);
            label.setSingleLine();
            label.setGravity(Gravity.CENTER);
            label.setPadding(0, Ui.dp(c, 3), 0, 0);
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
                float box = getHeight();
                float w = aspect >= 1 ? box : box * aspect, h = aspect >= 1 ? box / aspect : box;
                float cx = getWidth() / 2f, cy = getHeight() / 2f, rad = 3 * getResources().getDisplayMetrics().density;
                r.set(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2);
                paint.setColor(Tile.this.isSelected() ? Ui.ACCENT : 0xFFB4BAC6);
                canvas.drawRoundRect(r, rad, rad, paint);
            }
        }
    }
}
