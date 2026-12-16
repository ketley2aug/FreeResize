package com.freesize.app;

import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Insets;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import rikka.shizuku.Shizuku;

/**
 * App library: a compact, centred glass panel (target 11 columns x 5 rows on a 1920x1080 display) on a pure black
 * stage. Every app is its own clickable, focusable cell, so hover, pressed and D-pad focus states are per icon
 * (the v1.3 GridView only highlighted its first item and never delivered hover).
 */
public class MainActivity extends BaseActivity {
    private static final String SHIZUKU_PACKAGE = "moe.shizuku.privileged.api";
    private static final int TARGET_COLS = 11, TARGET_ROWS = 5;

    private static final class App {
        String label, lower, component;
        Bitmap icon;      // rendered once on the loader thread and reused
        View cell;        // created once, re-parented on filter / resize
    }

    private final List<App> all = new ArrayList<>();
    private final List<App> shown = new ArrayList<>();

    private FrameLayout root;
    private LinearLayout panel, banner, gridBox;
    private ScrollView scroll;
    private TextView bannerText;
    private View bannerButton;
    private EditText search;
    private int cols = -1, cellW, cellH, iconPx, panelW, panelH;

    private final Shizuku.OnBinderReceivedListener binderReceived = new Shizuku.OnBinderReceivedListener() {
        @Override public void onBinderReceived() { refreshStatus(); }
    };
    private final Shizuku.OnBinderDeadListener binderDead = new Shizuku.OnBinderDeadListener() {
        @Override public void onBinderDead() { refreshStatus(); }
    };
    private final Shizuku.OnRequestPermissionResultListener permissionResult =
            new Shizuku.OnRequestPermissionResultListener() {
                @Override public void onRequestPermissionResult(int code, int result) { refreshStatus(); }
            };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        Prefs.migrate(this);
        Shortcuts.load(this);
        getWindow().setNavigationBarColor(Ui.BG);

