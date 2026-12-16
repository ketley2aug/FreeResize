package com.freesize.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.List;

/** Custom aspect ratios: width, height, optional name, miniature preview; Apply / Save / Edit / Delete / Cancel. */
final class CustomRatioPanel extends Overlay {
    private final HostActivity host;
    private final EditText ew, eh, en;
    private final TextView msg;
    private final Preview preview;
    private final LinearLayout list;
    private int editing = -1;

    CustomRatioPanel(final HostActivity host) {
        super(host, 520);
        this.host = host;
        Context c = host;
        subHeader("Custom ratio", "Width and height from 1 to " + Ratios.MAX_TERM + ", up to 4:1 either way.",
                new View.OnClickListener() { @Override public void onClick(View v) { host.backToPanel(); } });
        LinearLayout row = new LinearLayout(c);
        row.setGravity(Gravity.CENTER_VERTICAL);
        ew = Ui.field(c, "Width", true, 4);
        eh = Ui.field(c, "Height", true, 4);
        en = Ui.field(c, "Name (optional)", false, Ratios.NAME_MAX);
        android.text.TextWatcher tw = new android.text.TextWatcher() {
            public void beforeTextChanged(CharSequence s, int a, int b, int d) { }
            public void onTextChanged(CharSequence s, int a, int b, int d) { }
            public void afterTextChanged(android.text.Editable e) { check(); }
        };
        ew.addTextChangedListener(tw);
        eh.addTextChangedListener(tw);
        row.addView(ew, new LinearLayout.LayoutParams(0, Ui.dp(c, 38), 1f));
        TextView colon = Ui.title(c, " : ");
        row.addView(colon);
        row.addView(eh, new LinearLayout.LayoutParams(0, Ui.dp(c, 38), 1f));
        LinearLayout.LayoutParams nlp = new LinearLayout.LayoutParams(0, Ui.dp(c, 38), 1.6f);
        nlp.leftMargin = Ui.dp(c, 8);
        row.addView(en, nlp);
        preview = new Preview(c);
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(Ui.dp(c, 64), Ui.dp(c, 38));
        plp.leftMargin = Ui.dp(c, 8);
        row.addView(preview, plp);
        content.addView(row, Ui.fill());
        msg = Ui.note(c, "");
        msg.setPadding(Ui.dp(c, 4), Ui.dp(c, 4), Ui.dp(c, 4), Ui.dp(c, 4));
        content.addView(msg, Ui.fill());

        LinearLayout acts = new LinearLayout(c);
        acts.addView(btn("Apply", new Runnable() { @Override public void run() { apply(); } }), Ui.weight(c, 1f, 3));
        acts.addView(btn("Save", new Runnable() { @Override public void run() { save(); } }), Ui.weight(c, 1f, 3));
        acts.addView(btn("Cancel", new Runnable() { @Override public void run() { clear(); host.backToPanel(); } }), Ui.weight(c, 1f, 3));
        content.addView(acts, Ui.fill());
        content.addView(Ui.section(c, "Saved ratios"));
        list = new LinearLayout(c);
        list.setOrientation(LinearLayout.VERTICAL);
        content.addView(list, Ui.fill());
    }

