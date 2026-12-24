package com.freesize.app;

import android.app.Activity;
import android.content.SharedPreferences;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/** Settings content for Appearance and Default Window Settings (global, no per-app data touched). */
final class PersonalizationCards {
    private PersonalizationCards() { }

    // ------------------------------------------------------------------ Appearance
    /** onRecreate is called after a change that needs the activity rebuilt (accent colour, opacity). */
    static View appearance(final Activity a, final Runnable onRecreate) {
        LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);

        // static preview: sample text behind a glass panel at the pending opacity (no blur involved)
        final LinearLayout previewHost = new LinearLayout(a);
        previewHost.setOrientation(LinearLayout.VERTICAL);
        previewHost.setBackgroundColor(0xFF3A4252);
        previewHost.setPadding(Ui.dp(a, 12), Ui.dp(a, 10), Ui.dp(a, 12), Ui.dp(a, 10));
        TextView behind = Ui.text(a, Ui.T_SMALL, 0xFFE8EEFF, false);
        behind.setText("Bright sample text behind the panel shows how see-through it is.");
        previewHost.addView(behind, Ui.fill());
        final LinearLayout sample = new LinearLayout(a);
        sample.setOrientation(LinearLayout.VERTICAL);
        sample.setPadding(Ui.dp(a, 10), Ui.dp(a, 8), Ui.dp(a, 10), Ui.dp(a, 8));
        TextView st = Ui.text(a, Ui.T_BODY, Ui.TEXT, true);
        st.setText("Panel preview");
        sample.addView(st);
        sample.addView(Ui.button(a, "Button", 0, false), Ui.fill());
        Ui.Toggle tg = new Ui.Toggle(a, "Toggle", null);
        tg.set(true);
        sample.addView(tg, Ui.fill());
        sample.setBackground(Ui.glass(a, Ui.R_CARD, Appearance.opacity));
        LinearLayout.LayoutParams slp = Ui.fill();
        slp.topMargin = Ui.dp(a, 6);
        previewHost.addView(sample, slp);

        final Ui.SliderRow op = new Ui.SliderRow(a, "Panel opacity", 85, 100).unit("%");
        op.setValue(Appearance.opacity);
        op.listen(new Ui.Slider.Listener() {
            @Override public void onChange(int v, boolean user) { sample.setBackground(Ui.glass(a, Ui.R_CARD, Appearance.clampOpacity(v))); }
            @Override public void onStop(int v) {
                Appearance.opacity = Appearance.clampOpacity(v);
                Appearance.save(a);
                onRecreate.run();
            }
        });
        box.addView(op, Ui.fill());
        box.addView(previewHost, Ui.fill());

