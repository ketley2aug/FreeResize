package com.freesize.app;

import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Insets;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import rikka.shizuku.Shizuku;

/** App library: grid of installed apps, search, and entry to global settings. */
public class MainActivity extends BaseActivity {
    private static final String SHIZUKU_PACKAGE = "moe.shizuku.privileged.api";

    private static final class App {
        String label, lower, component;
        Drawable icon;
    }

    private final List<App> all = new ArrayList<>();
    private final List<App> shown = new ArrayList<>();
    private final AppAdapter adapter = new AppAdapter();

    private LinearLayout banner;
    private TextView bannerText;
    private View bannerButton;
    private EditText search;
    private GridView grid;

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

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                Insets i = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(i.left + Ui.dp(MainActivity.this, 24), i.top + Ui.dp(MainActivity.this, 16),
                        i.right + Ui.dp(MainActivity.this, 24), i.bottom);
                return insets;
            }
        });

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView brand = Ui.text(this, Ui.T_TITLE, Ui.TEXT, true);
        brand.setText("FreeSize");
        top.addView(brand, new LinearLayout.LayoutParams(0, -2, 1f));
        search = new EditText(this);
        search.setHint("Search apps");
        search.setHintTextColor(Ui.TEXT2);
        search.setTextColor(Ui.TEXT);
        search.setTextSize(Ui.T_BODY);
        search.setSingleLine();
        search.setCompoundDrawablesRelativeWithIntrinsicBounds(tinted(R.drawable.ic_search), null, null, null);
        search.setCompoundDrawablePadding(Ui.dp(this, 10));
        search.setPadding(Ui.dp(this, 18), 0, Ui.dp(this, 18), 0);
        search.setBackground(Ui.control(this, 28, false, 0x1CFFFFFF));
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { filter(); }
        });
        top.addView(search, new LinearLayout.LayoutParams(Ui.dp(this, 320), Ui.dp(this, 56)));
        View settings = Ui.iconButton(this, R.drawable.ic_settings);
        settings.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(MainActivity.this, SettingsActivity.class)); }
        });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(Ui.dp(this, 56), Ui.dp(this, 56));
        slp.leftMargin = Ui.dp(this, 12);
        top.addView(settings, slp);
        root.addView(top, Ui.fill());

        // Shizuku problems stay visible and actionable, but only when there is a problem.
        banner = new LinearLayout(this);
        banner.setOrientation(LinearLayout.VERTICAL);
        banner.setPadding(Ui.dp(this, 20), Ui.dp(this, 16), Ui.dp(this, 20), Ui.dp(this, 16));
        banner.setBackground(Ui.glass(this, Ui.R_PANEL));
        bannerText = Ui.body(this, "");
        banner.addView(bannerText);
        bannerButton = Ui.button(this, "", 0, false);
        LinearLayout.LayoutParams blp = Ui.fill();
        blp.topMargin = Ui.dp(this, 12);
        banner.addView(bannerButton, blp);
        LinearLayout.LayoutParams bnlp = Ui.fill();
        bnlp.topMargin = Ui.dp(this, 16);
        root.addView(banner, bnlp);

        grid = new GridView(this);
        grid.setAdapter(adapter);
        grid.setSelector(new android.graphics.drawable.ColorDrawable(0));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setVerticalSpacing(Ui.dp(this, 10));
        grid.setClipToPadding(false);
        grid.setPadding(0, Ui.dp(this, 16), 0, Ui.dp(this, 24));
        grid.setVerticalScrollBarEnabled(false);
        grid.setNumColumns(4);
        grid.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override public void onItemClick(AdapterView<?> p, View v, int position, long id) { open(shown.get(position)); }
        });
        grid.setOnItemLongClickListener(new AdapterView.OnItemLongClickListener() {
            @Override public boolean onItemLongClick(AdapterView<?> p, View v, int position, long id) {
                menuFor(shown.get(position));
                return true;
            }
        });
        grid.addOnLayoutChangeListener(new View.OnLayoutChangeListener() {
            @Override public void onLayoutChange(View v, int l, int t, int r, int b, int ol, int ot, int or, int ob) {
                int cols = Math.max(3, (int) ((r - l) / (getResources().getDisplayMetrics().density * 150)));
                if (grid.getNumColumns() != cols) grid.setNumColumns(cols);
            }
        });
        root.addView(grid, new LinearLayout.LayoutParams(-1, 0, 1f));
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
        int s = Ui.dp(this, 24);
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
                    app.icon = info.loadIcon(pm); // loaded once; reused while scrolling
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
        adapter.notifyDataSetChanged();
    }

    private final class AppAdapter extends BaseAdapter {
        @Override public int getCount() { return shown.size(); }
        @Override public Object getItem(int p) { return shown.get(p); }
        @Override public long getItemId(int p) { return p; }

        @Override public View getView(int position, View reuse, ViewGroup parent) {
            LinearLayout item = (LinearLayout) reuse;
            if (item == null) {
                item = new LinearLayout(MainActivity.this);
                item.setOrientation(LinearLayout.VERTICAL);
                item.setGravity(Gravity.CENTER_HORIZONTAL);
                item.setPadding(Ui.dp(MainActivity.this, 8), Ui.dp(MainActivity.this, 14),
                        Ui.dp(MainActivity.this, 8), Ui.dp(MainActivity.this, 12));
                item.setBackground(Ui.control(MainActivity.this, Ui.R_TILE, false, 0));
                ImageView icon = new ImageView(MainActivity.this);
                icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
                item.addView(icon, new LinearLayout.LayoutParams(Ui.dp(MainActivity.this, 84), Ui.dp(MainActivity.this, 84)));
                TextView label = Ui.text(MainActivity.this, 16, Ui.TEXT, false);
                label.setGravity(Gravity.CENTER);
                label.setMaxLines(2);
                label.setEllipsize(android.text.TextUtils.TruncateAt.END);
                label.setPadding(0, Ui.dp(MainActivity.this, 10), 0, 0);
                item.addView(label, new LinearLayout.LayoutParams(-1, -2));
            }
            App app = shown.get(position);
            ((ImageView) item.getChildAt(0)).setImageDrawable(app.icon);
            ((TextView) item.getChildAt(1)).setText(app.label);
            return item;
        }
    }
}
