package com.freesize.app;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;

/**
 * Floating glass panel anchored within the stage. A fixed header on top and a body below that scrolls only
 * if the content is taller than the display. Appears only when opened, never dims or resizes the hosted
 * app, and never blocks input once hidden (the fade runs while the view is already inert).
 */
class Overlay {
    final FrameLayout view;
    /** Fixed (non-scrolling) header area. */
    final LinearLayout header;
    /** Body; scrolls when taller than the available height. */
    final LinearLayout content;
    protected final Context ctx;
    private final LinearLayout panel;
    private final ScrollView scroll;
    private boolean showing;

    Overlay(Context c, float widthDp) {
        ctx = c;
        view = new FrameLayout(c) {
            @Override protected void onMeasure(int widthSpec, int heightSpec) {
                FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams)getChildAt(0).getLayoutParams();
                lp.width = Math.max(1, Math.min(Ui.dp(c, widthDp),
                        MeasureSpec.getSize(widthSpec) - lp.leftMargin - lp.rightMargin));
                super.onMeasure(widthSpec, heightSpec);
            }

            @Override protected void onLayout(boolean changed, int l, int t, int r, int b) {
                View child = getChildAt(0);
                MenuAnchor anchor = ((HostActivity)c).menuAnchor;
                int gap = Ui.dp(c, 14);
                int w = child.getMeasuredWidth(), h = child.getMeasuredHeight();
                int x = anchor.left(r-l, w, gap), y = anchor.top(b-t, h, gap);
                child.layout(x, y, x+w, y+h);
            }
        };
        view.setVisibility(View.GONE);
        view.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { hide(); }
        });
        panel = new LinearLayout(c);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setBackground(Ui.glass(c, Ui.R_PANEL));
        panel.setClipToOutline(true);
        panel.setElevation(Ui.dp(c, 12));
        panel.setClickable(true); // taps inside the panel must not dismiss it
        int pad = Ui.dp(c, Ui.PAD_PANEL);

        header = new LinearLayout(c);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(pad, pad, pad, Ui.dp(c, 4));
        panel.addView(header, new LinearLayout.LayoutParams(-1, -2));

        scroll = new ScrollView(c);
        scroll.setVerticalScrollBarEnabled(false);
        scroll.setOverScrollMode(View.OVER_SCROLL_NEVER);
        content = new LinearLayout(c);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(pad, 0, pad, pad);
        scroll.addView(content, new FrameLayout.LayoutParams(-1, -2));
        // weight 1 + height 0: shrinks to fit when the panel is capped by the display height
        panel.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1f));

        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(-2, -2);
        int m = Ui.dp(c, 14);
        lp.setMargins(m, m, m, m);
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
        view.requestLayout();
        view.setClickable(true);
        refreshWindowChrome();
        panel.setAlpha(0f);
        panel.setScaleX(0.96f);
        panel.setScaleY(0.96f);
        panel.animate().alpha(1f).scaleX(1f).scaleY(1f).setDuration(Ui.ANIM_IN).start();
        scroll.scrollTo(0, 0);
        panel.post(new Runnable() {
            @Override public void run() { panel.requestFocus(); }
        });
    }

    void hide() {
        if (!showing) return;
        showing = false;
        view.setClickable(false); // input passes through immediately
        refreshWindowChrome();
        panel.animate().cancel();
        panel.animate().alpha(0f).scaleX(0.97f).scaleY(0.97f).setDuration(Ui.ANIM_OUT).withEndAction(new Runnable() {
            @Override public void run() { if (!showing) view.setVisibility(View.GONE); }
        }).start();
    }

    void hideNow() {
        showing = false;
        panel.animate().cancel();
        view.setClickable(false);
        view.setVisibility(View.GONE);
        refreshWindowChrome();
    }

    private void refreshWindowChrome(){
        if(ctx instanceof HostActivity)((HostActivity)ctx).refreshWindowChrome();
    }

    /** Standard sub-panel header: round back button, title, optional subtitle. Returns the subtitle view (may be null). */
    android.widget.TextView subHeader(String title, String subtitle, View.OnClickListener onBack) {
        LinearLayout row = new LinearLayout(ctx);
        row.setGravity(Gravity.CENTER_VERTICAL);
        View back = Ui.iconButton(ctx, R.drawable.ic_back);
        back.setOnClickListener(onBack);
        row.addView(back);
        LinearLayout titles = new LinearLayout(ctx);
        titles.setOrientation(LinearLayout.VERTICAL);
        titles.setPadding(Ui.dp(ctx, 10), 0, 0, 0);
        titles.addView(Ui.title(ctx, title));
        android.widget.TextView sub = null;
        if (subtitle != null) {
            sub = Ui.note(ctx, subtitle);
            sub.setPadding(0, Ui.dp(ctx, 2), 0, 0);
            titles.addView(sub);
        }
        row.addView(titles, new LinearLayout.LayoutParams(0, -2, 1f));
        header.addView(row, Ui.fill());
        return sub;
    }
}