        root = new FrameLayout(this);
        root.setBackgroundColor(Ui.BG);
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                Insets i = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(i.left, i.top, i.right, i.bottom);
                return insets;
            }
        });

        panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(Ui.glass(this, Ui.R_PANEL));
        int pad = Ui.dp(this, Ui.PAD_PANEL);
        panel.setPadding(pad, pad, pad, Ui.dp(this, 6));
        panel.setClipToOutline(true);

        // ---- header: title, search, settings (all inside the centred panel) ----
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = Ui.text(this, Ui.T_TITLE, Ui.TEXT, true);
        brand.setText("FreeSize");
        brand.setPadding(Ui.dp(this, 4), 0, 0, 0);
        top.addView(brand, new LinearLayout.LayoutParams(0, -2, 1f));
        search = new EditText(this);
        search.setHint("Search apps");
        search.setHintTextColor(Ui.TEXT2);
        search.setTextColor(Ui.TEXT);
        search.setTextSize(Ui.T_BODY);
        search.setSingleLine();
        search.setCompoundDrawablesRelativeWithIntrinsicBounds(tinted(R.drawable.ic_search), null, null, null);
        search.setCompoundDrawablePadding(Ui.dp(this, 8));
        search.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), 0);
        search.setBackground(Ui.control(this, Ui.H_BUTTON / 2, false, Ui.FILL));
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { filter(); }
        });
        top.addView(search, new LinearLayout.LayoutParams(Ui.dp(this, 260), Ui.dp(this, Ui.H_BUTTON)));
        View settings = Ui.iconButton(this, R.drawable.ic_settings);
        settings.setContentDescription("Settings");
        settings.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(MainActivity.this, SettingsActivity.class)); }
        });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(Ui.dp(this, Ui.H_BUTTON), Ui.dp(this, Ui.H_BUTTON));
        slp.leftMargin = Ui.dp(this, 8);
        top.addView(settings, slp);
        panel.addView(top, Ui.fill());

        // ---- Shizuku problem banner (slim, only when there is a problem) ----
        banner = new LinearLayout(this);
        banner.setGravity(Gravity.CENTER_VERTICAL);
        banner.setPadding(Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 8), Ui.dp(this, 6));
        banner.setBackground(Ui.card(this));
        bannerText = Ui.note(this, "");
        bannerText.setTextSize(Ui.T_SMALL);
        bannerText.setTextColor(Ui.TEXT);
        banner.addView(bannerText, new LinearLayout.LayoutParams(0, -2, 1f));
        bannerButton = Ui.button(this, "", 0, false);
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(-2, -2);
        blp.leftMargin = Ui.dp(this, 10);
        banner.addView(bannerButton, blp);
        LinearLayout.LayoutParams bnlp = Ui.fill();
        bnlp.topMargin = Ui.dp(this, 8);
        panel.addView(banner, bnlp);

        // ---- grid ----
        scroll = new ScrollView(this);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        gridBox = new LinearLayout(this);
        gridBox.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(gridBox, new FrameLayout.LayoutParams(-1, -2));
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(-1, 0, 1f);
        glp.topMargin = Ui.dp(this, 6);
        panel.addView(scroll, glp);

        root.addView(panel, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
        // Centred panel at ~84% of the available display in both directions; recomputed on any size change.
        root.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                int aw = r - l - root.getPaddingLeft() - root.getPaddingRight();
                int ah = b - t - root.getPaddingTop() - root.getPaddingBottom();
                if (aw <= 0 || ah <= 0) return;
                int pw = Math.round(aw * 0.84f), ph = Math.round(ah * 0.84f);
                FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) panel.getLayoutParams();
                if (lp.width != pw || lp.height != ph) {
                    lp.width = pw;
                    lp.height = ph;
                    panelW = pw;
                    panelH = ph;
                    panel.setLayoutParams(lp);
                    panel.post(new Runnable() { @Override public void run() { buildGrid(true); } });
                }
            }
        });
        setContentView(root);

        Shizuku.addBinderReceivedListenerSticky(binderReceived);
        Shizuku.addBinderDeadListener(binderDead);
        Shizuku.addRequestPermissionResultListener(permissionResult);
        Diag.restoreCrash(this);
        Diag.installCrashHandler(this);
        loadApps();
    }

    private Drawable tinted(int res) {
        Drawable d = getDrawable(res).mutate();
        d.setTint(Ui.TEXT2);
        int s = Ui.dp(this, Ui.ICON);
        d.setBounds(0, 0, s, s);
        return d;
    }

    @Override protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    @Override protected void onDestroy() {
        Shizuku.removeBinderReceivedListener(binderReceived);
        Shizuku.removeBinderDeadListener(binderDead);
        Shizuku.removeRequestPermissionResultListener(permissionResult);
        super.onDestroy();
    }

    private boolean ready() {
        return Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
    }

    private void refreshStatus() {
        if (ready()) {
            banner.setVisibility(View.GONE);
            return;
        }
        banner.setVisibility(View.VISIBLE);
        if (Shizuku.pingBinder()) {
            bannerText.setText("Shizuku is running. FreeSize needs your permission to use it.");
            action("Grant permission", new Runnable() { @Override public void run() { Shizuku.requestPermission(1); } });
        } else if (getPackageManager().getLaunchIntentForPackage(SHIZUKU_PACKAGE) == null) {
            bannerText.setText("FreeSize needs Shizuku. Install it, then come back here.");
            action("Get Shizuku", new Runnable() {
                @Override public void run() {
                    start(new Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://shizuku.rikka.app/download/")));
                }
            });
        } else {
            bannerText.setText("Shizuku is not running. Turn on Wireless debugging, pair in Shizuku with the pairing code, then tap Start in Shizuku.");
            action("Open Shizuku", new Runnable() {
                @Override public void run() { start(getPackageManager().getLaunchIntentForPackage(SHIZUKU_PACKAGE)); }
            });
        }
    }

    private void action(String label, final Runnable r) {
        Ui.setLabel(bannerButton, label);
        bannerButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { r.run(); }
        });
    }

    private void start(Intent intent) {
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            startActivity(new Intent(Settings.ACTION_SETTINGS));
        }
    }

    private void open(App app) {
        if (!ready()) {
            Toast.makeText(this, "Connect Shizuku first", Toast.LENGTH_SHORT).show();
            refreshStatus();
            return;
        }
        startActivity(new Intent(this, HostActivity.class).putExtra(HostActivity.EXTRA_COMPONENT, app.component));
    }

    /** Long press (or press-and-hold with the air mouse): per-app recovery without launching the app. */
    private void menuFor(final App app) {
        Ui.dialog(this, app.label, "Window size recovery for this app.",
                new String[]{"Open", "Reset window size to " + Prefs.DEFAULT_PERCENT + "%", "Cancel"},
                new Runnable[]{
                        new Runnable() { @Override public void run() { open(app); } },
                        new Runnable() { @Override public void run() {
                            Prefs.resetSize(MainActivity.this, app.component);
                            Toast.makeText(MainActivity.this, "Window size reset to " + Prefs.DEFAULT_PERCENT + "%",
                                    Toast.LENGTH_SHORT).show();
                        } },
                        null}, -1);
    }

    private void loadApps() {
        final int px = Math.min(128, Math.max(72, Ui.dp(this, 54)));
        new Thread(new Runnable() {
            @Override public void run() {
                PackageManager pm = getPackageManager();
                Intent intent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
                final List<App> found = new ArrayList<>();
                for (ResolveInfo info : pm.queryIntentActivities(intent, 0)) {
                    String pkg = info.activityInfo.packageName;
                    if (pkg.equals(getPackageName())) continue;
                    App app = new App();
                    app.label = info.loadLabel(pm).toString();
                    app.lower = app.label.toLowerCase(Locale.getDefault());
                    app.component = new ComponentName(pkg, info.activityInfo.name).flattenToString();
                    app.icon = AppIcons.circle(info.loadIcon(pm), px); // rendered once, reused while scrolling
                    found.add(app);
                }
                Collections.sort(found, new Comparator<App>() {
                    @Override public int compare(App a, App b) { return a.lower.compareTo(b.lower); }
                });
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        all.clear();
                        all.addAll(found);
                        filter();
                    }
                });
            }
        }).start();
    }

    private void filter() {
        String q = search.getText().toString().trim().toLowerCase(Locale.getDefault());
        shown.clear();
        for (App app : all) if (app.lower.contains(q)) shown.add(app);
        buildGrid(false);
    }

    /** Lays the cells out in rows. Cells are built once per app and only re-parented afterwards. */
    private void buildGrid(boolean sizeChanged) {
        if (panelW <= 0 || panelH <= 0) return;
        float d = getResources().getDisplayMetrics().density;
        int gridW = panelW - 2 * Ui.dp(this, Ui.PAD_PANEL);
        int newCols = Math.max(4, Math.min(TARGET_COLS, (int) (gridW / (86 * d))));
        int headerH = Ui.dp(this, Ui.H_BUTTON) + Ui.dp(this, 2 * Ui.PAD_PANEL) + Ui.dp(this, 12);
        int gridH = Math.max(Ui.dp(this, 200), panelH - headerH);
        int newH = Math.max(Ui.dp(this, 84), Math.min(Ui.dp(this, 128), gridH / TARGET_ROWS));
        int newW = gridW / newCols;
        int newIcon = Math.min(Math.min(Math.round(newW * 0.56f), Math.round(newH * 0.52f)), Ui.dp(this, 60));
        boolean relayout = sizeChanged || newCols != cols || newH != cellH || newW != cellW;
        cols = newCols;
        cellW = newW;
        cellH = newH;
        iconPx = newIcon;
        if (relayout) for (App a : all) a.cell = null; // rebuild cells at the new size
        gridBox.removeAllViews();
        LinearLayout row = null;
        for (int i = 0; i < shown.size(); i++) {
            if (i % cols == 0) {
                row = new LinearLayout(this);
                gridBox.addView(row, new LinearLayout.LayoutParams(-1, cellH));
            }
            App app = shown.get(i);
            if (app.cell == null) app.cell = makeCell(app);
            if (app.cell.getParent() instanceof LinearLayout) ((LinearLayout) app.cell.getParent()).removeView(app.cell);
            row.addView(app.cell, new LinearLayout.LayoutParams(0, cellH, 1f));
        }
        if (row != null) for (int k = shown.size() % cols; k != 0 && k < cols; k++) row.addView(new View(this), new LinearLayout.LayoutParams(0, cellH, 1f));
        scroll.scrollTo(0, 0);
    }

    private View makeCell(final App app) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER_HORIZONTAL);
        item.setPadding(Ui.dp(this, 3), Ui.dp(this, 7), Ui.dp(this, 3), Ui.dp(this, 3));
        item.setBackground(Ui.control(this, Ui.R_TILE, false, 0)); // transparent idle; subtle hover; white focus ring
        item.setFocusable(true);
        item.setClickable(true);
        item.setLongClickable(true);
        ImageView icon = new ImageView(this);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setImageBitmap(app.icon);
        item.addView(icon, new LinearLayout.LayoutParams(iconPx, iconPx));
        TextView label = Ui.text(this, Ui.T_SMALL, Ui.TEXT, false);
        label.setText(app.label);
        label.setGravity(Gravity.CENTER_HORIZONTAL);
        label.setMaxLines(2);
        label.setEllipsize(android.text.TextUtils.TruncateAt.END);
        label.setPadding(0, Ui.dp(this, 5), 0, 0);
        item.addView(label, new LinearLayout.LayoutParams(-1, -2));
        item.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { open(app); }
        });
        // Troubleshooting only: logs enter/exit when diagnostics are on (never positions of anything typed).
        item.setOnHoverListener(new View.OnHoverListener() {
            @Override public boolean onHover(View v, android.view.MotionEvent e) {
                if (Diag.enabled) {
                    int a = e.getActionMasked();
                    if (a == android.view.MotionEvent.ACTION_HOVER_ENTER) Diag.add("LIB  hover enter " + app.label);
                    else if (a == android.view.MotionEvent.ACTION_HOVER_EXIT) Diag.add("LIB  hover exit " + app.label);
                }
                return false; // let the view apply its own hovered state
            }
        });
        item.setOnLongClickListener(new View.OnLongClickListener() {
            @Override public boolean onLongClick(View v) {
                menuFor(app);
                return true;
            }
        });
        return item;
    }
}