        box.addView(Ui.section(a, "Accent colour"));
        LinearLayout sw = new LinearLayout(a);
        sw.setGravity(Gravity.CENTER_VERTICAL);
        String[] names = {"Blue", "Silver", "Lavender", "Green", "Amber", "Rose"};
        for (int i = 0; i < Appearance.ACCENTS.length; i++) {
            final int idx = i;
            View s = Ui.swatch(a, Appearance.ACCENTS[i]);
            s.setSelected(i == Appearance.validAccent(Appearance.accentIndex));
            s.setContentDescription(names[i]);
            s.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    Appearance.accentIndex = idx;
                    Appearance.save(a);
                    onRecreate.run();
                }
            });
            sw.addView(s, new LinearLayout.LayoutParams(Ui.dp(a, 40), Ui.dp(a, 40)));
        }
        box.addView(sw, Ui.fill());
        TextView n = Ui.note(a, "Red stays reserved for destructive actions such as Close App.");
        n.setPadding(Ui.dp(a, 4), Ui.dp(a, 2), 0, Ui.dp(a, 6));
        box.addView(n, Ui.fill());
        View reset = Ui.button(a, "Reset appearance", R.drawable.ic_restart, false);
        reset.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { Appearance.reset(a); onRecreate.run(); }
        });
        box.addView(reset, Ui.fill());
        return box;
    }

    // ------------------------------------------------------------------ Default window settings
    private static SharedPreferences p(Activity a) { return Prefs.get(a); }

    /** Chip row where exactly one of n chips is selected; select(i) is called on click. */
    private interface Pick { void pick(int i); }

    private static List<View> chips(Activity a, LinearLayout parent, String[] labels, final Pick pick, int perRow) {
        final List<View> out = new ArrayList<>();
        LinearLayout row = null;
        for (int i = 0; i < labels.length; i++) {
            if (i % perRow == 0) {
                row = new LinearLayout(a);
                LinearLayout.LayoutParams lp = Ui.fill();
                lp.topMargin = Ui.dp(a, 4);
                parent.addView(row, lp);
            }
            final int idx = i;
            View c = Ui.chip(a, labels[i]);
            c.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { pick.pick(idx); } });
            row.addView(c, Ui.weight(a, 1f, 2));
            out.add(c);
        }
        if (row != null) for (int k = labels.length % perRow; k != 0 && k < perRow; k++) row.addView(new View(a), Ui.weight(a, 1f, 2));
        return out;
    }

    static View defaults(final Activity a) {
        final LinearLayout box = new LinearLayout(a);
        box.setOrientation(LinearLayout.VERTICAL);
        TextView intro = Ui.note(a, "Used the first time an app is opened. Apps you have already set up keep their own settings.");
        intro.setPadding(Ui.dp(a, 4), 0, 0, Ui.dp(a, 4));
        box.addView(intro, Ui.fill());

        // size
        final Ui.SliderRow size = new Ui.SliderRow(a, "Window size", Sizing.MIN_PERCENT, Sizing.MAX_PERCENT).unit("%");
        size.listen(new Ui.Slider.Listener() {
            @Override public void onChange(int v, boolean user) { }
            @Override public void onStop(int v) { p(a).edit().putInt("g.def.percent", v).apply(); }
        });
        box.addView(size, Ui.fill());

        // ratio
        box.addView(Ui.section(a, "Aspect ratio"));
        final int[][] rs = Ratios.BUILT_IN;
        String[] rl = new String[rs.length];
        for (int i = 0; i < rs.length; i++) rl[i] = rs[i][0] == 0 ? "Match Screen" : rs[i][0] + ":" + rs[i][1];
        final List<View> ratioChips = chips(a, box, rl, new Pick() {
            @Override public void pick(int i) { p(a).edit().putInt("g.def.rw", rs[i][0]).putInt("g.def.rh", rs[i][1]).apply(); sync.run(); }
        }, 7);

        // position
        box.addView(Ui.section(a, "Position"));
        final List<View> posChips = chips(a, box, Position.PRESET_NAMES, new Pick() {
            @Override public void pick(int i) {
                p(a).edit().putFloat("g.def.px", Position.presetX(i)).putFloat("g.def.py", Position.presetY(i)).apply(); sync.run();
            }
        }, 3);

        // scaling
        box.addView(Ui.section(a, "App Content Scaling"));
        final List<View> scaleChips = chips(a, box, new String[]{"Automatic", "Original", "Custom"}, new Pick() {
            @Override public void pick(int i) { p(a).edit().putInt("g.def.dmode", i).apply(); sync.run(); }
        }, 3);
        final Ui.SliderRow dv = new Ui.SliderRow(a, "Custom scale", Density.MIN_PCT, Density.MAX_PCT).unit("%");
        dv.listen(new Ui.Slider.Listener() {
            @Override public void onChange(int v, boolean user) { }
            @Override public void onStop(int v) { p(a).edit().putInt("g.def.dval", v).apply(); }
        });
        box.addView(dv, Ui.fill());

        // input
        box.addView(Ui.section(a, "Mouse Mode"));
        final List<View> profChips = chips(a, box, new String[]{"Standard Mouse", "Smart Mouse", "Touch Mode"}, new Pick() {
            @Override public void pick(int i) { p(a).edit().putInt("g.def.profile", i).apply(); sync.run(); }
        }, 3);
        box.addView(Ui.section(a, "D-pad mode"));
        final List<View> dpadChips = chips(a, box, new String[]{"Standard D-pad", "D-pad Mouse Scrolling", "D-pad Touch Scrolling", "Vertical Scrolling Only"}, new Pick() {
            @Override public void pick(int i) { p(a).edit().putInt("g.def.dpad", i).apply(); sync.run(); }
        }, 2);

        View restore = Ui.button(a, "Restore factory defaults", R.drawable.ic_restart, false);
        restore.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Ui.dialog(a, "Restore factory defaults?",
                        "Default window settings return to 75% / 16:9 / Center / Automatic scaling / Touch Mode / D-pad Mouse Scrolling. "
                                + "Apps you already configured are not changed.",
                        new String[]{"Restore", "Cancel"},
                        new Runnable[]{new Runnable() { @Override public void run() { Prefs.restoreFactoryDefaults(a); sync.run(); } }, null}, -1);
            }
        });
        LinearLayout.LayoutParams rlp = Ui.fill();
        rlp.topMargin = Ui.dp(a, 10);
        box.addView(restore, rlp);

        // keep every control in step with the stored defaults
        sync = new Runnable() {
            @Override public void run() {
                SharedPreferences pr = p(a);
                size.setValue(Prefs.defPercent(pr));
                int[] r = Prefs.defRatio(pr);
                for (int i = 0; i < rs.length; i++) ratioChips.get(i).setSelected(rs[i][0] == r[0] && rs[i][1] == r[1]);
                int pp = Position.presetOf(Prefs.defPos(pr, true), Prefs.defPos(pr, false));
                for (int i = 0; i < 9; i++) posChips.get(i).setSelected(i == pp);
                for (int i = 0; i < 3; i++) scaleChips.get(i).setSelected(i == Prefs.defDMode(pr));
                dv.setValue(Prefs.defDVal(pr));
                dv.setAlpha(Prefs.defDMode(pr) == Density.CUSTOM ? 1f : 0.45f);
                for (int i = 0; i < 3; i++) profChips.get(i).setSelected(i == Prefs.defProfile(pr));
                for (int i = 0; i < 4; i++) dpadChips.get(i).setSelected(i == Prefs.defDpad(pr));
            }
        };
        sync.run();
        return box;
    }

    // set after construction; chip callbacks run later, so it is always assigned by then
    private static Runnable sync;
}
