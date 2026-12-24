package com.freesize.app;

import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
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
    private static final int TARGET_ROWS = 5;

    private static final class App {
        String label, lower, component;
        long updated;
        Bitmap icon;      // rendered once on the loader thread and reused
        View cell;        // created once, re-parented on filter / resize
    }

    private final List<LibraryMerge.Entry> entries = new ArrayList<>();   // installed launcher apps (entry.tag = App)
    private final List<App> all = new ArrayList<>();
    private final List<App> shown = new ArrayList<>();
    // Only the picker represents a live Host. Never mark the last-workspace history as running.
    private final java.util.Set<String> openPackages = new java.util.HashSet<>();

    private FrameLayout root;
    private LinearLayout panel, banner, gridBox;
    private ScrollView scroll;
    private TextView bannerText;
    private View bannerButton;
    private EditText search;
    private int tab;                       // 0 All, 1 Favourites, 2 Recent
    private final View[] tabViews = new View[3];
    private View clearRecent;
    private boolean scanning, rescan;
    private long pkgSeq;
    private int appliedOpacity, appliedAccent;
    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable scanLater = new Runnable() { @Override public void run() { scanApps(); } };
    private final BroadcastReceiver packageReceiver = new BroadcastReceiver() {
        @Override public void onReceive(Context c, Intent i) {
            // An update arrives as REMOVED (replacing) + ADDED + REPLACED: treat it as one change, not an uninstall.
            if (Intent.ACTION_PACKAGE_REMOVED.equals(i.getAction()) && i.getBooleanExtra(Intent.EXTRA_REPLACING, false)) return;
            scheduleScan();
        }
    };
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
        appliedOpacity = Appearance.opacity;
        appliedAccent = Appearance.accentIndex;
        Prefs.migrate(this);
        Shortcuts.load(this);
        if (getIntent().getBooleanExtra("pick", false)) {
            for (String id : AppLists.parse(Prefs.safeString(Prefs.get(this), "ws.ids"))) {
                ComponentName cn = ComponentName.unflattenFromString(id);
                if (cn != null) openPackages.add(cn.getPackageName());
            }
        }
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
        brand.setPadding(Ui.dp(this, 4), 0, Ui.dp(this, 16), 0);
        top.addView(brand, new LinearLayout.LayoutParams(-2, -2));
        String[] tabNames = {"All Apps", "Favourites", "Recent"};
        for (int t = 0; t < 3; t++) {
            final int idx = t;
            View chip = Ui.chip(this, tabNames[t]);
            chip.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { selectTab(idx); }
            });
            tabViews[t] = chip;
            LinearLayout.LayoutParams tl = new LinearLayout.LayoutParams(-2, Ui.dp(this, 32));
            tl.rightMargin = Ui.dp(this, 4);
            top.addView(chip, tl);
        }
        tabViews[0].setSelected(true);
        clearRecent = Ui.chip(this, "Clear");
        clearRecent.setVisibility(View.GONE);
        clearRecent.setContentDescription("Clear recent apps");
        clearRecent.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { confirmClearRecent(); }
        });
        top.addView(clearRecent, new LinearLayout.LayoutParams(-2, Ui.dp(this, 32)));
        top.addView(new View(this), new LinearLayout.LayoutParams(0, 1, 1f));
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
        // The add-app picker remains unchanged; named workspaces belong to the main library.
        if (!getIntent().getBooleanExtra("pick", false)) {
            LinearLayout savedRow = new LinearLayout(this);
            View saved = Ui.chip(this, "Saved Workspaces");
            saved.setOnClickListener(v -> SavedWorkspacePanel.show(this, null, this::openSavedWorkspace));
            savedRow.addView(saved);
            LinearLayout.LayoutParams savedLp = Ui.fill();
            savedLp.topMargin = Ui.dp(this, 6);
            panel.addView(savedRow, savedLp);
        }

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
                    panel.post(new Runnable() { @Override public void run() { buildGrid(true, true); } });
                }
            }
        });
        setContentView(root);

        Shizuku.addBinderReceivedListenerSticky(binderReceived);
        Shizuku.addBinderDeadListener(binderDead);
        Shizuku.addRequestPermissionResultListener(permissionResult);
        Diag.restoreCrash(this);
        Diag.installCrashHandler(this);
        scanApps();
    }

    private Drawable tinted(int res) {
        Drawable d = getDrawable(res).mutate();
        d.setTint(Ui.TEXT2);
        int s = Ui.dp(this, Ui.ICON);
        d.setBounds(0, 0, s, s);
        return d;
    }

    @Override protected void onStart() {
        super.onStart();
        IntentFilter f = new IntentFilter();
        f.addAction(Intent.ACTION_PACKAGE_ADDED);
        f.addAction(Intent.ACTION_PACKAGE_REMOVED);
        f.addAction(Intent.ACTION_PACKAGE_CHANGED);
        f.addAction(Intent.ACTION_PACKAGE_REPLACED);
        f.addDataScheme("package");
        registerReceiver(packageReceiver, f);   // only while visible: no background service, no polling
    }

    @Override protected void onStop() {
        try { unregisterReceiver(packageReceiver); } catch (RuntimeException ignored) { }
        handler.removeCallbacks(scanLater);
        super.onStop();
    }

    @Override protected void onResume() {
        super.onResume();
        refreshStatus();
        Appearance.load(this);
        if (Appearance.opacity != appliedOpacity || Appearance.accentIndex != appliedAccent) {
            Ui.refreshPalette();
            recreate();   // Appearance changed in Settings
            return;
        }
        checkPackageChanges();
        if (tab != 0) filter(true);  // Recent / Favourites may have changed while a hosted app was open
    }

    private void scheduleScan() {
        handler.removeCallbacks(scanLater);
        handler.postDelayed(scanLater, 650);   // debounce bursts of broadcasts
    }

    /** Cheap foreground check: asks Android only what changed since last time; no scan when nothing did. */
    private void checkPackageChanges() {
        try {
            android.content.pm.ChangedPackages cp = getPackageManager().getChangedPackages((int) pkgSeq);
            if (cp != null) {
                pkgSeq = cp.getSequenceNumber();
                if (!cp.getPackageNames().isEmpty()) scheduleScan();
            }
        } catch (RuntimeException e) {
            scheduleScan();
        }
    }

    private void selectTab(int t) {
        tab = t;
        for (int i = 0; i < 3; i++) tabViews[i].setSelected(i == t);
        clearRecent.setVisibility(t == 2 ? View.VISIBLE : View.GONE);
        filter(false);
    }

    private void confirmClearRecent() {
        Ui.dialog(this, "Clear recent apps?", "This only empties the Recent list. Apps and their settings are not touched.",
                new String[]{"Clear", "Cancel"},
                new Runnable[]{new Runnable() { @Override public void run() {
                    Prefs.get(MainActivity.this).edit().remove("g.recent").apply();
                    filter(false);
                } }, null}, -1);
    }

    @Override protected void onDestroy() {
        Shizuku.removeBinderReceivedListener(binderReceived);
        Shizuku.removeBinderDeadListener(binderDead);
        Shizuku.removeRequestPermissionResultListener(permissionResult);
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    private boolean ready() {
        return Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
    }

    private boolean checkedRestore;
    private void refreshStatus() {
        if (ready()) {
            banner.setVisibility(View.GONE);
            if(!checkedRestore && isTaskRoot() && !getIntent().getBooleanExtra("pick",false)){
                checkedRestore=true;
                android.content.SharedPreferences p=Prefs.get(this);
                if(p.getBoolean("ws.restore",false)){
                    java.util.List<String> ids=AppLists.parse(Prefs.safeString(p,"ws.ids"));
                    String selected=p.getString("ws.selected","");
                    if(ids.contains(selected)){ids.remove(selected);ids.add(0,selected);}
                    for(String id:ids){
                        android.content.ComponentName cn=android.content.ComponentName.unflattenFromString(id);
                        try{
                            if(cn!=null && getPackageManager().getActivityInfo(cn,0).exported){
                                startActivity(new Intent(this,HostActivity.class).putExtra(HostActivity.EXTRA_COMPONENT,id).putExtra("restore",true));
                                break;
                            }
                        }catch(Exception e){Diag.err("restore launcher",e);}
                    }
                }
            }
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

    private void openSavedWorkspace(NamedWorkspaces.Snapshot snapshot) {
        if (!ready()) {
            Toast.makeText(this, "Connect Shizuku first", Toast.LENGTH_SHORT).show();
            refreshStatus();
            return;
        }
        String first = SavedWorkspacePanel.firstAvailable(this, snapshot);
        if (first == null) {
            Toast.makeText(this, "No saved apps are available to restore.", Toast.LENGTH_SHORT).show();
            return;
        }
        startActivity(new Intent(this, HostActivity.class).putExtra(HostActivity.EXTRA_COMPONENT, first)
                .putExtra(HostActivity.EXTRA_NAMED_WORKSPACE, NamedWorkspaces.serialize(
                        Collections.singletonList(snapshot))));
    }

    private void open(App app) {
        if (!ready()) {
            Toast.makeText(this, "Connect Shizuku first", Toast.LENGTH_SHORT).show();
            refreshStatus();
            return;
        }
        if (getIntent().getBooleanExtra("pick", false)) {
            setResult(RESULT_OK, new Intent().putExtra(HostActivity.EXTRA_COMPONENT, app.component));
            finish();
            return;
        }
        startActivity(new Intent(this, HostActivity.class).putExtra(HostActivity.EXTRA_COMPONENT, app.component));
    }

    /** Long press (or press-and-hold with the air mouse): favourites, presets and per-app recovery. */
    private void menuFor(final App app) {
        final List<String> favs = AppLists.parse(Prefs.safeString(Prefs.get(this), "g.favs"));
        final boolean isFav = favs.contains(app.component);
        final List<Presets.Preset> presets = Presets.parse(Prefs.safeString(Prefs.get(this), app.component + "/presets"), null);
        List<String> labels = new ArrayList<>();
        final List<Runnable> actions = new ArrayList<>();
        labels.add("Open");
        actions.add(new Runnable() { @Override public void run() { open(app); } });
        labels.add(isFav ? "Remove from Favourites" : "Add to Favourites");
        actions.add(new Runnable() { @Override public void run() {
            List<String> l = AppLists.parse(Prefs.safeString(Prefs.get(MainActivity.this), "g.favs"));
            AppLists.toggleFavourite(l, app.component);
            Prefs.get(MainActivity.this).edit().putString("g.favs", AppLists.serialize(l)).apply();
            filter(true);
        } });
        if (!presets.isEmpty()) {
            labels.add("Open with preset…");
            actions.add(new Runnable() { @Override public void run() { presetMenu(app, presets); } });
        }
        labels.add("Reset window size to " + Prefs.DEFAULT_PERCENT + "%");
        actions.add(new Runnable() { @Override public void run() {
            Prefs.initializeApp(Prefs.get(MainActivity.this), app.component);
            Prefs.resetSize(MainActivity.this, app.component);   // exactly 75%; presets are never touched
            Toast.makeText(MainActivity.this, "Window size reset to " + Prefs.DEFAULT_PERCENT + "%", Toast.LENGTH_SHORT).show();
        } });
        labels.add("Cancel");
        actions.add(null);
        Ui.dialog(this, app.label, "Favourites, presets and window size recovery.",
                labels.toArray(new String[0]), actions.toArray(new Runnable[0]), -1);
    }

    private void presetMenu(final App app, final List<Presets.Preset> presets) {
        String[] labels = new String[presets.size() + 1];
        Runnable[] actions = new Runnable[presets.size() + 1];
        for (int i = 0; i < presets.size(); i++) {
            final Presets.Preset p = presets.get(i);
            labels[i] = p.name;
            actions[i] = new Runnable() { @Override public void run() {
                Prefs.initializeApp(Prefs.get(MainActivity.this), app.component);
                // Writes the preset into this app's saved window settings, then opens it (no input settings involved).
                Prefs.get(MainActivity.this).edit()
                        .putInt(app.component + "/w", p.rw).putInt(app.component + "/h", p.rh).putInt(app.component + "/percent", p.pct)
                        .putFloat(app.component + "/px", p.px).putFloat(app.component + "/py", p.py)
                        .putInt(app.component + "/dmode", p.dmode).putInt(app.component + "/dval", p.dval)
                        .putBoolean(app.component + "/scale", p.dmode != Density.ORIGINAL).apply();
                open(app);
            } };
        }
        labels[presets.size()] = "Cancel";
        Ui.dialog(this, "Open with preset", app.label, labels, actions, -1);
    }

    /**
     * Background scan: lists launcher apps, merges with what is already shown (unchanged apps keep their icon and
     * cell), decodes icons only for new or updated apps, and touches the UI only if something actually changed.
     */
    private void scanApps() {
        if (scanning) { rescan = true; return; }
        scanning = true;
        final List<LibraryMerge.Entry> before = new ArrayList<>(entries);
        final int px = Math.min(128, Math.max(72, Ui.dp(this, 54)));
        new Thread(new Runnable() {
            @Override public void run() {
                PackageManager pm = getPackageManager();
                Intent intent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
                java.util.Map<String, ResolveInfo> infos = new java.util.HashMap<>();
                java.util.Map<String, Long> times = new java.util.HashMap<>();
                List<LibraryMerge.Entry> scanned = new ArrayList<>();
                for (ResolveInfo info : pm.queryIntentActivities(intent, 0)) {
                    String pkg = info.activityInfo.packageName;
                    if (pkg.equals(getPackageName()) || AppLists.isFreeSizePackage(pkg)) continue;
                    String comp = new ComponentName(pkg, info.activityInfo.name).flattenToString();
                    Long t = times.get(pkg);
                    if (t == null) {
                        try { t = pm.getPackageInfo(pkg, 0).lastUpdateTime; } catch (Exception e) { t = 0L; }
                        times.put(pkg, t);
                    }
                    infos.put(comp, info);
                    scanned.add(new LibraryMerge.Entry(comp, info.loadLabel(pm).toString(), t, null));
                }
                final LibraryMerge.Result r = LibraryMerge.merge(before, scanned);
                if (r.changed) {
                    for (LibraryMerge.Entry e : r.list) {
                        if (e.tag != null) continue;
                        App app = new App();
                        app.label = e.label;
                        app.lower = e.label.toLowerCase(Locale.getDefault());
                        app.component = e.component;
                        app.updated = e.updated;
                        app.icon = AppIcons.circle(infos.get(e.component).loadIcon(pm), px);
                        e.tag = app;
                    }
                }
                runOnUiThread(new Runnable() {
                    @Override public void run() {
                        scanning = false;
                        if (r.changed && !isDestroyed()) {
                            entries.clear();
                            entries.addAll(r.list);
                            all.clear();
                            for (LibraryMerge.Entry e : entries) all.add((App) e.tag);
                            if (Diag.enabled) Diag.add("LIB  refresh +" + r.added + " -" + r.removed + " ~" + r.updated);
                            filter(true);
                        }
                        if (rescan) { rescan = false; scheduleScan(); }
                    }
                });
            }
        }).start();
    }

    private void filter() { filter(false); }

    /** Applies the current tab and search text. keepScroll: a refresh, not a new query. */
    private void filter(boolean keepScroll) {
        String q = search.getText().toString().trim().toLowerCase(Locale.getDefault());
        List<App> source = new ArrayList<>();
        if (tab == 0) source.addAll(all);
        else {
            // saved lists are filtered against installed apps at display time, never pruned (a temporary uninstall keeps them)
            List<String> ids = AppLists.parse(Prefs.safeString(Prefs.get(this), tab == 1 ? "g.favs" : "g.recent"));
            for (LibraryMerge.Entry e : LibraryMerge.select(ids, entries)) source.add((App) e.tag);
            if (tab == 1) Collections.sort(source, new Comparator<App>() {
                @Override public int compare(App a, App b) { return a.lower.compareTo(b.lower); }
            });
        }
        shown.clear();
        for (App app : source) if (app.lower.contains(q)) shown.add(app);
        buildGrid(false, keepScroll);
    }

    /** Lays the cells out in rows. Cells are built once per app and only re-parented afterwards. */
    private void buildGrid(boolean sizeChanged, boolean keepScroll) {
        if (panelW <= 0 || panelH <= 0) return;
        final int scrollY = keepScroll ? scroll.getScrollY() : 0;
        View f = getCurrentFocus();
        final Object focusKey = f != null && f.getTag() instanceof String && gridBox.indexOfChild((View) f.getParent()) >= 0 ? f.getTag() : null;
        float d = getResources().getDisplayMetrics().density;
        int gridW = panelW - 2 * Ui.dp(this, Ui.PAD_PANEL);
        int newCols = Math.max(1, (int) (gridW / (90 * d)));
        int headerH = Ui.dp(this, Ui.H_BUTTON) + Ui.dp(this, 2 * Ui.PAD_PANEL) + Ui.dp(this, 12);
        if (!getIntent().getBooleanExtra("pick", false)) headerH += Ui.dp(this, 38);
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
        if (shown.isEmpty()) {
            TextView empty = Ui.note(this, tab == 1 ? "No favourites yet. Long-press an app and choose Add to Favourites."
                    : tab == 2 ? "No recent apps yet. Apps you open appear here." : "No apps found.");
            empty.setPadding(Ui.dp(this, 8), Ui.dp(this, 16), 0, 0);
            gridBox.addView(empty, Ui.fill());
        }
        final int fy = scrollY;
        scroll.post(new Runnable() { @Override public void run() {
            scroll.scrollTo(0, fy);
            if (focusKey != null) for (App a : shown) if (a.cell != null && focusKey.equals(a.component)) { a.cell.requestFocus(); break; }
        } });
    }

    private View makeCell(final App app) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER_HORIZONTAL);
        item.setPadding(Ui.dp(this, 3), Ui.dp(this, 7), Ui.dp(this, 3), Ui.dp(this, 3));
        item.setBackground(Ui.control(this, Ui.R_TILE, false, 0)); // transparent idle; subtle hover; white focus ring
        item.setTag(app.component);
        item.setFocusable(true);
        item.setClickable(true);
        item.setLongClickable(true);
        ImageView icon = new ImageView(this);
        icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
        icon.setImageBitmap(app.icon);
        item.addView(icon, new LinearLayout.LayoutParams(iconPx, iconPx));
        TextView label = Ui.text(this, Ui.T_SMALL, Ui.TEXT, false);
        ComponentName cn = ComponentName.unflattenFromString(app.component);
        boolean running = cn != null && openPackages.contains(cn.getPackageName());
        label.setText(running ? "● " + app.label : app.label);
        if (running) {
            label.setTextColor(Ui.ACCENT);
            item.setContentDescription(app.label + ", currently open. Select to switch to it.");
        }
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
