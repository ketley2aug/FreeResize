package com.freesize.app;

import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Insets;
import android.os.Build;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import rikka.shizuku.Shizuku;

/** Global settings: menu shortcuts, display focus, diagnostics, Shizuku and about. */
public class SettingsActivity extends BaseActivity {
    private static final String[] FOCUS = {"Auto", "Own focus ON", "Own focus OFF"};
    private static final String[] FOCUS_DESC = {
            "Own focus only on Android 14 and later.",
            "Keeps the physical Home button working while an app is open (recommended for the VITURE Neckband).",
            "Never set the own-focus flag."};

    private ShortcutSettings shortcuts;
    private final View[] focus = new View[3];
    private Ui.Toggle record;
    private TextView logInfo, shizuku;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Prefs.migrate(this);
        Shortcuts.load(this);
        getWindow().setNavigationBarColor(Ui.BG);
        final ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(Ui.BG);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
            @Override public WindowInsets onApplyWindowInsets(View v, WindowInsets insets) {
                Insets i = insets.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout());
                v.setPadding(i.left, i.top, i.right, i.bottom);
                return insets;
            }
        });
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setPadding(Ui.dp(this, 24), Ui.dp(this, 16), Ui.dp(this, 24), Ui.dp(this, 32));
        int w = Math.min(getResources().getDisplayMetrics().widthPixels, Ui.dp(this, 720));
        scroll.addView(col, new ScrollView.LayoutParams(w, -2, Gravity.CENTER_HORIZONTAL));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        View back = Ui.iconButton(this, R.drawable.ic_back);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        header.addView(back);
        TextView t = Ui.text(this, Ui.T_TITLE, Ui.TEXT, true);
        t.setText("Settings");
        t.setPadding(Ui.dp(this, 16), 0, 0, 0);
        header.addView(t);
        col.addView(header, Ui.fill());

        col.addView(Ui.section(this, "Menu shortcuts"));
        shortcuts = new ShortcutSettings(this, null);
        col.addView(card(shortcuts.root), Ui.fill());

        col.addView(Ui.section(this, "Display focus"));
        LinearLayout fc = new LinearLayout(this);
        fc.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            focus[i] = Ui.option(this, FOCUS[i] + (i == Prefs.OWN_FOCUS_DEFAULT ? "  (default)" : ""), FOCUS_DESC[i]);
            focus[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Prefs.get(SettingsActivity.this).edit().putInt("ownFocusMode", idx).apply();
                    refresh();
                }
            });
            LinearLayout.LayoutParams lp = Ui.fill();
            lp.bottomMargin = Ui.dp(this, 8);
            fc.addView(focus[i], lp);
        }
        fc.addView(Ui.note(this, "Applies the next time you open an app."), Ui.fill());
        col.addView(card(fc), Ui.fill());

        col.addView(Ui.section(this, "Diagnostics"));
        LinearLayout dg = new LinearLayout(this);
        dg.setOrientation(LinearLayout.VERTICAL);
        record = new Ui.Toggle(this, "Record input log", "Off by default. Bounded to the latest 3000 lines. No typed text is recorded.");
        record.setListener(new Ui.Toggle.OnChange() {
            @Override public void onChange(boolean on) {
                Diag.enabled = on;
                Diag.add("MAIN logging on");
                refresh();
            }
        });
        dg.addView(record, Ui.fill());
        logInfo = Ui.note(this, "");
        logInfo.setPadding(Ui.dp(this, 4), Ui.dp(this, 10), 0, Ui.dp(this, 10));
        dg.addView(logInfo, Ui.fill());
        LinearLayout row = new LinearLayout(this);
        View clear = Ui.button(this, "Clear", 0, false);
        clear.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { Diag.clear(); refresh(); }
        });
        View save = Ui.button(this, "Export", 0, false);
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { LogExport.save(SettingsActivity.this, false); }
        });
        View share = Ui.button(this, "Share", 0, false);
        share.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { LogExport.save(SettingsActivity.this, true); }
        });
        row.addView(clear, Ui.weight(this, 1f, 4));
        row.addView(save, Ui.weight(this, 1f, 4));
        row.addView(share, Ui.weight(this, 1f, 4));
        dg.addView(row, Ui.fill());
        dg.addView(Ui.note(this, "\nCapture focus state is in an app's panel: Input settings. Logs stay on this device unless you share them."), Ui.fill());
        col.addView(card(dg), Ui.fill());

        col.addView(Ui.section(this, "Shizuku"));
        LinearLayout sz = new LinearLayout(this);
        sz.setOrientation(LinearLayout.VERTICAL);
        shizuku = Ui.body(this, "");
        sz.addView(shizuku, Ui.fill());
        col.addView(card(sz), Ui.fill());

        col.addView(Ui.section(this, "About"));
        LinearLayout ab = new LinearLayout(this);
        ab.setOrientation(LinearLayout.VERTICAL);
        ab.addView(Ui.body(this, "FreeSize 1.3  ·  " + getPackageName()), Ui.fill());
        TextView dev = Ui.note(this, Build.MANUFACTURER + " " + Build.MODEL + ", Android " + Build.VERSION.RELEASE
                + " (API " + Build.VERSION.SDK_INT + ")");
        dev.setPadding(0, Ui.dp(this, 6), 0, 0);
        ab.addView(dev, Ui.fill());
        col.addView(card(ab), Ui.fill());
        setContentView(scroll);
        refresh();
    }

    private View card(View inner) {
        LinearLayout c = new LinearLayout(this);
        c.setPadding(Ui.dp(this, 18), Ui.dp(this, 16), Ui.dp(this, 18), Ui.dp(this, 18));
        c.setBackground(Ui.glass(this, Ui.R_PANEL));
        c.addView(inner, new LinearLayout.LayoutParams(-1, -2));
        return c;
    }

    @Override protected void onResume() {
        super.onResume();
        refresh();
    }

    @Override protected void onDestroy() {
        shortcuts.detach();
        ShortcutLearn.cancel();
        super.onDestroy();
    }

    private void refresh() {
        int mode = Prefs.get(this).getInt("ownFocusMode", Prefs.OWN_FOCUS_DEFAULT);
        for (int i = 0; i < 3; i++) focus[i].setSelected(i == mode);
        record.set(Diag.enabled);
        logInfo.setText("Log lines: " + Diag.size());
        String s;
        try {
            if (!Shizuku.pingBinder()) s = "Not running. Open Shizuku and start it.";
            else s = "Running (Shizuku " + Shizuku.getVersion() + ", uid " + Shizuku.getUid() + "). Permission "
                    + (Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED ? "granted." : "not granted.");
        } catch (Throwable t) {
            s = "Status unavailable.";
        }
        shizuku.setText(s);
        shortcuts.refresh();
    }
}
