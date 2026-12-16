package com.freesize.app;

import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ClipDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.content.res.ColorStateList;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

/** FreeSize design system: colours, type, spacing and reusable styled components (plain Android views). */
final class Ui {
    // Palette: restrained neutrals with one accent.
    static final int BG = 0xFF000000;
    static final int TEXT = 0xFFF2F4F7;
    static final int TEXT2 = 0xFFB9BFCA;
    static final int ACCENT = 0xFF7DB7FF;
    static final int DANGER = 0xFFFF8A80;
    static final int GLASS_TOP = 0xF02C3037;
    static final int GLASS_BOTTOM = 0xF01B1E23;
    // Type scale (sp). Nothing below 15 for comfortable reading on AR glasses.
    static final float T_TITLE = 26, T_HEAD = 20, T_BODY = 17, T_SMALL = 15;
    // Radii (dp).
    static final float R_PANEL = 28, R_CONTROL = 18, R_TILE = 22;

    static int dp(Context c, float v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }

    static GradientDrawable shape(Context c, float rDp, int fill, int stroke, float strokeDp) {
        GradientDrawable g = new GradientDrawable();
        g.setCornerRadius(dp(c, rDp));
        g.setColor(fill);
        if (strokeDp > 0) g.setStroke(Math.max(1, dp(c, strokeDp)), stroke);
        return g;
    }

