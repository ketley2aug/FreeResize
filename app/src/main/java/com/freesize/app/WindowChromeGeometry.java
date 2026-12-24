package com.freesize.app;

/** Screen-relative geometry only. Never changes hosted display dimensions or input transforms. */
final class WindowChromeGeometry {
    static final int AUTO = 0, SELECTED = 1, ALWAYS = 2;
    static final String PREF = "ws.windowToolbar";
    static final String[] OPTIONS = {"Auto-hide on hover", "Selected window only", "Always visible"};

    static int mode(int value) {
        return value >= AUTO && value <= ALWAYS ? value : AUTO;
    }

    static boolean visible(int preference, boolean selected, boolean revealed, boolean dragging) {
        return dragging || mode(preference) == ALWAYS || mode(preference) == SELECTED && selected
                || mode(preference) == AUTO && revealed;
    }

    static final class Anchor {
        final int x, y, width, height;
        final float triggerLeft, triggerTop, triggerRight, triggerBottom;
        Anchor(int x, int y, int width, int height, float triggerLeft, float triggerTop,
               float triggerRight, float triggerBottom) {
            this.x=x; this.y=y; this.width=width; this.height=height;
            this.triggerLeft=triggerLeft; this.triggerTop=triggerTop;
            this.triggerRight=triggerRight; this.triggerBottom=triggerBottom;
        }
        boolean contains(float px, float py) {
            return px >= x && px < x + width && py >= y && py < y + height;
        }
        boolean trigger(float px, float py) {
            return px >= triggerLeft && px < triggerRight && py >= triggerTop && py < triggerBottom;
        }
    }

    /**
     * Fit controls above the visible portion of a window. For a full-screen or top-clipped
     * window use its top edge; offscreen windows never expose an invisible target.
     */
    static Anchor anchor(float x, float y, float width, float height,
                         int left, int top, int right, int bottom,
                         int normalWidth, int compactWidth, int toolbarHeight, int gap, int reveal) {
        float l=Math.max(x,left), r=Math.min(x+width,right);
        float t=Math.max(y,top), b=Math.min(y+height,bottom);
        if(r-l<compactWidth || b-t<Math.min(toolbarHeight, reveal) ||
                right-left<compactWidth || bottom-top<toolbarHeight) return null;
        boolean compact=r-l<normalWidth;
        int w=compact?compactWidth:normalWidth;
        int ax=Math.max(left,Math.min(right-w,Math.round((l+r-w)/2f)));
        int ay=t-toolbarHeight-gap>=top?Math.round(t-toolbarHeight-gap):Math.round(t);
        ay=Math.max(top,Math.min(bottom-toolbarHeight,ay));
        return new Anchor(ax,ay,w,toolbarHeight,Math.max(left,ax-reveal),
                Math.max(top,Math.min(ay,t)-reveal),Math.min(right,ax+w+reveal),
                Math.min(bottom,Math.max(t+reveal,ay+toolbarHeight+gap)));
    }
}
