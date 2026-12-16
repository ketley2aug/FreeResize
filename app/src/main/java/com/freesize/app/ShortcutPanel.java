package com.freesize.app;

import android.content.Context;
import android.view.View;

/** Menu Shortcuts inside the hosted-app panel stack. */
final class ShortcutPanel extends Overlay {
    private final ShortcutSettings settings;

    ShortcutPanel(final HostActivity host) {
        super(host, 560);
        Context c = host;
        subHeader("Menu shortcuts", "Global: applies to every app", new View.OnClickListener() {
            @Override public void onClick(View v) { host.backToPanel(); }
        });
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
