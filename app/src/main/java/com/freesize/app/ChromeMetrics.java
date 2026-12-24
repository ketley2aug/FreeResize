package com.freesize.app;

/** Pixel-exact chrome sizing: round individual dimensions, then sum as LinearLayout does. */
final class ChromeMetrics {
    static final int WINDOW_ITEM=38, WINDOW_PAD=5, WINDOW_GAP=4;
    static final int DOCK_ITEM=42, DOCK_PAD=6, DOCK_GAP=6;
    static final int SEPARATOR=1, SEPARATOR_HEIGHT=20;
    static int width(int items,int separators,int item,int pad,int gap,int line) {
        return 2*pad + items*item + (items-1+separators)*gap + separators*line;
    }
}
