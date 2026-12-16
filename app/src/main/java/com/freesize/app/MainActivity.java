package com.freesize.app;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ContentValues;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.provider.MediaStore;
import java.io.OutputStream;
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
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import rikka.shizuku.Shizuku;

/** Shizuku setup status plus the list of apps to open in a window. */
public class MainActivity extends Activity {
    private static final String SHIZUKU_PACKAGE = "moe.shizuku.privileged.api";

    private static final class App {
        String label;
        String component;
        Drawable icon;
    }

    private final List<App> all = new ArrayList<>();
    private final List<App> shown = new ArrayList<>();
    private final AppAdapter adapter = new AppAdapter();

    private TextView status;
    private Button fix;
    private EditText search;
    private Button logToggle;
    private TextView logInfo;

    private final Shizuku.OnBinderReceivedListener binderReceived =
            new Shizuku.OnBinderReceivedListener() {
                @Override public void onBinderReceived() { refreshStatus(); }
            };
    private final Shizuku.OnBinderDeadListener binderDead = new Shizuku.OnBinderDeadListener() {
        @Override public void onBinderDead() { refreshStatus(); }
    };
    private final Shizuku.OnRequestPermissionResultListener permissionResult =
            new Shizuku.OnRequestPermissionResultListener() {
                @Override public void onRequestPermissionResult(int code, int result) {
                    refreshStatus();
                }
            };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override
            public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                Insets i = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(i.left + dp(12), i.top + dp(12), i.right + dp(12), i.bottom);
                return insets;
            }
        });

        status = new TextView(this);
        status.setTextSize(15);
        root.addView(status);

        fix = new Button(this);
        fix.setAllCaps(false);
        root.addView(fix);

        logInfo = new TextView(this);
        logInfo.setTextSize(13);
        root.addView(logInfo);
        LinearLayout logRow = new LinearLayout(this);
        logToggle = new Button(this);
        logToggle.setAllCaps(false);
        logToggle.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Diag.enabled = !Diag.enabled;
                Diag.add("MAIN logging on");
                updateLogUi();
            }
        });
        Button clear = new Button(this);
        clear.setText("Clear");
        clear.setAllCaps(false);
        clear.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { Diag.clear(); updateLogUi(); }
        });
        Button share = new Button(this);
        share.setText("Export");
        share.setAllCaps(false);
        share.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { exportLog(); }
        });
        logRow.addView(logToggle, new LinearLayout.LayoutParams(0, -2, 2f));
        logRow.addView(clear, new LinearLayout.LayoutParams(0, -2, 1f));
        logRow.addView(share, new LinearLayout.LayoutParams(0, -2, 1f));
        root.addView(logRow);

        search = new EditText(this);
        search.setHint("Search apps");
        search.setSingleLine();
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) { }
            @Override public void afterTextChanged(Editable s) { filter(); }
        });
        root.addView(search);

        ListView list = new ListView(this);
        list.setAdapter(adapter);
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                open(shown.get(position));
            }
        });
        root.addView(list, new LinearLayout.LayoutParams(-1, 0, 1f));
        setContentView(root);

        Shizuku.addBinderReceivedListenerSticky(binderReceived);
        Shizuku.addBinderDeadListener(binderDead);
        Shizuku.addRequestPermissionResultListener(permissionResult);
        Diag.restoreCrash(this);
        Diag.installCrashHandler(this);
        loadApps();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
        updateLogUi();
    }

    @Override
    protected void onDestroy() {
        Shizuku.removeBinderReceivedListener(binderReceived);
        Shizuku.removeBinderDeadListener(binderDead);
        Shizuku.removeRequestPermissionResultListener(permissionResult);
        super.onDestroy();
    }

    private void updateLogUi() {
        logToggle.setText(Diag.enabled ? "Input log: recording (tap to stop)" : "Input log: off (tap to record)");
        logInfo.setText("Log lines: " + Diag.size() + " (max " + Diag.MAX_LINES
                + "). No typed text is recorded.");
    }

    /** Saves the log to Downloads and offers to share it. */
    private void exportLog() {
        String header = "FreeSize input log\nDevice: " + Build.MANUFACTURER + " " + Build.MODEL
                + ", Android " + Build.VERSION.RELEASE + " (API " + Build.VERSION.SDK_INT + ")\n"
                + "App: 1.2\n";
        try {
            ContentValues v = new ContentValues();
            v.put(MediaStore.Downloads.DISPLAY_NAME,
                    "freesize-input-log-" + System.currentTimeMillis() / 1000 + ".txt");
            v.put(MediaStore.Downloads.MIME_TYPE, "text/plain");
            v.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
            Uri uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
            OutputStream out = getContentResolver().openOutputStream(uri);
            out.write(Diag.export(header).getBytes("UTF-8"));
            out.close();
            Toast.makeText(this, "Saved to Downloads", Toast.LENGTH_LONG).show();
            Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain")
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            try {
                startActivity(Intent.createChooser(send, "Share log"));
            } catch (ActivityNotFoundException ignored) { }
        } catch (Exception e) {
            Toast.makeText(this, "Export failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private boolean ready() {
        return Shizuku.pingBinder()
                && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED;
    }

    private void refreshStatus() {
        if (ready()) {
            status.setText("Shizuku is connected. Tap an app to open it in a window.");
            fix.setVisibility(View.GONE);
            return;
        }
        fix.setVisibility(View.VISIBLE);
        if (Shizuku.pingBinder()) {
            status.setText("Shizuku is running. FreeSize needs your permission to use it.");
            button("Grant permission", new Runnable() {
                @Override public void run() { Shizuku.requestPermission(1); }
            });
        } else if (getPackageManager().getLaunchIntentForPackage(SHIZUKU_PACKAGE) == null) {
            status.setText("1. Install Shizuku (shizuku.rikka.app), then come back here.");
            button("Get Shizuku", new Runnable() {
                @Override public void run() {
                    start(new Intent(Intent.ACTION_VIEW,
                            android.net.Uri.parse("https://shizuku.rikka.app/download/")));
                }
            });
        } else {
            status.setText("Shizuku is not running.\n"
                    + "1. In Developer options, turn on Wireless debugging (Wi-Fi required).\n"
                    + "2. In Shizuku, tap Pairing, then in Wireless debugging choose "
                    + "\"Pair device with pairing code\" and enter the code in Shizuku's notification.\n"
                    + "3. In Shizuku, tap Start. Repeat Start after each reboot.");
            button("Open Shizuku", new Runnable() {
                @Override public void run() {
                    start(getPackageManager().getLaunchIntentForPackage(SHIZUKU_PACKAGE));
                }
            });
        }
    }

    private void button(String text, final Runnable action) {
        fix.setText(text);
        fix.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { action.run(); }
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
        startActivity(new Intent(this, HostActivity.class)
                .putExtra(HostActivity.EXTRA_COMPONENT, app.component));
    }

    private void loadApps() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                PackageManager pm = getPackageManager();
                Intent intent = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
                final List<App> found = new ArrayList<>();
                for (ResolveInfo info : pm.queryIntentActivities(intent, 0)) {
                    String pkg = info.activityInfo.packageName;
                    if (pkg.equals(getPackageName())) continue;
                    App app = new App();
                    app.label = info.loadLabel(pm).toString();
                    app.component = new ComponentName(pkg, info.activityInfo.name).flattenToString();
                    app.icon = info.loadIcon(pm);
                    found.add(app);
                }
                Collections.sort(found, new Comparator<App>() {
                    @Override public int compare(App a, App b) {
                        return a.label.compareToIgnoreCase(b.label);
                    }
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
        String query = search.getText().toString().trim().toLowerCase(Locale.getDefault());
        shown.clear();
        for (App app : all) {
            if (app.label.toLowerCase(Locale.getDefault()).contains(query)) shown.add(app);
        }
        adapter.notifyDataSetChanged();
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private final class AppAdapter extends BaseAdapter {
        @Override public int getCount() { return shown.size(); }
        @Override public Object getItem(int position) { return shown.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View reuse, ViewGroup parent) {
            TextView row = (TextView) reuse;
            if (row == null) {
                row = new TextView(MainActivity.this);
                row.setTextSize(17);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(dp(4), dp(10), dp(4), dp(10));
                row.setCompoundDrawablePadding(dp(14));
            }
            App app = shown.get(position);
            row.setText(app.label);
            app.icon.setBounds(0, 0, dp(40), dp(40));
            row.setCompoundDrawables(app.icon, null, null, null);
            return row;
        }
    }
}
