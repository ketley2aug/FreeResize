package com.freesize.app;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

/** Compact input settings panel (temporary, until the Milestone C redesign). */
final class InputMenu {
    private static final String[] PROFILES = {"Native", "Smart Mouse", "Touch Compatibility"};
    private static final String[] DPAD = {"Native navigation", "Mouse scrolling", "Touch swipe scrolling", "Vertical scrolling only"};
    private static final String[] FOCUS = {"Auto", "Own focus ON", "Own focus OFF"};

    final FrameLayout view;
    private final HostActivity host;
    private final Button profile, dpad, vertical, wheel, focus, log;
    private final SeekBar sens, hold, back;
    private final TextView sensLabel, holdLabel, backLabel;

    InputMenu(final HostActivity host) {
        this.host = host;
        view = new FrameLayout(host);
        view.setVisibility(View.GONE);
        view.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { hide(); }
        });

        LinearLayout panel = new LinearLayout(host);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16), dp(14), dp(16), dp(10));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(0xF0202124);
        bg.setCornerRadius(dp(20));
        panel.setBackground(bg);
        panel.setClickable(true);

        TextView title = label("Input settings (this app)");
        title.setTextSize(17);
        panel.addView(title);

        profile = row(panel, new View.OnClickListener() {
            @Override public void onClick(View v) {
                host.config().profile = (host.config().profile + 1) % 3;
                changed();
            }
        });
        dpad = row(panel, new View.OnClickListener() {
            @Override public void onClick(View v) {
                host.config().dpad = (host.config().dpad + 1) % 4;
                changed();
            }
        });
        vertical = row(panel, new View.OnClickListener() {
            @Override public void onClick(View v) {
                host.config().verticalTouch = !host.config().verticalTouch;
                changed();
            }
        });
        wheel = row(panel, new View.OnClickListener() {
            @Override public void onClick(View v) {
                host.config().wheelToTouch = !host.config().wheelToTouch;
                changed();
            }
        });

        sensLabel = label("");
        panel.addView(sensLabel);
        sens = seek(panel, 275, new Listener() {
            @Override void set(int p) { host.config().sensPct = p + 25; }
        });
        holdLabel = label("");
        panel.addView(holdLabel);
        hold = seek(panel, 750, new Listener() {
            @Override void set(int p) { host.config().holdMs = p + 250; }
        });
        backLabel = label("");
        panel.addView(backLabel);
        back = seek(panel, 1200, new Listener() {
            @Override void set(int p) { host.config().backMs = p + 300; }
        });

        focus = row(panel, new View.OnClickListener() {
            @Override public void onClick(View v) {
                host.setOwnFocusMode((host.ownFocusMode() + 1) % 3);
                refresh();
            }
        });
        log = row(panel, new View.OnClickListener() {
            @Override public void onClick(View v) { host.toggleLog(); refresh(); }
        });
        Button capture = row(panel, new View.OnClickListener() {
            @Override public void onClick(View v) { hide(); host.captureFocusDelayed(); }
        });
        capture.setText("Capture focus state (now, then again after 8 s)");

        LinearLayout actions = new LinearLayout(host);
        Button reset = button("Reset input settings", new View.OnClickListener() {
            @Override public void onClick(View v) { host.config().reset(); changed(); }
        });
        Button home = button("Home", new View.OnClickListener() {
            @Override public void onClick(View v) { hide(); host.goHome(); }
        });
        Button close = button("Close", new View.OnClickListener() {
            @Override public void onClick(View v) { hide(); }
        });
        actions.addView(reset, new LinearLayout.LayoutParams(0, -2, 2f));
        actions.addView(home, new LinearLayout.LayoutParams(0, -2, 1f));
        actions.addView(close, new LinearLayout.LayoutParams(0, -2, 1f));
        panel.addView(actions);

        ScrollView scroll = new ScrollView(host);
        scroll.addView(panel);
        int width = Math.min(host.getResources().getDisplayMetrics().widthPixels - dp(16), dp(440));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(width, -2,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        lp.setMargins(0, dp(8), 0, dp(8));
        view.addView(scroll, lp);
    }

    boolean isShowing() { return view.getVisibility() == View.VISIBLE; }

    void show() { refresh(); view.setVisibility(View.VISIBLE); }

    void hide() { view.setVisibility(View.GONE); }

    private void changed() {
        host.inputChanged();
        refresh();
    }

    private void refresh() {
        InputConfig c = host.config();
        profile.setText("Input profile: " + PROFILES[c.profile]);
        dpad.setText("D-pad: " + DPAD[c.dpad]);
        vertical.setText("Vertical-only method: " + (c.verticalTouch ? "Touch swipe" : "Mouse scroll"));
        wheel.setText("Mouse wheel to touch scroll (Touch profile): " + (c.wheelToTouch ? "on" : "off"));
        sensLabel.setText("Scroll sensitivity " + c.sensPct + "%");
        holdLabel.setText("Smart Mouse / Touch hold threshold " + c.holdMs + " ms");
        backLabel.setText("Back long-press threshold " + c.backMs + " ms");
        sens.setProgress(c.sensPct - 25);
        hold.setProgress(c.holdMs - 250);
        back.setProgress(c.backMs - 300);
        focus.setText("Display focus (applies to next window): " + FOCUS[host.ownFocusMode()]);
        log.setText(host.logging() ? "Input log: recording (tap to stop)" : "Input log: off (tap to record)");
    }

    private abstract class Listener implements SeekBar.OnSeekBarChangeListener {
        abstract void set(int progress);
        @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
            if (!fromUser) return;
            set(progress);
            host.inputChanged();
            refreshLabels();
        }
        @Override public void onStartTrackingTouch(SeekBar bar) { }
        @Override public void onStopTrackingTouch(SeekBar bar) { }
    }

    private void refreshLabels() {
        InputConfig c = host.config();
        sensLabel.setText("Scroll sensitivity " + c.sensPct + "%");
        holdLabel.setText("Smart Mouse / Touch hold threshold " + c.holdMs + " ms");
        backLabel.setText("Back long-press threshold " + c.backMs + " ms");
    }

    private SeekBar seek(LinearLayout panel, int max, Listener l) {
        SeekBar s = new SeekBar(host);
        s.setMax(max);
        s.setProgressTintList(ColorStateList.valueOf(0xFF4FC3F7));
        s.setThumbTintList(ColorStateList.valueOf(0xFF4FC3F7));
        s.setPadding(dp(16), dp(10), dp(16), dp(10));
        s.setOnSeekBarChangeListener(l);
        panel.addView(s, new LinearLayout.LayoutParams(-1, -2));
        return s;
    }

    private Button row(LinearLayout panel, View.OnClickListener l) {
        Button b = button("", l);
        panel.addView(b, new LinearLayout.LayoutParams(-1, -2));
        return b;
    }

    private Button button(String text, View.OnClickListener l) {
        Button b = new Button(host);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(Color.WHITE);
        b.setBackgroundTintList(ColorStateList.valueOf(0xFF3C4043));
        b.setOnClickListener(l);
        return b;
    }

    private TextView label(String text) {
        TextView t = new TextView(host);
        t.setText(text);
        t.setTextColor(Color.WHITE);
        t.setTextSize(14);
        t.setPadding(0, dp(6), 0, 0);
        return t;
    }

    private int dp(int v) { return Math.round(v * host.getResources().getDisplayMetrics().density); }
}
