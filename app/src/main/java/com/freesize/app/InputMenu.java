package com.freesize.app;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;

/** Per-app input settings. Behaviour of the profiles is unchanged since v1.2; this is only the interface. */
final class InputMenu extends Overlay {
    private static final String[] PROFILE = {"Native", "Smart Mouse", "Touch Compatibility"};
    private static final String[] PROFILE_DESC = {
            "Passes your mouse and remote through exactly as they are.",
            "Click, drag to select, hold still for right-click, hold then move to scroll. Best for Chrome and web apps.",
            "Clicks become taps, drags become swipes. Best for phone-style and media apps."};
    private static final String[] DPAD = {"Native navigation", "Mouse scrolling", "Touch swipe scrolling", "Vertical-only scrolling"};
    private static final String[] DPAD_DESC = {
            "Arrows move focus and seek as the app intends.",
            "Arrows scroll like a mouse wheel.",
            "Arrows swipe the screen.",
            "Up/Down scroll. Left/Right stay native."};

    private final HostActivity host;
    private final View[] profile = new View[3], dpad = new View[4], method = new View[2];
    private final View methodBox, holdRow;
    private final Ui.Toggle wheel, log;
    private final Ui.SliderRow sens, hold;
    private final android.widget.TextView scope;

    InputMenu(final HostActivity host) {
        super(host, 560);
        this.host = host;
        Context c = host;
        scope = subHeader("Input settings", "", new View.OnClickListener() {
            @Override public void onClick(View v) { host.backToPanel(); }
        });

        content.addView(Ui.section(c, "Input profile"));
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            profile[i] = Ui.option(c, PROFILE[i] + (i == InputConfig.TOUCH ? "  (default)" : ""), PROFILE_DESC[i]);
            profile[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { host.config().profile = idx; changed(); }
            });
            content.addView(profile[i], Ui.fillGap(c));
        }

        content.addView(Ui.section(c, "D-pad"));
        for (int r = 0; r < 2; r++) {
            LinearLayout line = new LinearLayout(c);
            for (int k = 0; k < 2; k++) {
                final int idx = r * 2 + k;
                dpad[idx] = Ui.option(c, DPAD[idx] + (idx == InputConfig.DPAD_MOUSE ? "  (default)" : ""), DPAD_DESC[idx]);
                dpad[idx].setOnClickListener(new View.OnClickListener() {
                    @Override public void onClick(View v) { host.config().dpad = idx; changed(); }
                });
                line.addView(dpad[idx], Ui.weight(c, 1f, 3));
            }
            LinearLayout.LayoutParams lp = Ui.fill();
            lp.bottomMargin = Ui.dp(c, 6);
            content.addView(line, lp);
        }
        LinearLayout mb = new LinearLayout(c);
        mb.setOrientation(LinearLayout.VERTICAL);
        mb.addView(Ui.section(c, "Vertical-only method"));
        LinearLayout mrow = new LinearLayout(c);
        method[0] = Ui.option(c, "Mouse wheel", "Scroll with wheel events.");
        method[1] = Ui.option(c, "Touch swipe", "Scroll with touchscreen swipes.");
        for (int i = 0; i < 2; i++) {
            final boolean touch = i == 1;
            method[i].setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { host.config().verticalTouch = touch; changed(); }
            });
            mrow.addView(method[i], Ui.weight(c, 1f, 3));
        }
        mb.addView(mrow, Ui.fill());
        methodBox = mb;
        content.addView(mb, Ui.fill());

        content.addView(Ui.section(c, "Scrolling"));
        sens = new Ui.SliderRow(c, "Scroll sensitivity", 25, 300).unit("%");
        sens.listen(new Ui.Slider.Listener() {
            @Override public void onChange(int v, boolean user) { host.config().sensPct = v; host.inputChanged(); }
            @Override public void onStop(int v) { }
        });
        content.addView(sens, Ui.fill());
        hold = new Ui.SliderRow(c, "Long-press threshold", 250, 1000).unit(" ms");
        hold.listen(new Ui.Slider.Listener() {
            @Override public void onChange(int v, boolean user) { host.config().holdMs = v; host.inputChanged(); }
            @Override public void onStop(int v) { }
        });
        holdRow = hold;
        content.addView(hold, Ui.fill());
        wheel = new Ui.Toggle(c, "Mouse wheel scrolls by touch", "Touch Compatibility only.");
        wheel.setListener(new Ui.Toggle.OnChange() {
            @Override public void onChange(boolean on) { host.config().wheelToTouch = on; changed(); }
        });
        LinearLayout.LayoutParams wl = Ui.fill();
        wl.topMargin = Ui.dp(c, 4);
        content.addView(wheel, wl);

        content.addView(Ui.section(c, "Diagnostics"));
        log = new Ui.Toggle(c, "Record input log", "Off by default. No typed text is recorded.");
        log.setListener(new Ui.Toggle.OnChange() {
            @Override public void onChange(boolean on) {
                if (on != host.logging()) host.toggleLog();
            }
        });
        content.addView(log, Ui.fillGap(c));
        LinearLayout acts = new LinearLayout(c);
        View capture = Ui.button(c, "Capture focus state", 0, false);
        capture.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { hide(); host.captureFocusDelayed(); }
        });
        View reset = Ui.button(c, "Reset input settings", R.drawable.ic_restart, false);
        reset.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { host.config().reset(); changed(); }
        });
        acts.addView(capture, Ui.weight(c, 1f, 3));
        acts.addView(reset, Ui.weight(c, 1f, 3));
        content.addView(acts, Ui.fill());
    }

    @Override protected void onShow() { refresh(); }

    private void changed() {
        host.inputChanged();
        refresh();
    }

    private void refresh() {
        InputConfig c = host.config();
        scope.setText("Applies to this app only: " + host.appLabel());
        for (int i = 0; i < 3; i++) profile[i].setSelected(i == c.profile);
        for (int i = 0; i < 4; i++) dpad[i].setSelected(i == c.dpad);
        method[0].setSelected(!c.verticalTouch);
        method[1].setSelected(c.verticalTouch);
        methodBox.setVisibility(c.dpad == InputConfig.DPAD_VERTICAL ? View.VISIBLE : View.GONE);
        holdRow.setVisibility(c.profile == InputConfig.NATIVE ? View.GONE : View.VISIBLE);
        wheel.setVisibility(c.profile == InputConfig.TOUCH ? View.VISIBLE : View.GONE);
        wheel.set(c.wheelToTouch);
        sens.setValue(c.sensPct);
        hold.setValue(c.holdMs);
        log.set(host.logging());
    }
}
