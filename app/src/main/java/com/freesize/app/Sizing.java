package com.freesize.app;

/** Window geometry, kept free of Android classes so it can be tested on a PC. */
final class Sizing {
    static final int MIN_PERCENT = 30;
    static final int MAX_PERCENT = 100;

    /**
     * Largest ratioW:ratioH rectangle that fits the available area, scaled by percent.
     * A ratio of 0:0 means "same shape as the screen".
     */
    static int[] window(int availW, int availH, int ratioW, int ratioH, int percent) {
        percent = Math.max(MIN_PERCENT, Math.min(MAX_PERCENT, percent));
        double fitW = availW;
        double fitH = availH;
        if (ratioW > 0 && ratioH > 0) {
            double scale = Math.min((double) availW / ratioW, (double) availH / ratioH);
            fitW = ratioW * scale;
            fitH = ratioH * scale;
        }
        return new int[]{even(fitW * percent / 100, availW), even(fitH * percent / 100, availH)};
    }

    /** True if there is enough black margin around the window to long-press (minMargin px on a side). */
    static boolean hasBlackArea(int availW, int availH, int w, int h, int minMargin) {
        return (availW - w) / 2 >= minMargin || (availH - h) / 2 >= minMargin;
    }

    /** Density for the virtual display. Scaling it keeps the app looking like a miniature. */
    static int density(int screenDpi, int percent, boolean scaleContent) {
        if (!scaleContent) return screenDpi;
        return Math.max(72, Math.round(screenDpi * percent / 100f));
    }

    private static int even(double value, int max) {
        int v = (int) Math.round(value);
        v -= v & 1;
        return Math.max(2, Math.min(v, max));
    }
}