    private View btn(String l, final Runnable r) {
        View b = Ui.button(host, l, 0, false);
        b.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { r.run(); } });
        return b;
    }

    private long num(EditText e) {
        try { return Long.parseLong(e.getText().toString().trim()); } catch (NumberFormatException x) { return -1; }
    }

    /** Returns the validation error (and shows it), or null when the typed ratio is usable. */
    private String check() {
        long w = num(ew), h = num(eh);
        String err = Ratios.validate(w, h);
        if (err == null) {
            int[] n = Ratios.normalize(w, h);
            msg.setText(n[0] == w && n[1] == h ? "Ratio " + w + ":" + h : "Ratio " + w + ":" + h + " is the same as " + n[0] + ":" + n[1]);
        } else msg.setText(ew.length() == 0 || eh.length() == 0 ? "Enter a width and a height." : err);
        preview.invalidate();
        return err;
    }

    private void apply() {
        if (check() != null) return;
        int[] n = Ratios.normalize(num(ew), num(eh));
        host.applyCustomRatio(n[0], n[1]);
    }

    private void save() {
        if (check() != null) return;
        List<Ratios.Entry> l = host.savedRatios();
        String err = editing >= 0 && editing < l.size()
                ? Ratios.update(l, editing, num(ew), num(eh), en.getText().toString())
                : Ratios.add(l, num(ew), num(eh), en.getText().toString());
        if (err != null) { msg.setText(err); return; }
        host.saveRatios(l);
        clear();
        refresh();
        msg.setText("Saved.");
    }

    private void clear() { editing = -1; ew.setText(""); eh.setText(""); en.setText(""); }

    @Override protected void onShow() { refresh(); }

    void refresh() {
        if (editing < 0 && ew.length() == 0) { if (host.ratioW() > 0) { ew.setText("" + host.ratioW()); eh.setText("" + host.ratioH()); } }
        check();
        list.removeAllViews();
        final Context c = host;
        final List<Ratios.Entry> l = host.savedRatios();
        if (l.isEmpty()) { TextView n = Ui.note(c, "None saved yet."); n.setPadding(Ui.dp(c, 4), 0, 0, 0); list.addView(n, Ui.fill()); }
        for (int i = 0; i < l.size(); i++) {
            final int idx = i;
            final Ratios.Entry e = l.get(i);
            LinearLayout row = new LinearLayout(c);
            row.setGravity(Gravity.CENTER_VERTICAL);
            LinearLayout o = Ui.option(c, e.label(), null);
            o.setSelected(e.w == host.ratioW() && e.h == host.ratioH());
            o.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) { host.applyCustomRatio(e.w, e.h); } });
            row.addView(o, new LinearLayout.LayoutParams(0, -2, 1f));
            View edit = Ui.chip(c, "Edit");
            edit.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                editing = idx; ew.setText("" + e.w); eh.setText("" + e.h); en.setText(e.name); check();
            } });
            View del = Ui.chip(c, "Delete");
            del.setOnClickListener(new View.OnClickListener() { @Override public void onClick(View v) {
                // deleting only removes the saved entry; the app's active ratio is left as it is
                List<Ratios.Entry> cur = host.savedRatios();
                if (idx < cur.size()) { Ratios.delete(cur, idx); host.saveRatios(cur); }
                if (editing == idx) clear();
                else if (editing > idx) editing--;
                refresh();
            } });
            // Fixed-width action chips; Ui.weight(c, 0f, ...) has zero width.
            LinearLayout.LayoutParams editLp = new LinearLayout.LayoutParams(Ui.dp(c, 64), -2);
            LinearLayout.LayoutParams deleteLp = new LinearLayout.LayoutParams(Ui.dp(c, 80), -2);
            editLp.setMargins(Ui.dp(c, 2), 0, Ui.dp(c, 2), 0);
            deleteLp.setMargins(Ui.dp(c, 2), 0, Ui.dp(c, 2), 0);
            row.addView(edit, editLp);
            row.addView(del, deleteLp);
            list.addView(row, Ui.fillGap(c));
        }
    }

    private final class Preview extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF r = new RectF();
        Preview(Context c) { super(c); }
        @Override protected void onDraw(Canvas cv) {
            long w = num(ew), h = num(eh);
            boolean ok = Ratios.validate(w, h) == null;
            float a = ok ? (float) w / h : 1.78f, box = getHeight() - 4, bw = getWidth() - 4;
            float ww = Math.min(bw, box * a), hh = ww / a;
            r.set(getWidth() / 2f - ww / 2, getHeight() / 2f - hh / 2, getWidth() / 2f + ww / 2, getHeight() / 2f + hh / 2);
            p.setColor(ok ? Ui.ACCENT : 0x55FFFFFF);
            cv.drawRoundRect(r, 3, 3, p);
        }
    }
}
