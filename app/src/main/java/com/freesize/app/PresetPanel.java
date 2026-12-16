package com.freesize.app;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** Window presets for this app: size, ratio, position and scaling (never input settings). */
final class PresetPanel extends Overlay {
    private final HostActivity host;
    private final LinearLayout list;

    PresetPanel(final HostActivity host) {
        super(host, 520);
        this.host = host;
        Context c = host;
        subHeader("Window presets", "Saved for this app only. Applying one resizes the window once.",
                new View.OnClickListener() { @Override public void onClick(View v) { host.backToPanel(); } });
        View save = Ui.button(c, "Save current window", R.drawable.ic_presets, false);
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                final List<Presets.Preset> l = host.presets();
                if (l.size() >= Presets.MAX) { android.widget.Toast.makeText(host, "Preset limit reached (" + Presets.MAX + ")", android.widget.Toast.LENGTH_SHORT).show(); return; }
                Ui.prompt(host, "Preset name", "Preset " + (l.size() + 1), "Name", new Ui.TextCallback() {
                    @Override public void text(String s) {
                        Presets.add(l, host.currentAsPreset(s.isEmpty() ? "Preset" : s));
                        host.savePresets(l);
                        refresh();
                    }
                });
            }
        });
        content.addView(save, Ui.fillGap(c));
        list = new LinearLayout(c);
        list.setOrientation(LinearLayout.VERTICAL);
        content.addView(list, Ui.fill());
    }

    @Override protected void onShow() { refresh(); }

    void refresh() {
        list.removeAllViews();
        final Context c = host;
        final List<Presets.Preset> l = host.presets();
        if (l.isEmpty()) {
            TextView n = Ui.note(c, "No presets yet. Set the window the way you like it, then choose Save current window.");
            n.setPadding(Ui.dp(c, 4), Ui.dp(c, 6), Ui.dp(c, 4), 0);
            list.addView(n, Ui.fill());
            return;
        }
        for (int i = 0; i < l.size(); i++) {
            final int idx = i;
            final Presets.Preset p = l.get(i);
            LinearLayout row = new LinearLayout(c);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout o = Ui.option(c, p.name, p.summary());
            o.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) { host.applyPreset(p); }
            });
            row.addView(o, new LinearLayout.LayoutParams(0, -2, 1f));
            row.addView(small("Update", new Runnable() { @Override public void run() {
                List<Presets.Preset> cur = host.presets();
                if (idx < cur.size()) { Presets.update(cur, idx, host.currentAsPreset(p.name)); host.savePresets(cur); refresh(); }
            } }), Ui.weight(c, 0f, 2));
            row.addView(small("Rename", new Runnable() { @Override public void run() {
                Ui.prompt(host, "Rename preset", p.name, "Name", new Ui.TextCallback() {
                    @Override public void text(String s) {
                        List<Presets.Preset> cur = host.presets();
                        if (idx < cur.size() && !s.isEmpty()) { Presets.rename(cur, idx, s); host.savePresets(cur); refresh(); }
                    }
                });
            } }), Ui.weight(c, 0f, 2));
            row.addView(small("Delete", new Runnable() { @Override public void run() {
                Ui.dialog(host, "Delete preset?", "\"" + p.name + "\" will be removed. The current window is not changed.",
                        new String[]{"Delete", "Cancel"}, new Runnable[]{new Runnable() { @Override public void run() {
                            List<Presets.Preset> cur = host.presets();
                            if (idx < cur.size()) { Presets.delete(cur, idx); host.savePresets(cur); }
                            refresh();
                        } }, null}, -1);
            } }), Ui.weight(c, 0f, 2));
            list.addView(row, Ui.fillGap(c));
        }
    }

    private View small(String label, final Runnable r) {
        View b = Ui.chip(host, label);
        b.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { r.run(); } });
        return b;
    }
}
