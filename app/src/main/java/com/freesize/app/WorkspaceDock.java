package com.freesize.app;

import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;

/** Small, native bottom dock: no background service, animations, polling, or extra rendering. */
final class WorkspaceDock {
    interface Actions {
        void addApp();
        void layout();
        void fit();
        void overview();
        void savedWorkspaces();
        void closeAll();
        void anchorDock();
        void settings();
        void globalSettings();
        void home();
        boolean fitted();
        boolean hoverEnabled();
    }

    private final FrameLayout stage;
    private final Actions actions;
    private final HorizontalScrollView dock;
    private final View add, fit;
    private final int[] location = new int[2];
    private boolean keyboard, hideScheduled;
    private final Runnable autoHide = this::hide;
    private final Runnable retryFocus = this::ensureFocus;

    WorkspaceDock(FrameLayout stage, Actions actions) {
        this.stage = stage;
        this.actions = actions;
        dock = new HorizontalScrollView(stage.getContext());
        dock.setFillViewport(false);
        dock.setHorizontalScrollBarEnabled(false);
        dock.setOverScrollMode(View.OVER_SCROLL_NEVER);
        dock.setBackground(Ui.glass(stage.getContext(), Ui.R_PANEL));
        dock.setPadding(dp(5), dp(5), dp(5), dp(5));
        dock.setVisibility(View.GONE);
        // The dock has no transparent full-screen touch target.
        dock.setClickable(true);
        // Arrow keys should move focus among children, not focus the scroll view itself.
        dock.setFocusable(false);
        dock.setDescendantFocusability(FrameLayout.FOCUS_AFTER_DESCENDANTS);
        LinearLayout row = new LinearLayout(stage.getContext());
        row.setGravity(Gravity.CENTER_VERTICAL);
        dock.addView(row, new FrameLayout.LayoutParams(-2, -2));
        add = button(row, R.drawable.ic_fs_grid, "App Library", actions::addApp);
        button(row, R.drawable.ic_fs_panels, "Layout", actions::layout);
        fit = button(row, R.drawable.ic_fs_frame, "Fit All Apps", actions::fit);
        button(row, R.drawable.ic_fs_map, "Workspace Overview", actions::overview);
        button(row, R.drawable.ic_fs_bookmark, "Saved Workspaces", actions::savedWorkspaces);
        button(row, R.drawable.ic_fs_sliders, "Workspace Settings", actions::settings);
        button(row, R.drawable.ic_fs_house, "Android Home", actions::home);
        button(row, R.drawable.ic_fs_cog, "Global Settings", actions::globalSettings);
        button(row, R.drawable.ic_fs_close_all, "Close All Apps", actions::closeAll);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        lp.setMargins(dp(8), 0, dp(8), dp(9));
        stage.addView(dock, lp);
    }

    private int dp(float n) { return Ui.dp(stage.getContext(), n); }

    private View button(LinearLayout row, int icon, String meaning, Runnable action) {
        View v = Ui.iconButton(stage.getContext(), icon, icon == R.drawable.ic_fs_close_all);
        v.setContentDescription(meaning);
        v.setTooltipText(meaning);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(dp(Ui.H_BUTTON), dp(Ui.H_BUTTON));
        if (row.getChildCount() > 0) lp.leftMargin = dp(3);
        row.addView(v, lp);
        v.setOnClickListener(clicked -> {
            actions.anchorDock();
            hide();
            action.run();
        });
        return v;
    }

    private boolean visible() { return dock.getVisibility() == View.VISIBLE; }
    boolean keyboardOpen() { return visible() && keyboard; }

    private void show() {
        if (visible()) return;
        String label = actions.fitted() ? "Actual Size" : "Fit All Apps";
        Ui.changeIcon(fit, actions.fitted() ? R.drawable.ic_fs_outward : R.drawable.ic_fs_frame);
        fit.setTooltipText(label);
        fit.setContentDescription(label);
        dock.scrollTo(0, 0);
        dock.setVisibility(View.VISIBLE);
    }

    void showForKeyboard() {
        keyboard = true;
        cancelHide();
        show();
        add.setFocusableInTouchMode(true);
        add.requestFocus();
        // If the old menu was fading while focus was requested, retry once after its exit.
        dock.removeCallbacks(retryFocus);
        dock.postDelayed(retryFocus, Ui.ANIM_OUT + 20);
    }

    private void ensureFocus() {
        if (keyboardOpen() && dock.findFocus() == null) add.requestFocus();
    }

    void hide() {
        cancelHide();
        dock.removeCallbacks(retryFocus);
        keyboard = false;
        if (visible()) {
            View focused = dock.findFocus();
            if (focused != null) focused.clearFocus();
            dock.setVisibility(View.GONE);
        }
    }

    /** Observe mouse hover, never claim a motion or change app focus merely to reveal the dock. */
    void observe(MotionEvent e, boolean panelOpen) {
        if (panelOpen) { hide(); return; }
        if (keyboardOpen()) return;
        if (!actions.hoverEnabled()) { hide(); return; }
        int action = e.getActionMasked();
        if (action == MotionEvent.ACTION_HOVER_EXIT) { armHide(); return; }
        if (action != MotionEvent.ACTION_HOVER_ENTER && action != MotionEvent.ACTION_HOVER_MOVE) return;
        if (e.getButtonState() != 0) return;
        stage.getLocationOnScreen(location);
        float x = e.getRawX() - location[0], y = e.getRawY() - location[1];
        int left = stage.getPaddingLeft(), top = stage.getPaddingTop();
        int w = stage.getWidth() - left - stage.getPaddingRight();
        int h = stage.getHeight() - top - stage.getPaddingBottom();
        boolean reveal = DockPolicy.reveal(x - left, y - top, w, h, dp(14), dp(150));
        if (reveal || (visible() && overDock(x, y, dp(12)))) {
            cancelHide();
            show();
        } else {
            armHide();
        }
    }

    private boolean overDock(float x, float y, int slop) {
        return DockPolicy.inside(x, y, dock.getLeft(), dock.getTop(), dock.getRight(), dock.getBottom(), slop);
    }

    /** An outside press must reach the original host/black-area target unchanged. */
    void outsidePress(MotionEvent e) {
        if (!visible() || e.getActionMasked() != MotionEvent.ACTION_DOWN) return;
        stage.getLocationOnScreen(location);
        float x = e.getRawX() - location[0], y = e.getRawY() - location[1];
        if (!overDock(x, y, 0)) hide();
    }

    private void cancelHide() {
        if (hideScheduled) {
            hideScheduled = false;
            dock.removeCallbacks(autoHide);
        }
    }

    private void armHide() {
        if (!visible() || keyboardOpen() || hideScheduled) return;
        hideScheduled = true;
        dock.postDelayed(autoHide, 300);
    }

    boolean ownsNavigation(int key) {
        if (!keyboardOpen()) return false;
        switch (key) {
            case android.view.KeyEvent.KEYCODE_DPAD_UP:
            case android.view.KeyEvent.KEYCODE_DPAD_DOWN:
            case android.view.KeyEvent.KEYCODE_DPAD_LEFT:
            case android.view.KeyEvent.KEYCODE_DPAD_RIGHT:
            case android.view.KeyEvent.KEYCODE_DPAD_CENTER:
            case android.view.KeyEvent.KEYCODE_ENTER:
            case android.view.KeyEvent.KEYCODE_NUMPAD_ENTER:
            case android.view.KeyEvent.KEYCODE_TAB:
                return true;
            default: return false;
        }
    }
}
