package com.freesize.app;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.Drawable;

/**
 * Circular, visionOS-style app icon presentation using the app's real icon artwork.
 * Adaptive icons: both layers are drawn so the 72 dp visible area fills the circle (artwork inside the 66 dp
 * safe zone is never clipped). Legacy icons: drawn whole, inset on a dark disc (never cropped or stretched).
 */
final class AppIcons {
    private AppIcons() { }

    static Bitmap circle(Drawable d, int px) {
        Bitmap bm = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        try {
            Canvas cv = new Canvas(bm);
            Path clip = new Path();
            clip.addCircle(px / 2f, px / 2f, px / 2f, Path.Direction.CW);
            if (d instanceof AdaptiveIconDrawable) {
                AdaptiveIconDrawable ad = (AdaptiveIconDrawable) d;
                cv.save();
                cv.clipPath(clip);
                int o = Math.round(px * 0.25f);
                Drawable bg = ad.getBackground(), fg = ad.getForeground();
                if (bg != null) { bg.setBounds(-o, -o, px + o, px + o); bg.draw(cv); }
                if (fg != null) { fg.setBounds(-o, -o, px + o, px + o); fg.draw(cv); }
                cv.restore();
            } else {
                Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                p.setColor(0xFF23262C);
                cv.drawCircle(px / 2f, px / 2f, px / 2f, p);
                int in = Math.round(px * 0.17f);
                d.setBounds(in, in, px - in, px - in);
                d.draw(cv);
            }
        } catch (RuntimeException ignored) { }
        return bm;
    }
}
