package com.freesize.app;

import android.app.Activity;
import android.content.Context;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.view.WindowManager;

/**
 * Common behaviour of every FreeSize screen: temporary shortcut-learning hooks (no background monitoring)
 * and the optional global Immersive Mode (system bars hidden using the supported WindowInsets APIs only).
 */
abstract class BaseActivity extends Activity {
    static final String PREF_IMMERSIVE = "g.immersive";
    private static final int BARS_UNKNOWN = 0, BARS_IMMERSIVE = 1, BARS_LEGACY = 2, BARS_NORMAL = 3;
    private int barsState = BARS_UNKNOWN;

    static boolean immersive(Context c) { return Prefs.get(c).getBoolean(PREF_IMMERSIVE, false); }

    static void setImmersive(Context c, boolean on) {
        Prefs.get(c).edit().putBoolean(PREF_IMMERSIVE, on).apply();
        Diag.add("IMMERSIVE setting " + (on ? "on" : "off"));
    }

    /** Host screens keep the v1.3 behaviour (hide bars, swipe to reveal) when Immersive Mode is off. */
    protected boolean legacyHide() { return false; }

    /**
     * Immersive ON: edge-to-edge window, cutout mode short-edges, bars hidden, transient on swipe.
     * OFF: host keeps the validated v1.3 hide; other screens return to normal system bars if they were hidden.
     * Called on window focus gain and when the setting changes; never from layout or inset callbacks (no loops).
     */
    protected void applyBars() {
        Window w = getWindow();
        WindowInsetsController ctl = w.getInsetsController();
        if (immersive(this)) {
            if (barsState != BARS_IMMERSIVE) {
                w.setDecorFitsSystemWindows(false);
                WindowManager.LayoutParams lp = w.getAttributes();
                lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
                w.setAttributes(lp);
                barsState = BARS_IMMERSIVE;
                Diag.add("IMMERSIVE on: edge-to-edge, bars hidden");
            }
            if (ctl != null) {
                ctl.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                ctl.hide(WindowInsets.Type.systemBars());
            }
        } else if (legacyHide()) {
            if (barsState == BARS_IMMERSIVE) {
                w.setDecorFitsSystemWindows(true);
                WindowManager.LayoutParams lp = w.getAttributes();
                lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT;
                w.setAttributes(lp);
            }
            barsState = BARS_LEGACY;
            if (ctl != null) {
                ctl.setSystemBarsBehavior(WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
                ctl.hide(WindowInsets.Type.systemBars());
            }
        } else if (barsState == BARS_IMMERSIVE) {
            w.setDecorFitsSystemWindows(true);
            WindowManager.LayoutParams lp = w.getAttributes();
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT;
            w.setAttributes(lp);
            if (ctl != null) ctl.show(WindowInsets.Type.systemBars());
            barsState = BARS_NORMAL;
            Diag.add("IMMERSIVE off: normal system bars restored");
        }
    }

    @Override
    protected void onCreate(android.os.Bundle state) {
        super.onCreate(state);
        Appearance.load(this); Ui.refreshPalette(); // accent + panel opacity, before any view is built
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) applyBars();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent e) {
        if (ShortcutLearn.onKey(e)) return true;
        return super.dispatchKeyEvent(e);
    }

    @Override
    public boolean dispatchTouchEvent(MotionEvent e) {
        ShortcutLearn.onMotion(e);
        return super.dispatchTouchEvent(e);
    }

    @Override
    public boolean dispatchGenericMotionEvent(MotionEvent e) {
        ShortcutLearn.onMotion(e);
        return super.dispatchGenericMotionEvent(e);
    }
}
