package com.freesize.app;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/** Per-app input settings. Behaviour of the profiles is unchanged from v1.2; only the interface is new. */
final class InputMenu extends Overlay {
    private static final String[] PROFILE = {"Native", "Smart Mouse", "Touch Compatibility"};
    private static final String[] PROFILE_DESC = {
            "Passes your mouse and remote through exactly as they are.",
            "Click, drag to select, hold still for right-click, hold then move to scroll. Best for Chrome and web apps.",
            "Clicks become taps, drags become swipes. Best for phone-style and media apps."};
    private static final String[] DPAD = {"Native navigation", "Mouse scrolling", "Touch swipe scrolling", "Vertical-only scrolling"};
    private static final String[] DPAD_DESC = {
            "Arrow keys move focus and seek as the app intends.",
            "Arrow keys scroll like a mouse wheel.",
            "Arrow keys swipe the screen.",
            "Up and Down scroll. Left and Right stay native."};

    private final HostActivity host;
    private final View[] profile = new View[3], dpad = new View[4], method = new View[2];
    private final View methodBox, holdBox;
    private final Ui.Toggle wheel, log;
    private final TextView sensLabel, holdLabel, scope;
    private final SeekBar sens, hold;

    InputMenu(final HostActivity host) {
        super(host, 600);
        this.host = host;
        Context c = host;

        LinearLayout header = new LinearLayout(c);
        header.setGravity(Gravity.CENTER_VERTICAL);
        View back = Ui.iconButton(c, R.drawable.ic_back);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { host.backToPanel(); }
        });
        header.addView(back);
        LinearLayout titles = new LinearLayout(c);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(Ui.dp(c, 14), 0, 0, 0);
        titles.addView(Ui.title(c, "Input settings"));
        scope = Ui.note(c, "");
        scope.setPadding(0, Ui.dp(c, 4), 0, 0);
        titles.addView(scope);
        header.addView(titles, new LinearLayout.LayoutParams(0, -2, 1f));
        content.addView(header, Ui.fill());

        content.addView(Ui.section(c, "Input profile"));
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            profile[i] = Ui.option(c, PROFILE[i] + (i == InputConfig.TOUCH ? "  (default)" : ""), PROFILE_DESC[i]);
            profile[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { host.config().profile = idx; changed(); }
            });
            content.addView(profile[i], gapped(c));
        }

        content.addView(Ui.section(c, "D-pad"));
        for (int i = 0; i < 4; i++) {
            final int idx = i;
            dpad[i] = Ui.option(c, DPAD[i] + (i == InputConfig.DPAD_MOUSE ? "  (default)" : ""), DPAD_DESC[i]);
            dpad[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { host.config().dpad = idx; changed(); }
            });
            content.addView(dpad[i], gapped(c));
        }
        LinearLayout mb = new LinearLayout(c);
        mb.setOrientation(LinearLayout.VERTICAL);
        mb.addView(Ui.section(c, "Vertical-only method"));
        method[0] = Ui.option(c, "Mouse wheel", "Scroll with wheel events.");
        method[1] = Ui.option(c, "Touch swipe", "Scroll with touchscreen swipes.");
        for (int i = 0; i < 2; i++) {
            final boolean touch = i == 1;
            method[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { host.config().verticalTouch = touch; changed(); }
            });
            mb.addView(method[i], gapped(c));
        }
        methodBox = mb;
        content.addView(mb, Ui.fill());

        content.addView(Ui.section(c, "Scrolling"));
        sensLabel = Ui.body(c, "");
        sensLabel.setPadding(Ui.dp(c, 4), 0, 0, 0);
        content.addView(sensLabel);
        sens = Ui.slider(c);
        sens.setMax(275);
        sens.setOnSeekBarChangeListener(new Seek() {
            @Override void set(int p) { host.config().sensPct = p + 25; }
        });
        content.addView(sens, Ui.fill());

        LinearLayout hb = new LinearLayout(c);
        hb.setOrientation(LinearLayout.VERTICAL);
        holdLabel = Ui.body(c, "");
        holdLabel.setPadding(Ui.dp(c, 4), Ui.dp(c, 6), 0, 0);
        hb.addView(holdLabel);
        hold = Ui.slider(c);
        hold.setMax(750);
        hold.setOnSeekBarChangeListener(new Seek() {
            @Override void set(int p) { host.config().holdMs = p + 250; }
        });
        hb.addView(hold, Ui.fill());
        wheel = new Ui.Toggle(c, "Mouse wheel scrolls by touch", "Touch Compatibility only.");
        wheel.setListener(new Ui.Toggle.OnChange() {
            @Override public void onChange(boolean on) { host.config().wheelToTouch = on; changed(); }
        });
        hb.addView(wheel, Ui.fill());
        holdBox = hb;
        content.addView(hb, Ui.fill());

        content.addView(Ui.section(c, "Diagnostics"));
        log = new Ui.Toggle(c, "Record input log", "Off by default. No typed text is recorded.");
        log.setListener(new Ui.Toggle.OnChange() {
            @Override public void onChange(boolean on) {
                if (on != host.logging()) host.toggleLog();
            }
        });
        content.addView(log, Ui.fill());
        Ui.gap(content, 8);
        View capture = Ui.button(c, "Capture focus state", 0, false);
        capture.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { hide(); host.captureFocusDelayed(); }
        });
        content.addView(capture, Ui.fill());

        Ui.gap(content, 18);
        View reset = Ui.button(c, "Reset input settings", R.drawable.ic_restart, false);
        reset.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { host.config().reset(); changed(); }
        });
        content.addView(reset, Ui.fill());
    }

    private LinearLayout.LayoutParams gapped(Context c) {
        LinearLayout.LayoutParams lp = Ui.fill();
        lp.bottomMargin = Ui.dp(c, 8);
        return lp;
    }

    @Override protected void onShow() { refresh(); }

    private void changed() {
        host.inputChanged();
        refresh();
    }

    private void refresh() {
        InputConfig c = host.config();
        scope.setText("This app only: " + host.appLabel());
        for (int i = 0; i < 3; i++) profile[i].setSelected(i == c.profile);
        for (int i = 0; i < 4; i++) dpad[i].setSelected(i == c.dpad);
        method[0].setSelected(!c.verticalTouch);
        method[1].setSelected(c.verticalTouch);
        methodBox.setVisibility(c.dpad == InputConfig.DPAD_VERTICAL ? View.VISIBLE : View.GONE);
        holdBox.setVisibility(c.profile == InputConfig.NATIVE ? View.GONE : View.VISIBLE);
        wheel.setVisibility(c.profile == InputConfig.TOUCH ? View.VISIBLE : View.GONE);
        wheel.set(c.wheelToTouch);
        sens.setProgress(c.sensPct - 25);
        hold.setProgress(c.holdMs - 250);
        labels();
        log.set(host.logging());
    }

    private void labels() {
        InputConfig c = host.config();
        sensLabel.setText("Scroll sensitivity  " + c.sensPct + "%");
        holdLabel.setText("Long-press threshold  " + c.holdMs + " ms");
    }

    private abstract class Seek implements SeekBar.OnSeekBarChangeListener {
        abstract void set(int progress);
        @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
            if (!fromUser) return;
            set(progress);
            host.inputChanged();
            labels();
        }
        @Override public void onStartTrackingTouch(SeekBar bar) { }
        @Override public void onStopTrackingTouch(SeekBar bar) { }
    }
}
