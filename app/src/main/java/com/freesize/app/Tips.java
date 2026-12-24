package com.freesize.app;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Small on-demand native help panel. No input interception outside the panel, no ongoing polling. */
final class Tips {
    private static final String DISABLED = "g.tips.disabled";
    private static final String SEEN = "g.tips.seen";
    private final Activity activity;
    private final FrameLayout stage;
    private View panel;
    private final Runnable timeout = this::dismiss;
    private static final String[] TITLE = {"Open and control an app", "Arrange your apps", "Controls and recovery", "Shizuku"};
    private static final String[] BODY = {
            "Choose an app from the library. Hover near the top of a window for its toolbar. Long-press black space for fallback controls.",
            "Hover near the bottom centre to open the Workspace Dock. Choose a layout, Fit All Apps, or save a named workspace. Drag black space to move across the canvas.",
            "Mouse Mode changes only how your mouse controls the selected app. Touch Mode is the default. Menu shortcuts let you use a corner or remote button even without black space. Global Settings contains the Guide & Tips.",
            "Start Shizuku and grant FreeSize permission before opening apps. If opening fails, check whether Shizuku is running and try again. Some apps restrict secondary displays."
    };

    Tips(Activity a, FrameLayout s) { activity = a; stage = s; }
    static boolean enabled(Context c) {
        try { return !Prefs.get(c).getBoolean(DISABLED, false); }
        catch (ClassCastException e) { return true; }
    }
    static void setEnabled(Context c, boolean enabled) {
        SharedPreferences.Editor editor = Prefs.get(c).edit().putBoolean(DISABLED, !enabled);
        if (enabled && !enabled(c)) editor.remove(SEEN);
        editor.apply();
    }
    static void guide(Activity a, int page) {
        if (a.isFinishing() || a.isDestroyed()) return;
        String[] labels = page == TITLE.length - 1 ? new String[]{"Previous", "Done"} :
                page == 0 ? new String[]{"Next", "Done"} : new String[]{"Previous", "Next", "Done"};
        Runnable[] actions = page == TITLE.length - 1 ? new Runnable[]{() -> guide(a, page - 1), null} :
                page == 0 ? new Runnable[]{() -> guide(a, page + 1), null} :
                        new Runnable[]{() -> guide(a, page - 1), () -> guide(a, page + 1), null};
        Ui.dialog(a, TITLE[page] + " (" + (page + 1) + "/" + TITLE.length + ")", BODY[page], labels, actions, -1);
    }

    void showForWindowCount(int windows) {
        if (panel != null || activity.isFinishing() || activity.isDestroyed() || !activity.hasWindowFocus() ||
                stage.getWidth() < Ui.dp(activity, 180)) return;
        SharedPreferences p = Prefs.get(activity);
        int shown = Prefs.safeInt(p, SEEN, 0);
        int tip = TipState.next(!enabled(activity), shown, windows);
        if (tip == 0) return;

        LinearLayout hint = new LinearLayout(activity);
        hint.setOrientation(LinearLayout.VERTICAL);
        hint.setPadding(Ui.dp(activity, 12), Ui.dp(activity, 10), Ui.dp(activity, 12), Ui.dp(activity, 8));
        hint.setBackground(Ui.glass(activity, Ui.R_PANEL));
        hint.setElevation(Ui.dp(activity, 6));
        hint.setClickable(true);
        TextView heading = Ui.title(activity, tip == TipState.WINDOW ? "Window controls" : "Arrange your apps");
        TextView copy = Ui.note(activity, tip == TipState.WINDOW ?
                "Hover near the top of an app for its toolbar. Long-press black space for fallback controls." :
                "Hover near the bottom centre for the Workspace Dock. Add apps, change layout or save a workspace.");
        copy.setPadding(0, Ui.dp(activity, 4), 0, Ui.dp(activity, 6));
        hint.addView(heading, Ui.fill()); hint.addView(copy, Ui.fill());
        LinearLayout actions = new LinearLayout(activity);
        View skip = Ui.button(activity, "Skip all tips", 0, false);
        skip.setOnClickListener(v -> { setEnabled(activity, false); dismiss(); });
        View done = Ui.button(activity, "Got it", 0, false);
        done.setOnClickListener(v -> dismiss());
        // Do not steal the hosted app's keyboard focus. Tips remain mouse/touch actionable,
        // and the Guide & Tips setting is keyboard/remote accessible in Global Settings.
        skip.setFocusable(false); done.setFocusable(false);
        actions.addView(skip, Ui.weight(activity, 1, 3));
        actions.addView(done, Ui.weight(activity, 1, 3));
        hint.addView(actions, Ui.fill());
        int width = Math.min(Ui.dp(activity, 380), stage.getWidth() - stage.getPaddingLeft() -
                stage.getPaddingRight() - Ui.dp(activity, 16));
        if (width <= Ui.dp(activity, 160)) return;
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(width, -2, Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        lp.topMargin = Ui.dp(activity, 8);
        panel = hint;
        stage.addView(hint, lp);
        p.edit().putInt(SEEN, TipState.shown(shown, tip)).apply();
        // A single timeout, no rendering or timer while hidden.
        hint.postDelayed(timeout, 15000);
    }

    void dismiss() {
        View old = panel;
        if (old == null) return;
        panel = null;
        old.removeCallbacks(timeout);
        stage.removeView(old);
    }
}
