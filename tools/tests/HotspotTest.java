package com.freesize.app;

/** Hotspot, sizing and migration-key tests. Run via tools/test.sh. */
public class HotspotTest {
    static void check(boolean ok, String m) { if (!ok) throw new AssertionError(m); }

    public static void main(String[] a) {
        float[] tr = HotspotGesture.rect(Shortcuts.TOP_RIGHT, 100, 0, 0, 1920, 1080);
        check(tr[0] == 1820 && tr[1] == 0 && tr[2] == 1920 && tr[3] == 100, "top right rect");
        float[] bl = HotspotGesture.rect(Shortcuts.BOTTOM_LEFT, 100, 10, 20, 1900, 1000);
        check(bl[0] == 10 && bl[1] == 900 && bl[3] == 1000, "bottom left rect honours insets");
        float[] br = HotspotGesture.rect(Shortcuts.BOTTOM_RIGHT, 50, 0, 0, 800, 600);
        float[] tl = HotspotGesture.rect(Shortcuts.TOP_LEFT, 50, 0, 0, 800, 600);
        check(br[0] == 750 && br[1] == 550 && tl[0] == 0 && tl[1] == 0, "other corners");

        HotspotGesture h = new HotspotGesture();
        check(!h.down(500, 500, tr, 12) && h.state == HotspotGesture.IDLE, "press outside ignored");
        check(h.up() == HotspotGesture.NONE, "up outside does nothing");

        check(h.down(1900, 20, tr, 12), "press inside watched");
        check(h.move(1903, 23) == HotspotGesture.NONE, "jitter tolerated");
        check(h.up() == HotspotGesture.REPLAY, "short click is replayed");

        check(h.down(1900, 20, tr, 12) && h.move(1800, 20) == HotspotGesture.REPLAY, "movement cancels and replays");
        check(h.up() == HotspotGesture.NONE, "after cancel, rest of drag is normal");

        check(h.down(1900, 20, tr, 12), "start high-rate hold");
        for (int i=0; i<240; i++)
            check(h.move(1900+i%3,20)==HotspotGesture.NONE, "stationary pointer remains pending");
        check(h.timer(), "long hold fires");
        check(h.move(1850, 40) == HotspotGesture.SWALLOW, "moves swallowed after firing");
        check(h.up() == HotspotGesture.SWALLOW && h.state == HotspotGesture.IDLE, "release swallowed, no click");
        check(!h.timer(), "timer without press does nothing (hover cannot fire)");

        check(Sizing.hasBlackArea(1920, 1080, 1440, 810, 24), "75% 16:9 has black area");
        check(!Sizing.hasBlackArea(1920, 1080, 1920, 1080, 24), "100% 16:9 on 16:9 has none");
        check(Sizing.hasBlackArea(1920, 1080, 1920, 1080, 24) == false, "standard 100% none");
        check(!Sizing.hasBlackArea(1080, 2400, 1080, 2400, 24), "phone fullscreen none");
        check(Sizing.hasBlackArea(1080, 2400, 1080, 608, 24), "16:9 on portrait has vertical margin");

        check(Prefs.isPerAppKey("com.a/com.a.Main/percent") && Prefs.isPerAppKey("x/.Y/in.profile")
                && Prefs.isPerAppKey("x/.Y/w") && Prefs.isPerAppKey("x/.Y/scale"), "per-app keys detected");
        check(!Prefs.isPerAppKey("ownFocusMode") && !Prefs.isPerAppKey("g.hs.on") && !Prefs.isPerAppKey("g.sc.kind")
                && !Prefs.isPerAppKey("g.prefsVersion"), "global keys preserved");
        System.out.println("hotspot tests passed");
    }
}
