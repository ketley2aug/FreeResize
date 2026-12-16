package com.freesize.app;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;

/** Menu Shortcuts inside the hosted-app panel stack. */
final class ShortcutPanel extends Overlay {
    private final ShortcutSettings settings;

    ShortcutPanel(final HostActivity host) {
        super(host, 600);
        Context c = host;
        LinearLayout header = new LinearLayout(c);
        header.setGravity(Gravity.CENTER_VERTICAL);
        View back = Ui.iconButton(c, R.drawable.ic_back);
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { host.backToPanel(); }
        });
        header.addView(back);
        android.widget.TextView t = Ui.title(c, "Menu shortcuts");
        t.setPadding(Ui.dp(c, 14), 0, 0, 0);
        header.addView(t, new LinearLayout.LayoutParams(0, -2, 1f));
        content.addView(header, Ui.fill());
        settings = new ShortcutSettings(c, new ShortcutSettings.Callbacks() {
            @Override public void previewHotspot() { host.previewHotspot(); }
            @Override public void captureFocus(String tag) { host.captureFocus(tag); }
        });
        content.addView(settings.root, Ui.fill());
    }

    @Override protected void onShow() { settings.refresh(); }

    @Override void hide() {
        ShortcutLearn.cancel();
        super.hide();
    }

    @Override void hideNow() {
        ShortcutLearn.cancel();
        super.hideNow();
    }
}
