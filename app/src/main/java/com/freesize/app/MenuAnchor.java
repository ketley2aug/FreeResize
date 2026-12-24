package com.freesize.app;

/** Fractions of the inset-free viewport. A submenu reuses the point, not the
 * parent's clamped rectangle, even if the two panels have different sizes. */
final class MenuAnchor {
    private float x = .5f, y = .5f;

    void point(float px, float py, int width, int height) {
        x = fraction(px, width);
        y = fraction(py, height);
    }

    void window(float left, float top, float width, float height, int w, int h) {
        x = (fraction(left, w) + fraction(left + width, w)) / 2;
        y = (fraction(top, h) + fraction(top + height, h)) / 2;
    }

    private static float fraction(float p, int size) {
        return size <= 0 ? .5f : Math.max(0, Math.min(1, p / size));
    }

    int left(int width, int panel, int gap) { return origin(x, width, panel, gap); }
    int top(int height, int panel, int gap) { return origin(y, height, panel, gap); }

    private static int origin(float center, int size, int panel, int gap) {
        int room = Math.max(0, size - panel);
        int margin = Math.min(gap, room / 2);
        return Math.max(margin, Math.min(room - margin, Math.round(center * size - panel / 2f)));
    }
}
