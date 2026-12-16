package com.freesize.app;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.FrameLayout;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Bottom panel with the size slider and aspect ratio choices. */
final class OptionsMenu {
    private static final String[] NAMES =
            {"Screen", "1:1", "4:3", "3:4", "3:2", "2:3", "16:9", "9:16", "18:9", "9:18", "21:9", "9:21"};
    private static final int[][] RATIOS = {
            {0, 0}, {1, 1}, {4, 3}, {3, 4}, {3, 2}, {2, 3},
            {16, 9}, {9, 16}, {18, 9}, {9, 18}, {21, 9}, {9, 21}};
    private static final int ACCENT = 0xFF4FC3F7;

    final FrameLayout view;

    private final HostActivity host;
    private final TextView sizeLabel;
    private final SeekBar slider;
    private final Switch scaleSwitch;
    private final Button logButton;
    private final List<Button> ratioButtons = new ArrayList<>();

    OptionsMenu(final HostActivity host) {
        this.host = host;

        view = new FrameLayout(host);
        view.setVisibility(View.GONE);
        view.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { hide(); }
        });

        LinearLayout panel = new LinearLayout(host);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16), dp(16), dp(16), dp(12));
        GradientDrawable background = new GradientDrawable();
        background.setColor(0xF0202124);
        background.setCornerRadius(dp(20));
        panel.setBackground(background);

        sizeLabel = new TextView(host);
        sizeLabel.setTextColor(Color.WHITE);
        sizeLabel.setTextSize(16);
        panel.addView(sizeLabel);

        slider = new SeekBar(host);
        slider.setMax(Sizing.MAX_PERCENT - Sizing.MIN_PERCENT);
        slider.setProgressTintList(ColorStateList.valueOf(ACCENT));
        slider.setThumbTintList(ColorStateList.valueOf(ACCENT));
        slider.setPadding(dp(16), dp(14), dp(16), dp(14));
        slider.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                showLabel(progress + Sizing.MIN_PERCENT);
            }

            @Override public void onStartTrackingTouch(SeekBar bar) { }

            // Applied on release: each resize makes the app redraw its layout.
            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                host.setWindow(host.ratioW(), host.ratioH(),
                        bar.getProgress() + Sizing.MIN_PERCENT, host.scaleContent());
            }
        });
        panel.addView(slider, new LinearLayout.LayoutParams(-1, -2));

        GridLayout grid = new GridLayout(host);
        grid.setColumnCount(4);
        for (int i = 0; i < NAMES.length; i++) {
            final int[] ratio = RATIOS[i];
            Button button = button(NAMES[i], new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    host.setWindow(ratio[0], ratio[1], host.percent(), host.scaleContent());
                    refresh();
                }
            });
            ratioButtons.add(button);
            GridLayout.LayoutParams lp = new GridLayout.LayoutParams(
                    GridLayout.spec(GridLayout.UNDEFINED), GridLayout.spec(GridLayout.UNDEFINED, 1f));
            lp.width = 0;
            grid.addView(button, lp);
        }
        panel.addView(grid, new LinearLayout.LayoutParams(-1, -2));

        scaleSwitch = new Switch(host);
        scaleSwitch.setText("Shrink text and icons with the window");
        scaleSwitch.setTextColor(Color.WHITE);
        scaleSwitch.setPadding(0, dp(8), 0, dp(8));
        scaleSwitch.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton b, boolean checked) {
                if (checked != host.scaleContent()) {
                    host.setWindow(host.ratioW(), host.ratioH(), host.percent(), checked);
                }
            }
        });
        panel.addView(scaleSwitch, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout actions = new LinearLayout(host);
        action(actions, "Back", new View.OnClickListener() {
            @Override public void onClick(View v) { hide(); host.sendBack(); }
        });
        action(actions, "Restart app", new View.OnClickListener() {
            @Override public void onClick(View v) { hide(); host.restartApp(); }
        });
        logButton = action(actions, "Log", new View.OnClickListener() {
            @Override public void onClick(View v) { host.toggleLog(); refresh(); }
        });
        action(actions, "Exit", new View.OnClickListener() {
            @Override public void onClick(View v) { host.finish(); }
        });
        panel.addView(actions, new LinearLayout.LayoutParams(-1, -2));
        LinearLayout more = new LinearLayout(host);
        action(more, "Input settings", new View.OnClickListener() {
            @Override public void onClick(View v) { hide(); host.openInputMenu(); }
        });
        action(more, "Home", new View.OnClickListener() {
            @Override public void onClick(View v) { hide(); host.goHome(); }
        });
        panel.addView(more, new LinearLayout.LayoutParams(-1, -2));

        ScrollView scroll = new ScrollView(host);
        scroll.addView(panel);
        scroll.setClickable(true);
        panel.setClickable(true); // taps inside the panel must not close it
        int width = Math.min(host.getResources().getDisplayMetrics().widthPixels - dp(16), dp(420));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(
                width, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        lp.setMargins(0, dp(8), 0, dp(8));
        view.addView(scroll, lp);
    }

    boolean isShowing() {
        return view.getVisibility() == View.VISIBLE;
    }

    void show() {
        refresh();
        view.setVisibility(View.VISIBLE);
    }

    void hide() {
        view.setVisibility(View.GONE);
    }

    private void refresh() {
        slider.setProgress(host.percent() - Sizing.MIN_PERCENT);
        scaleSwitch.setChecked(host.scaleContent());
        showLabel(host.percent());
        logButton.setText(host.logging() ? "Log: on" : "Log: off");
        for (int i = 0; i < RATIOS.length; i++) {
            boolean selected = RATIOS[i][0] == host.ratioW() && RATIOS[i][1] == host.ratioH();
            Button button = ratioButtons.get(i);
            button.setBackgroundTintList(ColorStateList.valueOf(selected ? ACCENT : 0xFF3C4043));
            button.setTextColor(selected ? Color.BLACK : Color.WHITE);
        }
    }

    private void showLabel(int percent) {
        int[] size = host.windowSize(percent);
        sizeLabel.setText("Size " + percent + "%  (" + size[0] + " × " + size[1] + " px)");
    }

    private Button button(String text, View.OnClickListener listener) {
        Button button = new Button(host);
        button.setText(text);
        button.setAllCaps(false);
        button.setTextColor(Color.WHITE);
        button.setBackgroundTintList(ColorStateList.valueOf(0xFF3C4043));
        button.setMinWidth(0);
        button.setMinimumWidth(0);
        button.setOnClickListener(listener);
        return button;
    }

    private Button action(LinearLayout row, String text, View.OnClickListener listener) {
        Button b = button(text, listener);
        row.addView(b, new LinearLayout.LayoutParams(0, -2, 1f));
        return b;
    }

    private int dp(int value) {
        return Math.round(value * host.getResources().getDisplayMetrics().density);
    }
}
