package com.freesize.app;

import java.util.ArrayList;
import java.util.List;

/** Plain-Java tests (no JUnit): run with tools/test.sh. */
public class GestureTest {
    static final List<String> log = new ArrayList<>();
    static long lastT;
    static int touchDepth; // number of fingers currently down; must end at 0
    static int mouseDepth;
    static boolean bad;

    static void t(long t) { if (t < lastT) { bad = true; log.add("TIME WENT BACKWARDS"); } lastT = t; }

    static final GestureEngine.Sink SINK = new GestureEngine.Sink() {
        public void primaryDown(float x, float y, long d, long t) { t(t); mouseDepth++; log.add("pDown " + (int) x + "," + (int) y); }
        public void primaryDrag(float x, float y, long d, long t) { t(t); log.add("pDrag " + (int) x + "," + (int) y); }
        public void primaryUp(float x, float y, long d, long t) { t(t); mouseDepth--; log.add("pUp " + (int) x + "," + (int) y); }
        public void secondaryClick(float x, float y, long t) { t(t); log.add("right " + (int) x + "," + (int) y); }
        public void scroll(float x, float y, float v, float h, long t) { t(t); log.add(String.format("scroll v=%.1f h=%.1f", v, h)); }
        public void touch(int a, float x, float y, long d, long t) {
            t(t);
            if (a == GestureEngine.DOWN) { touchDepth++; if (touchDepth > 1) bad = true; }
            if (a == GestureEngine.UP || a == GestureEngine.CANCEL) touchDepth--;
            log.add("touch" + a + " " + (int) x + "," + (int) y);
        }
    };

    static GestureEngine engine(boolean touch) {
        log.clear(); lastT = 0; touchDepth = 0; mouseDepth = 0;
        GestureEngine e = new GestureEngine(SINK);
        e.configure(touch, 24, 48, 1f);
        return e;
    }

    static void check(boolean ok, String msg) { if (!ok) throw new AssertionError(msg + " log=" + log); }

    public static void main(String[] a) {
        // Smart Mouse
        GestureEngine e = engine(false);
        e.press(100, 100, 0); e.move(103, 102, 20); e.release(103, 102, 80);
        check(log.toString().equals("[pDown 100,100, pUp 100,100]"), "click with jitter");

        e = engine(false);
        e.press(100, 100, 0); e.move(160, 100, 40); e.move(220, 100, 60); e.release(220, 100, 90);
        check(log.toString().equals("[pDown 100,100, pDrag 160,100, pDrag 220,100, pUp 220,100]"), "quick drag starts at press point");

        e = engine(false);
        e.press(100, 100, 0); e.timer(450); e.release(100, 100, 700);
        check(log.toString().equals("[right 100,100]"), "hold = right click, no left button");

        e = engine(false);
        e.press(100, 300, 0); e.timer(450); e.move(100, 250, 500); e.move(100, 200, 520); e.release(100, 200, 600);
        check(!log.toString().contains("pDown") && log.get(0).startsWith("scroll v=-") && !log.toString().contains("right"), "hold-move scrolls, no button down");
        e = engine(false);
        e.press(300, 100, 0); e.timer(450); e.move(250, 100, 500); e.release(250, 100, 600);
        check(log.get(0).startsWith("scroll v=0.0 h=1."), "horizontal scroll direction");

        e = engine(false);
        e.press(10, 10, 0); e.move(100, 10, 20); e.cancel(30);
        check(mouseDepth == 0, "cancel releases dragged button");
        e = engine(false);
        e.press(10, 10, 0); e.move(100, 10, 20); e.press(50, 50, 40); e.release(50, 50, 60);
        check(mouseDepth == 0, "second press cancels first");

        // Touch Compatibility
        e = engine(true);
        e.press(100, 100, 0); e.move(102, 101, 10); e.release(102, 101, 50);
        check(log.toString().equals("[touch0 100,100, touch1 100,100]"), "tap");
        e = engine(true);
        e.press(100, 100, 0); e.timer(450); e.release(100, 100, 800);
        check(log.toString().equals("[touch0 100,100, touch1 100,100]"), "long press keeps contact until release");
        e = engine(true);
        e.press(100, 100, 0); e.move(160, 100, 30); e.move(220, 100, 60); e.release(220, 100, 90);
        check(log.toString().equals("[touch0 100,100, touch2 160,100, touch2 220,100, touch1 220,100]"), "touch drag");
        e = engine(true);
        e.press(100, 100, 0); e.timer(450); e.move(100, 40, 500); e.move(100, 0, 520); e.release(100, 0, 540);
        check(log.toString().equals("[touch0 100,100, touch3 100,100, touch0 100,100, touch2 100,40, touch2 100,0, touch1 100,0]"), "hold then move cancels long-press and swipes");
        check(touchDepth == 0 && !bad, "no stuck pointer");
        e = engine(true);
        e.press(5, 5, 0); e.move(90, 5, 10); e.cancel(20);
        check(touchDepth == 0 && log.get(log.size() - 1).startsWith("touch3"), "cancel ends touch");

        // Duplicate suppression
        DupFilter d = new DupFilter();
        check(!d.mouseDown(1000) && d.keyDown(1100), "key after mouse dropped");
        d = new DupFilter();
        check(!d.keyDown(1000) && d.mouseDown(1200), "mouse after key dropped");
        d = new DupFilter();
        check(!d.mouseDown(1000) && !d.keyDown(1400) && !d.mouseDown(2000), "separate presses kept");

        // Swipe animator: bounded, balanced, inside the display
        final float W = 1080, H = 1920;
        final int[] downs = {0}, ups = {0}, active = {0};
        final boolean[] outside = {false};
        SwipeAnimator s = new SwipeAnimator(new SwipeAnimator.Out() {
            public void touch(int act, float x, float y, long d, long t) {
                if (x < 0 || y < 0 || x > W || y > H) outside[0] = true;
                if (act == GestureEngine.DOWN) { downs[0]++; active[0]++; }
                if (act == GestureEngine.UP || act == GestureEngine.CANCEL) { ups[0]++; active[0]--; }
                if (active[0] > 1 || active[0] < 0) outside[0] = true;
            }
        });
        s.setBounds(W, H);
        s.add(0, -100000, 540, 960); // absurd request: must be capped
        long now = 0; int frames = 0;
        while (s.step(now += 16) && frames++ < 5000) { }
        check(frames < 5000, "terminates");
        check(downs[0] == ups[0] && active[0] == 0 && !outside[0], "balanced and inside bounds");
        check(downs[0] >= 2, "long travel is split into several swipes");
        s.add(0, -300, 540, 960); s.step(now += 16); s.add(0, -300, 540, 960); s.cancel(now += 16);
        check(active[0] == 0, "cancel lifts");
        System.out.println("all tests passed");
    }
}
