package com.freesize.app;

import android.content.Context;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Display scaling: Automatic / Original / Custom density for this app. Never changes window size or position. */
final class ScalingPanel extends Overlay {
    private final HostActivity host;
    private final View[] modes = new View[3];
    private final Ui.SliderRow custom;
    private final TextView note;
    private boolean syncing;
    private int pending;
    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable apply = new Runnable() {
        @Override public void run() { host.setDensity(Density.CUSTOM, pending); refresh(); }
    };

    ScalingPanel(final HostActivity host) {
        super(host, 500);
        this.host = host;
        Context c = host;
        subHeader("App Content Scaling", "Changes how large the app's text and icons are. The window itself does not change.",
                new View.OnClickListener() { @Override public void onClick(View v) { host.backToPanel(); } });
        String[][] t = {{"Automatic", "Text and icons shrink with the window (default)."},
                {"Original", "Text and icons keep the normal display size."},
                {"Custom", "Choose your own size, 50% to 150%."}};
        for (int i = 0; i < 3; i++) {
            final int mode = i;
            LinearLayout o = Ui.option(c, t[i][0], t[i][1]);
            o.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    host.setDensity(mode, host.densityValue());
                    refresh();
                }
            });
            modes[i] = o;
            content.addView(o, Ui.fillGap(c));
        }
        custom = new Ui.SliderRow(c, "Custom scale", Density.MIN_PCT, Density.MAX_PCT).unit("%");
        custom.listen(new Ui.Slider.Listener() {
            @Override public void onChange(int v, boolean user) {
                if (syncing) return;
                pending = v; // applied on release, or after a pause for keyboard steps; never on every movement
                handler.removeCallbacks(apply);
                handler.postDelayed(apply, 700);
            }
            @Override public void onStop(int v) {
                handler.removeCallbacks(apply);
                if (syncing) return;
                pending = v;
                apply.run();
            }
        });
        content.addView(custom, Ui.fill());
        note = Ui.note(c, "");
        note.setPadding(Ui.dp(c, 4), Ui.dp(c, 4), Ui.dp(c, 4), Ui.dp(c, 8));
        content.addView(note, Ui.fill());
        View reset = Ui.button(c, "Reset scaling", R.drawable.ic_restart, false);
        reset.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { host.setDensity(Density.AUTO, Density.DEFAULT_PCT); refresh(); }
        });
        content.addView(reset, Ui.fill());
    }

    void cancelPending(){handler.removeCallbacks(apply);}

    @Override protected void onShow() { refresh(); }

    void refresh() {
        syncing = true;
        for (int i = 0; i < 3; i++) modes[i].setSelected(i == host.densityMode());
        custom.setValue(host.densityValue());
        custom.setAlpha(host.densityMode() == Density.CUSTOM ? 1f : 0.45f);
        int dpi = Density.dpi(host.displayDpi(), host.percent(), host.densityMode(), host.densityValue());
        note.setText("Display density " + host.displayDpi() + " dpi; this app is using " + dpi + " dpi. 100% = display density. "
                + "Apps respond differently: some re-layout, some ignore density changes, and a few restart their screen.");
        syncing = false;
    }
}