    /** Simulated frosted glass: vertical translucent gradient, hairline border. No real-time blur. */
    static Drawable glass(Context c, float rDp) {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{GLASS_TOP, GLASS_BOTTOM});
        g.setCornerRadius(dp(c, rDp));
        g.setStroke(Math.max(1, dp(c, 1)), 0x38FFFFFF);
        return g;
    }

    /** Interactive surface with pressed / focused / hovered / selected states. */
    static StateListDrawable control(Context c, float rDp, boolean danger, int idleFill) {
        int acc = danger ? DANGER : ACCENT;
        int accFill = (acc & 0x00FFFFFF) | 0x44000000;
        StateListDrawable s = new StateListDrawable();
        s.addState(new int[]{android.R.attr.state_pressed}, shape(c, rDp, 0x58FFFFFF, 0, 0));
        s.addState(new int[]{android.R.attr.state_selected, android.R.attr.state_focused}, shape(c, rDp, accFill, 0xFFFFFFFF, 2.5f));
        s.addState(new int[]{android.R.attr.state_focused}, shape(c, rDp, 0x30FFFFFF, 0xFFFFFFFF, 2.5f));
        s.addState(new int[]{android.R.attr.state_selected, android.R.attr.state_hovered}, shape(c, rDp, accFill, acc, 2));
        s.addState(new int[]{android.R.attr.state_hovered}, shape(c, rDp, 0x30FFFFFF, 0x44FFFFFF, 1));
        s.addState(new int[]{android.R.attr.state_selected}, shape(c, rDp, accFill, acc, 2));
        s.addState(new int[]{}, shape(c, rDp, idleFill, idleFill == 0 ? 0 : 0x14FFFFFF, 1));
        s.setEnterFadeDuration(80);
        s.setExitFadeDuration(140);
        return s;
    }

    static TextView text(Context c, float sp, int color, boolean medium) {
        TextView t = new TextView(c);
        t.setTextSize(sp);
        t.setTextColor(color);
        if (medium) t.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        t.setIncludeFontPadding(false);
        return t;
    }

    static TextView title(Context c, String s) {
        TextView t = text(c, T_HEAD, TEXT, true);
        t.setText(s);
        return t;
    }

    static TextView body(Context c, String s) {
        TextView t = text(c, T_BODY, TEXT, false);
        t.setText(s);
        t.setLineSpacing(0, 1.12f);
        return t;
    }

    static TextView note(Context c, String s) {
        TextView t = text(c, T_SMALL, TEXT2, false);
        t.setText(s);
        t.setLineSpacing(0, 1.12f);
        return t;
    }

    static TextView section(Context c, String s) {
        TextView t = text(c, T_SMALL, TEXT2, true);
        t.setText(s.toUpperCase());
        t.setLetterSpacing(0.08f);
        t.setPadding(dp(c, 4), dp(c, 18), 0, dp(c, 8));
        return t;
    }

    static ImageView icon(Context c, int res, int tint, float sizeDp) {
        ImageView v = new ImageView(c);
        v.setImageResource(res);
        v.setImageTintList(ColorStateList.valueOf(tint));
        v.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return v;
    }

    /** Pill button: optional icon + label. Label view is kept in the tag for setLabel. */
    static View button(Context c, String label, int iconRes, boolean danger) {
        LinearLayout b = new LinearLayout(c);
        b.setOrientation(LinearLayout.HORIZONTAL);
        b.setGravity(Gravity.CENTER);
        b.setMinimumHeight(dp(c, 56));
        b.setPadding(dp(c, 18), dp(c, 8), dp(c, 18), dp(c, 8));
        b.setBackground(control(c, R_CONTROL, danger, 0x1CFFFFFF));
        b.setFocusable(true);
        b.setClickable(true);
        int color = danger ? DANGER : TEXT;
        if (iconRes != 0) {
            ImageView i = icon(c, iconRes, color, 24);
            ((LinearLayout.LayoutParams) i.getLayoutParams()).rightMargin = dp(c, 10);
            b.addView(i);
        }
        TextView t = text(c, T_BODY, color, true);
        t.setText(label);
        t.setGravity(Gravity.CENTER);
        b.addView(t);
        b.setTag(t);
        return b;
    }

    static View iconButton(Context c, int iconRes) {
        LinearLayout b = new LinearLayout(c);
        b.setGravity(Gravity.CENTER);
        b.setBackground(control(c, 28, false, 0x1CFFFFFF));
        b.setFocusable(true);
        b.setClickable(true);
        b.addView(icon(c, iconRes, TEXT, 26));
        b.setLayoutParams(new LinearLayout.LayoutParams(dp(c, 56), dp(c, 56)));
        return b;
    }

    static void setLabel(View button, String s) { ((TextView) button.getTag()).setText(s); }

    /** Selectable row: title + description. Use setSelected to show the choice. */
    static LinearLayout option(Context c, String title, String desc) {
        LinearLayout row = new LinearLayout(c);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(dp(c, 18), dp(c, 12), dp(c, 18), dp(c, 12));
        row.setMinimumHeight(dp(c, 56));
        row.setBackground(control(c, R_CONTROL, false, 0x1CFFFFFF));
        row.setFocusable(true);
        row.setClickable(true);
        TextView t = text(c, T_BODY, TEXT, true);
        t.setText(title);
        row.addView(t);
        if (desc != null) {
            TextView d = note(c, desc);
            d.setPadding(0, dp(c, 3), 0, 0);
            row.addView(d);
        }
        return row;
    }

    static void gap(LinearLayout parent, float dpValue) {
        View v = new View(parent.getContext());
        parent.addView(v, new LinearLayout.LayoutParams(1, dp(parent.getContext(), dpValue)));
    }

    static LinearLayout.LayoutParams fill() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
    }

    static LinearLayout.LayoutParams weight(Context c, float w, float marginDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, w);
        lp.setMargins(dp(c, marginDp), 0, dp(c, marginDp), 0);
        return lp;
    }

    /** On/off row. */
    static final class Toggle extends LinearLayout {
        interface OnChange { void onChange(boolean on); }
        private final TextView pill;
        private boolean on;
        private OnChange listener;

        Toggle(Context c, String title, String desc) {
            super(c);
            setOrientation(HORIZONTAL);
            setGravity(Gravity.CENTER_VERTICAL);
            setPadding(dp(c, 18), dp(c, 12), dp(c, 18), dp(c, 12));
            setMinimumHeight(dp(c, 56));
            setBackground(control(c, R_CONTROL, false, 0x1CFFFFFF));
            setFocusable(true);
            setClickable(true);
            LinearLayout col = new LinearLayout(c);
            col.setOrientation(VERTICAL);
            TextView t = text(c, T_BODY, TEXT, true);
            t.setText(title);
            col.addView(t);
            if (desc != null) {
                TextView d = note(c, desc);
                d.setPadding(0, dp(c, 3), 0, 0);
                col.addView(d);
            }
            addView(col, new LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            pill = text(c, T_SMALL, TEXT, true);
            pill.setGravity(Gravity.CENTER);
            pill.setMinWidth(dp(c, 56));
            pill.setPadding(dp(c, 12), dp(c, 6), dp(c, 12), dp(c, 6));
            addView(pill);
            setOnClickListener(new OnClickListener() {
                @Override public void onClick(View v) {
                    set(!on);
                    if (listener != null) listener.onChange(on);
                }
            });
            set(false);
        }

        void setListener(OnChange l) { listener = l; }

        void set(boolean value) {
            on = value;
            setSelected(value);
            pill.setText(value ? "On" : "Off");
            pill.setTextColor(value ? 0xFF0B1620 : TEXT2);
            pill.setBackground(shape(getContext(), 16, value ? ACCENT : 0x26FFFFFF, 0, 0));
        }

        boolean isOn() { return on; }
    }

    static SeekBar slider(Context c) {
        SeekBar s = new SeekBar(c);
        GradientDrawable track = shape(c, 4, 0x38FFFFFF, 0, 0);
        track.setSize(-1, dp(c, 8));
        GradientDrawable prog = shape(c, 4, ACCENT, 0, 0);
        prog.setSize(-1, dp(c, 8));
        LayerDrawable layers = new LayerDrawable(new Drawable[]{track, new ClipDrawable(prog, Gravity.START, ClipDrawable.HORIZONTAL)});
        layers.setId(0, android.R.id.background);
        layers.setId(1, android.R.id.progress);
        s.setProgressDrawable(layers);
        GradientDrawable thumb = shape(c, 20, 0xFFFFFFFF, 0, 0);
        thumb.setShape(GradientDrawable.OVAL);
        thumb.setSize(dp(c, 28), dp(c, 28));
        GradientDrawable thumbFocus = shape(c, 20, 0xFFFFFFFF, ACCENT, 4);
        thumbFocus.setShape(GradientDrawable.OVAL);
        thumbFocus.setSize(dp(c, 34), dp(c, 34));
        StateListDrawable st = new StateListDrawable();
        st.addState(new int[]{android.R.attr.state_pressed}, thumbFocus);
        st.addState(new int[]{android.R.attr.state_focused}, thumbFocus);
        st.addState(new int[]{android.R.attr.state_hovered}, thumbFocus);
        st.addState(new int[]{}, thumb);
        s.setThumb(st);
        s.setThumbOffset(0);
        s.setSplitTrack(false);
        s.setPadding(dp(c, 20), dp(c, 14), dp(c, 20), dp(c, 14));
        s.setMinimumHeight(dp(c, 52));
        return s;
    }

    /** Modal FreeSize dialog with stacked full-width buttons. Actions may be null. */
    static void dialog(Activity a, String title, String message, final String[] labels,
                       final Runnable[] actions, int dangerIndex) {
        final Dialog d = new Dialog(a, R.style.FreeSizeDialog);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(a, 26), dp(a, 24), dp(a, 26), dp(a, 20));
        box.setBackground(glass(a, R_PANEL));
        TextView t = title(a, title);
        t.setTextSize(22);
        box.addView(t);
        if (message != null) {
            TextView m = body(a, message);
            m.setTextColor(TEXT2);
            m.setPadding(0, dp(a, 10), 0, dp(a, 14));
            box.addView(m);
        }
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            View b = button(a, labels[i], 0, i == dangerIndex);
            b.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    d.dismiss();
                    if (actions != null && actions[idx] != null) actions[idx].run();
                }
            });
            LinearLayout.LayoutParams lp = fill();
            lp.topMargin = dp(a, 8);
            box.addView(b, lp);
        }
        d.setContentView(box);
        int w = Math.min(a.getResources().getDisplayMetrics().widthPixels - dp(a, 32), dp(a, 520));
        d.getWindow().setLayout(w, ViewGroup.LayoutParams.WRAP_CONTENT);
        d.show();
        if (box.getChildCount() > 0) box.getChildAt(box.getChildCount() - 1).requestFocus();
    }
}
