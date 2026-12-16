package com.freesize.app;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/**
 * Floating glass panel placed over the stage. Appears only when opened, does not dim or resize the
 * hosted app, and never blocks input once hidden (the fade runs while the view is already inert).
 */
class Overlay {
    final FrameLayout view;
    final LinearLayout content;
    protected final Context ctx;
    private final ScrollView panel;
    private boolean showing;

    Overlay(Context c, float maxWidthDp) {
        ctx = c;
        view = new FrameLayout(c);
        view.setVisibility(View.GONE);
        view.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { hide(); }
        });
        content = new LinearLayout(c);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(Ui.dp(c, 22), Ui.dp(c, 20), Ui.dp(c, 22), Ui.dp(c, 22));
        panel = new ScrollView(c);
        panel.setVerticalScrollBarEnabled(false);
        panel.addView(content);
        panel.setBackground(Ui.glass(c, Ui.R_PANEL));
        panel.setClipToOutline(true);
        panel.setElevation(Ui.dp(c, 16));
        panel.setClickable(true); // taps inside the panel must not dismiss it
        int w = Math.min(c.getResources().getDisplayMetrics().widthPixels - Ui.dp(c, 24), Ui.dp(c, maxWidthDp));
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(w, FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        lp.setMargins(0, Ui.dp(c, 12), 0, Ui.dp(c, 12));
        view.addView(panel, lp);
    }

    /** Called just before the panel appears; refresh controls here. */
    protected void onShow() { }

    boolean isShowing() { return showing; }

    void show() {
        if (showing) return;
        showing = true;
        onShow();
        panel.animate().cancel();
        view.setVisibility(View.VISIBLE);
        view.setClickable(true);
        panel.setAlpha(0f);
        panel.setScaleX(0.96f);
        panel.setScaleY(0.96f);
        panel.setTranslationY(Ui.dp(ctx, 10));
        panel.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f).setDuration(170).start();
        panel.scrollTo(0, 0);
        content.post(new Runnable() {
            @Override public void run() { content.requestFocus(); }
        });
    }

    void hide() {
        if (!showing) return;
        showing = false;
        view.setClickable(false); // input passes through immediately
        panel.animate().cancel();
        panel.animate().alpha(0f).scaleX(0.97f).scaleY(0.97f).setDuration(120).withEndAction(new Runnable() {
            @Override public void run() { if (!showing) view.setVisibility(View.GONE); }
        }).start();
    }

    void hideNow() {
        showing = false;
        panel.animate().cancel();
        view.setClickable(false);
        view.setVisibility(View.GONE);
    }
}
